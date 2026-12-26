// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import com.sun.jna.Pointer
import java.awt.Window
import java.util.concurrent.ConcurrentHashMap

private const val NS_WINDOW_CLOSE_BUTTON = 0L
private const val NS_WINDOW_MINIATURIZE_BUTTON = 1L
private const val NS_WINDOW_ZOOM_BUTTON = 2L
private const val NS_NORMAL_WINDOW_LEVEL = 0L
private const val NS_STATUS_WINDOW_LEVEL = 25L
private const val NS_COLLECTION_BEHAVIOR_DEFAULT = 0L
private const val NS_COLLECTION_BEHAVIOR_CAN_JOIN_ALL_SPACES = 1L shl 0
private const val NS_COLLECTION_BEHAVIOR_STATIONARY = 1L shl 4
private const val NS_COLLECTION_BEHAVIOR_FULL_SCREEN_AUXILIARY = 1L shl 8

private interface ObjCRuntime : Library {
    fun objc_getClass(name: String): Pointer?
    fun sel_registerName(name: String): Pointer?
    fun objc_msgSend(receiver: Pointer?, selector: Pointer?): Pointer?
    fun objc_msgSend(receiver: Pointer?, selector: Pointer?, arg: Long): Pointer?
    fun objc_msgSend(receiver: Pointer?, selector: Pointer?, arg: Byte): Pointer?
    fun objc_msgSend(receiver: Pointer?, selector: Pointer?, arg: Pointer?): Pointer?
}

private interface ObjCRuntimeLong : Library {
    fun objc_msgSend(receiver: Pointer?, selector: Pointer?): Long
}

private interface ObjCRuntimeString : Library {
    fun objc_msgSend(receiver: Pointer?, selector: Pointer?): String?
}

private interface DispatchWork : Callback {
    fun invoke(context: Pointer?)
}

private interface LibSystem : Library {
    fun dispatch_async_f(queue: Pointer, context: Pointer?, work: DispatchWork)
}

private val objc: ObjCRuntime? by lazy {
    if (!Platform.isMac()) return@lazy null
    runCatching { Native.load("objc", ObjCRuntime::class.java) }.getOrNull()
}

private val objcLong: ObjCRuntimeLong? by lazy {
    if (!Platform.isMac()) return@lazy null
    runCatching { Native.load("objc", ObjCRuntimeLong::class.java) }.getOrNull()
}

private val objcString: ObjCRuntimeString? by lazy {
    if (!Platform.isMac()) return@lazy null
    runCatching { Native.load("objc", ObjCRuntimeString::class.java) }.getOrNull()
}

private val libSystem: LibSystem? by lazy {
    if (!Platform.isMac()) return@lazy null
    runCatching { Native.load("System", LibSystem::class.java) }.getOrNull()
}

private val mainQueue: Pointer? by lazy {
    if (!Platform.isMac()) return@lazy null
    runCatching { NativeLibrary.getInstance("System").getGlobalVariableAddress("_dispatch_main_q") }.getOrNull()
}

// Keep JNA callback trampolines alive until AppKit's main queue executes them.
private val pendingWork = ConcurrentHashMap.newKeySet<DispatchWork>()

private fun runOnMacMainThread(block: () -> Unit): Boolean {
    val sys = libSystem ?: return false
    val queue = mainQueue ?: return false
    lateinit var work: DispatchWork
    work = object : DispatchWork {
        override fun invoke(context: Pointer?) {
            try {
                block()
            } catch (t: Throwable) {
                System.err.println("MacWindowHelper main-thread task failed: $t")
            } finally {
                pendingWork.remove(work)
            }
        }
    }
    pendingWork.add(work)
    return try {
        sys.dispatch_async_f(queue, null, work)
        true
    } catch (t: Throwable) {
        pendingWork.remove(work)
        System.err.println("MacWindowHelper dispatch_async_f failed: $t")
        false
    }
}

/**
 * Must be called on the AppKit main thread. Finds the `NSWindow*` matching [title]
 * without touching internal JDK classes (`sun.lwawt.macosx.*`).
 */
