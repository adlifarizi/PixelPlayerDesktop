// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors
//
// Promotes the AWT/Compose mini-player NSWindow into a genuine NSPanel with
// NSWindowStyleMaskNonactivatingPanel so it floats above all apps and native
// fullscreen Spaces while keeping the exact same Compose/Skia UI.
//
// Build:
//   clang -framework Cocoa -framework QuartzCore -shared -fPIC -arch arm64 \
//         -o libPixelPlayerPanel.dylib PixelPlayerPanel.m

#import <Cocoa/Cocoa.h>

static NSPanel *gPanel = nil;
static NSWindow *gSourceWindow = nil;
static NSView *gHostedView = nil;
static id gResizeObserver = nil;

static void syncPanelSizeToSource(void) {
    if (!gPanel || !gSourceWindow) return;
    NSRect srcFrame = [gSourceWindow frame];
    NSRect panelFrame = [gPanel frame];
    if (!NSEqualSizes(srcFrame.size, panelFrame.size)) {
        CGFloat topY = NSMaxY(panelFrame);
        panelFrame.size = srcFrame.size;
        panelFrame.origin.y = topY - srcFrame.size.height;
        [gPanel setMinSize:srcFrame.size];
        [gPanel setMaxSize:srcFrame.size];
        [gPanel setFrame:panelFrame display:YES animate:NO];
    }
    if (gHostedView) {
        NSRect bounds = [[gPanel contentView] bounds];
        if (!NSEqualRects([gHostedView frame], bounds)) {
            [gHostedView setFrame:bounds];
        }
        [gHostedView setNeedsLayout:YES];
        [gHostedView setNeedsDisplay:YES];
    }
}

@interface PixelPlayerHostPanel : NSPanel
@end

@implementation PixelPlayerHostPanel
- (BOOL)canBecomeKeyWindow { return YES; }
- (BOOL)canBecomeMainWindow { return NO; }
@end

static NSWindow *findAWTWindowByTitle(const char *utf8Title) {
    NSApplication *app = [NSApplication sharedApplication];
    if (utf8Title && utf8Title[0] != '\0') {
        NSString *target = [NSString stringWithUTF8String:utf8Title];
        for (NSWindow *win in [app windows]) {
            if (win == gPanel) continue;
            if ([[win title] isEqualToString:target]) {
                return win;
            }
        }
    }
    return nil;
}

static void applyFloatingConfig(NSPanel *panel, int alwaysOnTop) {
    if (!panel) return;
    if (alwaysOnTop) {
        [panel setCollectionBehavior:NSWindowCollectionBehaviorCanJoinAllSpaces |
                                     NSWindowCollectionBehaviorFullScreenAuxiliary];
        [panel setLevel:NSMainMenuWindowLevel];
        [panel setHidesOnDeactivate:NO];
        [panel orderFrontRegardless];
    } else {
        [panel setCollectionBehavior:NSWindowCollectionBehaviorDefault];
        [panel setLevel:NSNormalWindowLevel];
    }
}

void pixelplayer_promote_mini_to_panel(const char *utf8Title, int alwaysOnTop) {
    NSString *titleCopy = utf8Title ? [NSString stringWithUTF8String:utf8Title] : nil;
    dispatch_async(dispatch_get_main_queue(), ^{
        NSWindow *src = findAWTWindowByTitle([titleCopy UTF8String]);
        if (!src) {
            if (gPanel) applyFloatingConfig(gPanel, alwaysOnTop);
            return;
        }
        if (gPanel && gSourceWindow == src) {
            syncPanelSizeToSource();
            applyFloatingConfig(gPanel, alwaysOnTop);
            return;
        }

        // First-time promotion of this AWT NSWindow into a genuine NSPanel.
        NSRect frame = [src frame];
        NSWindowStyleMask style = NSWindowStyleMaskNonactivatingPanel |
                                  NSWindowStyleMaskTitled |
                                  NSWindowStyleMaskFullSizeContentView;

        PixelPlayerHostPanel *panel = [[PixelPlayerHostPanel alloc]
            initWithContentRect:frame
                      styleMask:style
                        backing:NSBackingStoreBuffered
                          defer:NO];
        [panel setTitle:[src title]];
        [panel setTitleVisibility:NSWindowTitleHidden];
        [panel setTitlebarAppearsTransparent:YES];
        [panel setMovableByWindowBackground:YES];
        [panel setFloatingPanel:YES];
        [panel setBecomesKeyOnlyIfNeeded:YES];
        [panel setHasShadow:YES];
        [panel setOpaque:NO];
        [panel setBackgroundColor:[NSColor clearColor]];
        [panel setMinSize:frame.size];
        [panel setMaxSize:frame.size];

        [[panel standardWindowButton:NSWindowCloseButton] setHidden:YES];
        [[panel standardWindowButton:NSWindowMiniaturizeButton] setHidden:YES];
        [[panel standardWindowButton:NSWindowZoomButton] setHidden:YES];

        // Keep the AWT/Metal layer alive by moving contentView while keeping
        // the placeholder contentView on src and setting src alpha to 0.
        NSView *awtContent = [src contentView];
        [awtContent retain];
        NSView *placeholder = [[NSView alloc] initWithFrame:frame];
        [src setContentView:placeholder];
        [placeholder release];

        awtContent.autoresizingMask = NSViewWidthSizable | NSViewHeightSizable;
        [awtContent setFrame:[[panel contentView] bounds]];
        [awtContent setWantsLayer:YES];
        [panel setContentView:awtContent];
        [awtContent setNeedsLayout:YES];
        [awtContent setNeedsDisplay:YES];
        [awtContent release];

        // Keep src alive & invisible so AWT doesn't stop its CVDisplayLink/Skia commits.
        [src setAlphaValue:0.0];
        [src setIgnoresMouseEvents:YES];

        gSourceWindow = src;
        gHostedView = awtContent;
        gPanel = panel;

        gResizeObserver = [[[NSNotificationCenter defaultCenter]
            addObserverForName:NSWindowDidResizeNotification
                        object:src
                         queue:[NSOperationQueue mainQueue]
                    usingBlock:^(NSNotification *note) {
                        (void)note;
                        syncPanelSizeToSource();
                    }] retain];

        applyFloatingConfig(panel, alwaysOnTop);
    });
}

void pixelplayer_set_panel_always_on_top(const char *utf8Title, int alwaysOnTop) {
    (void)utf8Title;
    dispatch_async(dispatch_get_main_queue(), ^{
        if (gPanel) {
            applyFloatingConfig(gPanel, alwaysOnTop);
        }
    });
}

void pixelplayer_restore_mini_from_panel(void) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!gPanel) return;
        NSWindow *src = gSourceWindow;
        NSView *awtContent = gHostedView;
        NSPanel *panel = gPanel;
        if (gResizeObserver) {
            [[NSNotificationCenter defaultCenter] removeObserver:gResizeObserver];
            [gResizeObserver release];
            gResizeObserver = nil;
        }
        gPanel = nil;
        gSourceWindow = nil;
        gHostedView = nil;

        if (src && awtContent) {
            [awtContent retain];
            [panel setContentView:[[[NSView alloc] initWithFrame:NSZeroRect] autorelease]];
            [src setFrame:[panel frame] display:NO];
            [src setContentView:awtContent];
            [src setAlphaValue:1.0];
            [src setIgnoresMouseEvents:NO];
            [awtContent release];
        }
        [panel close];
        [panel release];
    });
}
