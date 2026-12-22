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
#import <QuartzCore/QuartzCore.h>

static NSPanel *gPanel = nil;
static NSWindow *gSourceWindow = nil;
static NSView *gHostedView = nil;
static id gResizeObserver = nil;
static int gSyncLogCount = 0;

static void syncMetalLayersInLayer(CALayer *layer, NSRect bounds, CGFloat scale) {
    if (!layer) return;
    if (!NSEqualRects(layer.frame, bounds)) {
        layer.frame = bounds;
    }
    if (layer.contentsScale != scale) {
        layer.contentsScale = scale;
    }
    if ([layer isKindOfClass:[CAMetalLayer class]]) {
        CAMetalLayer *ml = (CAMetalLayer *)layer;
        CGSize want = CGSizeMake(bounds.size.width * scale, bounds.size.height * scale);
        if (!CGSizeEqualToSize(ml.drawableSize, want) && want.width > 0 && want.height > 0) {
            ml.drawableSize = want;
        }
    }
    for (CALayer *sub in layer.sublayers) {
        syncMetalLayersInLayer(sub, bounds, scale);
    }
}

static void syncHostedViewTree(NSView *view, NSRect targetBounds, CGFloat scale) {
    if (!view) return;
    if (!NSEqualRects([view frame], targetBounds)) {
        [view setFrame:targetBounds];
    }
    if (view.layer) {
        syncMetalLayersInLayer(view.layer, targetBounds, scale);
    }
    for (NSView *sub in view.subviews) {
        syncHostedViewTree(sub, targetBounds, scale);
    }
    [view setNeedsLayout:YES];
    [view setNeedsDisplay:YES];
}

static void syncPanelSizeToSource(void) {
    if (!gPanel || !gSourceWindow) return;
    NSRect srcFrame = [gSourceWindow frame];
    NSRect panelFrame = [gPanel frame];
    [CATransaction begin];
    [CATransaction setDisableActions:YES];
    if (!NSEqualSizes(srcFrame.size, panelFrame.size)) {
        CGFloat topY = NSMaxY(panelFrame);
        panelFrame.size = srcFrame.size;
        panelFrame.origin.y = topY - srcFrame.size.height;
        [gPanel setMinSize:srcFrame.size];
        [gPanel setMaxSize:srcFrame.size];
        [gPanel setFrame:panelFrame display:YES animate:NO];
    }
    if (gHostedView) {
        NSRect contentRect = [gPanel contentRectForFrameRect:panelFrame];
        NSRect targetBounds = NSMakeRect(0, 0, contentRect.size.width, contentRect.size.height);
        CGFloat scale = gPanel.screen ? gPanel.screen.backingScaleFactor : [NSScreen mainScreen].backingScaleFactor;
        if (scale <= 0) scale = 1.0;
        syncHostedViewTree(gHostedView, targetBounds, scale);
    }
    [CATransaction commit];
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
        // a placeholder contentView on src and setting src alpha to 0.
        NSView *awtContent = [src contentView];
        [awtContent retain];
        NSView *placeholder = [[NSView alloc] initWithFrame:frame];
        [src setContentView:placeholder];
        [placeholder release];

        awtContent.autoresizesSubviews = YES;
        awtContent.autoresizingMask = NSViewWidthSizable | NSViewHeightSizable;
        [awtContent setFrame:[[panel contentView] bounds]];
        [awtContent setWantsLayer:YES];
        [panel setContentView:awtContent];
        [awtContent release];

        // Keep src alive & invisible so AWT doesn't stop its CVDisplayLink/Skia commits.
        [src setAlphaValue:0.0];
        [src setIgnoresMouseEvents:YES];

        gSourceWindow = src;
        gHostedView = awtContent;
        gPanel = panel;
        gSyncLogCount = 0;

        syncPanelSizeToSource();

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

void pixelplayer_set_panel_size(double width, double height) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!gPanel || width <= 0 || height <= 0) return;
        NSRect panelFrame = [gPanel frame];
        NSSize targetSize = NSMakeSize(width, height);
        [CATransaction begin];
        [CATransaction setDisableActions:YES];
        if (!NSEqualSizes(panelFrame.size, targetSize)) {
            CGFloat topY = NSMaxY(panelFrame);
            panelFrame.size = targetSize;
            panelFrame.origin.y = topY - height;
            [gPanel setMinSize:targetSize];
            [gPanel setMaxSize:targetSize];
            [gPanel setFrame:panelFrame display:YES animate:NO];
        }
        if (gHostedView) {
            NSRect contentRect = [gPanel contentRectForFrameRect:panelFrame];
            NSRect targetBounds = NSMakeRect(0, 0, contentRect.size.width, contentRect.size.height);
            CGFloat scale = gPanel.screen ? gPanel.screen.backingScaleFactor : [NSScreen mainScreen].backingScaleFactor;
            if (scale <= 0) scale = 1.0;
            syncHostedViewTree(gHostedView, targetBounds, scale);
        }
        [CATransaction commit];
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