private fun findNSWindowByTitle(rt: ObjCRuntime, title: String?): Pointer? {
    val rtLong = objcLong ?: return null
    val rtStr = objcString ?: return null

    val nsAppClass = rt.objc_getClass("NSApplication") ?: return null
    val nsApp = rt.objc_msgSend(nsAppClass, rt.sel_registerName("sharedApplication")) ?: return null

    if (!title.isNullOrEmpty()) {
        val windows = rt.objc_msgSend(nsApp, rt.sel_registerName("windows"))
        if (windows != null) {
            val selCount = rt.sel_registerName("count")
            val selObjectAt = rt.sel_registerName("objectAtIndex:")
            val selTitle = rt.sel_registerName("title")
            val selUtf8 = rt.sel_registerName("UTF8String")
            val count = rtLong.objc_msgSend(windows, selCount)
            for (i in 0L until count) {
                val nsWin = rt.objc_msgSend(windows, selObjectAt, i) ?: continue
                val nsTitle = rt.objc_msgSend(nsWin, selTitle) ?: continue
                val winTitle = rtStr.objc_msgSend(nsTitle, selUtf8)
                if (winTitle == title) return nsWin
            }
        }
    }

    return rt.objc_msgSend(nsApp, rt.sel_registerName("keyWindow"))
        ?: rt.objc_msgSend(nsApp, rt.sel_registerName("mainWindow"))
}

private fun windowTitle(window: Window): String? =
    (window as? java.awt.Frame)?.title ?: (window as? java.awt.Dialog)?.title

/**
 * Hides the standard macOS red/yellow/green traffic light buttons while keeping
 * `NSWindowStyleMaskTitled`, rounded corners, smooth resizing, and native tiling.
 */
fun hideMacTrafficLights(window: Window) {
    if (!Platform.isMac()) return
    val rt = objc ?: return
    val title = windowTitle(window)
    runOnMacMainThread {
        val nsWindow = findNSWindowByTitle(rt, title) ?: return@runOnMacMainThread
        val selButton = rt.sel_registerName("standardWindowButton:") ?: return@runOnMacMainThread
        val selSetHidden = rt.sel_registerName("setHidden:") ?: return@runOnMacMainThread
        for (buttonId in longArrayOf(
            NS_WINDOW_CLOSE_BUTTON,
            NS_WINDOW_MINIATURIZE_BUTTON,
            NS_WINDOW_ZOOM_BUTTON
        )) {
            val button = rt.objc_msgSend(nsWindow, selButton, buttonId) ?: continue
            rt.objc_msgSend(button, selSetHidden, 1.toByte())
        }
        if (title == "PixelPlayer") {
            val nsStringClass = rt.objc_getClass("NSString")
            val selWithUtf8 = rt.sel_registerName("stringWithUTF8String:")
            val selSetUsing = rt.sel_registerName("setFrameUsingName:")
            val selSetAutosave = rt.sel_registerName("setFrameAutosaveName:")
            if (nsStringClass != null && selWithUtf8 != null && selSetAutosave != null) {
                val nsName = rt.objc_msgSend(nsStringClass, selWithUtf8, com.sun.jna.Memory(24).apply { setString(0, "PixelPlayerMainWindow") })
                if (nsName != null) {
                    if (selSetUsing != null) {
                        rt.objc_msgSend(nsWindow, selSetUsing, nsName)
                    }
                    rt.objc_msgSend(nsWindow, selSetAutosave, nsName)
                }
            }
        }
    }
}

/**
 * Hands the current mouse drag to AppKit via `[NSWindow performWindowDragWithEvent:]`,
 * eliminating Compose EDT move stuttering and enabling native macOS edge tiling.
 */
fun performMacNativeWindowDrag(window: Window): Boolean {
    if (!Platform.isMac()) return false
    val rt = objc ?: return false
    val title = windowTitle(window)
    return runOnMacMainThread {
        val nsWindow = findNSWindowByTitle(rt, title) ?: return@runOnMacMainThread
        val nsAppClass = rt.objc_getClass("NSApplication") ?: return@runOnMacMainThread
        val nsApp = rt.objc_msgSend(nsAppClass, rt.sel_registerName("sharedApplication")) ?: return@runOnMacMainThread
        val event = rt.objc_msgSend(nsApp, rt.sel_registerName("currentEvent")) ?: return@runOnMacMainThread
        val selPerformDrag = rt.sel_registerName("performWindowDragWithEvent:") ?: return@runOnMacMainThread
        rt.objc_msgSend(nsWindow, selPerformDrag, event)
    }
}

/**
 * Triggers native macOS minimize (`[NSWindow performMiniaturize:nil]`, falling back
 * to `miniaturize:`) so the Dock captures a live window thumbnail instead of only
 * showing the app icon.
 */
fun minimizeMacWindow(window: Window): Boolean {
    if (!Platform.isMac()) return false
    val rt = objc ?: return false
    val title = windowTitle(window)
    return runOnMacMainThread {
        val nsWindow = findNSWindowByTitle(rt, title) ?: return@runOnMacMainThread
        // Clear any AWT-assigned miniwindowImage so macOS renders a live window thumbnail
        // in the Dock (with the small app badge) instead of only the app icon.
        rt.sel_registerName("setMiniwindowImage:")?.let { rt.objc_msgSend(nsWindow, it, Pointer.NULL) }
        rt.sel_registerName("displayIfNeeded")?.let { rt.objc_msgSend(nsWindow, it) }
        val selPerform = rt.sel_registerName("performMiniaturize:")
        val selMiniaturize = rt.sel_registerName("miniaturize:")
        val sel = if (selPerform != null) selPerform else selMiniaturize
        if (sel != null) {
            rt.objc_msgSend(nsWindow, sel, Pointer.NULL)
        }
    }
}

/**
 * Triggers native macOS fullscreen (`[NSWindow toggleFullScreen:nil]`), matching
 * the standard green button behavior on macOS.
 */
fun toggleMacFullscreen(window: Window): Boolean {
    if (!Platform.isMac()) return false
    val rt = objc ?: return false
    val title = windowTitle(window)
    return runOnMacMainThread {
        val nsWindow = findNSWindowByTitle(rt, title) ?: return@runOnMacMainThread
        val selToggleFs = rt.sel_registerName("toggleFullScreen:") ?: return@runOnMacMainThread
        rt.objc_msgSend(nsWindow, selToggleFs, Pointer.NULL)
    }
}

/**
 * Registers the app's localized Window menu with `[NSApp setWindowsMenu:]` so macOS
 * automatically attaches native window list entries, tiling actions, and custom
 * System Settings App Shortcuts (e.g. Hyperkey+Left/Right).
 */
fun registerMacWindowsMenu(menuTitle: String) {
    if (!Platform.isMac()) return
    val rt = objc ?: return
    val rtLong = objcLong ?: return
    val rtStr = objcString ?: return
    runOnMacMainThread {
        val nsAppClass = rt.objc_getClass("NSApplication") ?: return@runOnMacMainThread
        val nsApp = rt.objc_msgSend(nsAppClass, rt.sel_registerName("sharedApplication")) ?: return@runOnMacMainThread
        val mainMenu = rt.objc_msgSend(nsApp, rt.sel_registerName("mainMenu")) ?: return@runOnMacMainThread
        val selCount = rt.sel_registerName("numberOfItems") ?: return@runOnMacMainThread
        val selItemAt = rt.sel_registerName("itemAtIndex:") ?: return@runOnMacMainThread
        val selTitle = rt.sel_registerName("title") ?: return@runOnMacMainThread
        val selUtf8 = rt.sel_registerName("UTF8String") ?: return@runOnMacMainThread
        val selSubmenu = rt.sel_registerName("submenu") ?: return@runOnMacMainThread
        val selSetWindowsMenu = rt.sel_registerName("setWindowsMenu:") ?: return@runOnMacMainThread

        val count = rtLong.objc_msgSend(mainMenu, selCount)
        val targets = setOf(menuTitle, "Window", "Fenster", "Ventana", "Fenêtre", "Jendela")
        for (i in 0L until count) {
            val item = rt.objc_msgSend(mainMenu, selItemAt, i) ?: continue
            val nsTitle = rt.objc_msgSend(item, selTitle) ?: continue
            val title = rtStr.objc_msgSend(nsTitle, selUtf8) ?: continue
            if (title in targets) {
                val submenu = rt.objc_msgSend(item, selSubmenu) ?: continue
                rt.objc_msgSend(nsApp, selSetWindowsMenu, submenu)
                return@runOnMacMainThread
            }
        }
    }
}

/**
 * Triggers macOS's native `_zoomLeft:` window tiling action when available,
 * falling back to tiling the window to the left half of the current screen.
 */
fun moveMacWindowToLeftHalf(window: Window): Boolean =
    invokeMacWindowTile(window, "_zoomLeft:", left = true)

/**
 * Triggers macOS's native `_zoomRight:` window tiling action when available,
 * falling back to tiling the window to the right half of the current screen.
 */
fun moveMacWindowToRightHalf(window: Window): Boolean =
    invokeMacWindowTile(window, "_zoomRight:", left = false)

private fun invokeMacWindowTile(window: Window, selectorName: String, left: Boolean): Boolean {
    if (!Platform.isMac()) return false
    val rt = objc ?: return false
    val title = windowTitle(window)
    return runOnMacMainThread {
        val nsWindow = findNSWindowByTitle(rt, title) ?: return@runOnMacMainThread
        val sel = rt.sel_registerName(selectorName)
        val selResponds = rt.sel_registerName("respondsToSelector:")
        val rtLong = objcLong
        val canCall = sel != null && selResponds != null && rtLong != null &&
            rt.objc_msgSend(nsWindow, selResponds, sel) != null
        if (canCall && sel != null) {
            rt.objc_msgSend(nsWindow, sel, Pointer.NULL)
        } else {
            val gc = window.graphicsConfiguration ?: return@runOnMacMainThread
            val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
            val b = gc.bounds
            val areaW = b.width - insets.left - insets.right
            val areaH = b.height - insets.top - insets.bottom
            val x = if (left) b.x + insets.left else b.x + insets.left + areaW / 2
            javax.swing.SwingUtilities.invokeLater {
                window.setBounds(x, b.y + insets.top, areaW / 2, areaH)
            }
        }
    }
}

private interface PixelPlayerPanelLib : Library {
    fun pixelplayer_promote_mini_to_panel(utf8Title: String?, alwaysOnTop: Int)
    fun pixelplayer_restore_mini_from_panel()
    fun pixelplayer_set_panel_always_on_top(utf8Title: String?, alwaysOnTop: Int)
    fun pixelplayer_set_panel_size(width: Double, height: Double)
}

private val panelLib: PixelPlayerPanelLib? by lazy {
    if (!Platform.isMac()) return@lazy null
    val candidates = listOfNotNull(
        System.getProperty("user.dir")?.let { "$it/src/main/resources-packaged/macos/libPixelPlayerPanel.dylib" },
        System.getProperty("compose.application.resources.dir")?.let { "$it/macos/libPixelPlayerPanel.dylib" },
        System.getProperty("compose.application.resources.dir")?.let { "$it/libPixelPlayerPanel.dylib" }
    )
    for (path in candidates) {
        val file = java.io.File(path)
        if (file.isFile) {
            val loaded = runCatching { Native.load(file.absolutePath, PixelPlayerPanelLib::class.java) }.getOrNull()
            if (loaded != null) return@lazy loaded
        }
    }
    runCatching { Native.load("PixelPlayerPanel", PixelPlayerPanelLib::class.java) }.getOrNull()
}

fun promoteMacMiniToPanel(window: Window, alwaysOnTop: Boolean) {
    if (!Platform.isMac()) return
    val lib = panelLib
    if (lib != null) {
        lib.pixelplayer_promote_mini_to_panel(windowTitle(window), if (alwaysOnTop) 1 else 0)
    } else {
        setMacAlwaysOnTop(window, alwaysOnTop)
    }
}

fun restoreMacMiniFromPanel() {
    if (!Platform.isMac()) return
    panelLib?.pixelplayer_restore_mini_from_panel()
}

fun setMacMiniPanelSize(width: Double, height: Double) {
    if (!Platform.isMac()) return
    panelLib?.pixelplayer_set_panel_size(width, height)
}

/**
 * Keeps a macOS window above fullscreen apps / Spaces (matching Firefox PiP):
 * clears `FullScreenPrimary`, sets `CanJoinAllSpaces | Stationary | FullScreenAuxiliary`,
 * disables `hidesOnDeactivate`, and raises the window level to `NSStatusWindowLevel`.
 */
fun setMacAlwaysOnTop(window: Window, alwaysOnTop: Boolean) {
    if (!Platform.isMac()) return
    val lib = panelLib
    if (lib != null) {
        lib.pixelplayer_set_panel_always_on_top(windowTitle(window), if (alwaysOnTop) 1 else 0)
        return
    }
    val rt = objc ?: return
    val title = windowTitle(window)
    runOnMacMainThread {
        val nsWindow = findNSWindowByTitle(rt, title)
        if (nsWindow == null) {
            System.err.println("MacWindowHelper.setMacAlwaysOnTop: no NSWindow found for title='$title'")
            return@runOnMacMainThread
        }
        val behavior = if (alwaysOnTop) {
            NS_COLLECTION_BEHAVIOR_CAN_JOIN_ALL_SPACES or
                NS_COLLECTION_BEHAVIOR_FULL_SCREEN_AUXILIARY
        } else {
            NS_COLLECTION_BEHAVIOR_DEFAULT
        }
        val level = if (alwaysOnTop) NS_STATUS_WINDOW_LEVEL else NS_NORMAL_WINDOW_LEVEL
        rt.sel_registerName("setCollectionBehavior:")?.let { sel ->
            rt.objc_msgSend(nsWindow, sel, behavior)
        }
        rt.sel_registerName("setHidesOnDeactivate:")?.let { sel ->
            rt.objc_msgSend(nsWindow, sel, 0.toByte())
        }
        rt.sel_registerName("setLevel:")?.let { sel ->
            rt.objc_msgSend(nsWindow, sel, level)
        }
        if (alwaysOnTop) {
            rt.sel_registerName("orderFrontRegardless")?.let { sel ->
                rt.objc_msgSend(nsWindow, sel)
            }
        }
    }
}
