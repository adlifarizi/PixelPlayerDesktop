// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource as composePainterResource

import com.kayoi.pixelplayerdesktop.di.appModules
import com.kayoi.pixelplayerdesktop.generated.resources.Res
import com.kayoi.pixelplayerdesktop.generated.resources.ic_tray
import com.kayoi.pixelplayerdesktop.generated.resources.ic_tray_macos
import com.kayoi.pixelplayerdesktop.presentation.components.InputFocusTracker
import com.kayoi.pixelplayerdesktop.presentation.components.LocalInputFocusTracker
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowActive
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowChrome
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.LocalWindowMinimized
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.rememberWindowFocused
import com.kayoi.pixelplayerdesktop.presentation.components.chrome.WindowChrome
import com.kayoi.pixelplayerdesktop.presentation.components.miniplayer.ARTWORK_TIER_MAX_WIDTH_DP
import com.kayoi.pixelplayerdesktop.presentation.components.miniplayer.MiniPlayerWindowFrame
import com.kayoi.pixelplayerdesktop.presentation.components.miniplayer.MiniPlayerWindowView
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_MIN_HEIGHT_DP
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_MIN_WIDTH_DP
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_CLOSED_HEIGHT_DP
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_MAX_WIDTH_DP
import com.kayoi.pixelplayerdesktop.utils.window.MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP
import com.kayoi.pixelplayerdesktop.utils.window.CaptionHitAreas
import com.kayoi.pixelplayerdesktop.utils.window.NativeTrackingLimit
import com.kayoi.pixelplayerdesktop.utils.window.miniPlayerHeightCap
import com.kayoi.pixelplayerdesktop.utils.window.miniPlayerBarContentHeightDp
import com.kayoi.pixelplayerdesktop.utils.window.drawerWindowHeightDp
import com.kayoi.pixelplayerdesktop.utils.window.lyricsCapEligible
import com.kayoi.pixelplayerdesktop.utils.window.DrawerAction
import com.kayoi.pixelplayerdesktop.utils.window.resolveDrawerAction
import com.kayoi.pixelplayerdesktop.utils.window.limitNativeMaxTrackingSize
import com.kayoi.pixelplayerdesktop.utils.window.applyWindowBackground
import com.kayoi.pixelplayerdesktop.utils.window.restoreNativeMaxTrackingSize
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavDestination
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavTarget
import com.kayoi.pixelplayerdesktop.presentation.navigation.DesktopNavigator
import com.kayoi.pixelplayerdesktop.presentation.navigation.LocalBackDispatcher
import com.kayoi.pixelplayerdesktop.presentation.navigation.toDefaultTarget
import com.kayoi.pixelplayerdesktop.presentation.screens.MainAppScaffold
import com.kayoi.pixelplayerdesktop.presentation.screens.player.ImmersivePlayerScreen
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.LibrarySubDetail
import com.kayoi.pixelplayerdesktop.presentation.screens.settings.SettingsSection
import com.kayoi.pixelplayerdesktop.presentation.screens.setup.SetupScreen
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.ui.theme.PixelPlayerTheme
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.DynamicColorProcessor
import com.kayoi.pixelplayerdesktop.ui.theme.dynamic.SystemAccentColorProvider
import com.kayoi.pixelplayerdesktop.utils.window.applyNativeWindowAppearance
import com.kayoi.pixelplayerdesktop.utils.window.applyNativeWindowMinimize
import com.kayoi.pixelplayerdesktop.utils.window.applyNativeWindowTransition
import com.kayoi.pixelplayerdesktop.utils.window.AwtWindowDrag
import com.kayoi.pixelplayerdesktop.utils.window.minimizeMacWindow
import com.kayoi.pixelplayerdesktop.utils.window.moveMacWindowToLeftHalf
import com.kayoi.pixelplayerdesktop.utils.window.moveMacWindowToRightHalf
import com.kayoi.pixelplayerdesktop.utils.window.performMacNativeWindowDrag
import com.kayoi.pixelplayerdesktop.utils.window.promoteMacMiniToPanel
import com.kayoi.pixelplayerdesktop.utils.window.registerMacWindowsMenu
import com.kayoi.pixelplayerdesktop.utils.window.restoreMacMiniFromPanel
import com.kayoi.pixelplayerdesktop.utils.window.setMacAlwaysOnTop
import com.kayoi.pixelplayerdesktop.utils.window.setMacMiniPanelSize
import com.kayoi.pixelplayerdesktop.utils.window.toggleMacFullscreen
import com.kayoi.pixelplayerdesktop.utils.window.enterWindowFullscreen
import com.kayoi.pixelplayerdesktop.utils.window.exitWindowFullscreen
import com.kayoi.pixelplayerdesktop.utils.window.installWindowsWindowFrame
import com.kayoi.pixelplayerdesktop.utils.window.isWindowsNativeFrameSupported
import com.kayoi.pixelplayerdesktop.utils.window.releaseWindowsWindowFrame
import io.github.vinceglb.filekit.FileKit
import java.awt.AWTEvent
import java.awt.Dimension
import java.awt.Frame
import java.awt.Insets
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.MouseEvent
import java.awt.event.WindowStateListener
import java.awt.image.BufferedImage
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean
import javax.imageio.ImageIO
import javax.swing.JOptionPane
import javax.swing.SwingUtilities
import kotlin.math.roundToInt
import kotlin.system.exitProcess
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.domain.player.AudioEngine
import com.kayoi.pixelplayerdesktop.domain.model.CrashReport
import com.kayoi.pixelplayerdesktop.lifecycle.AppShutdownCoordinator
import com.kayoi.pixelplayerdesktop.utils.system.CrashReportStore

// 600 x 400 keeps the window inside a half-screen snap zone on a 1280-dp-wide display.
private const val MIN_CONTENT_WIDTH_DP = 600
private const val MIN_CONTENT_HEIGHT_DP = 400

/**
 * Drawer timings. The frame leads its content on the way out: the panel starts revealing
 * while the window is still growing, but stays behind its bottom edge, so the strip being
 * uncovered is always window background rather than lyrics. Closing runs both on the same
 * clock instead, with the bottom edge of the frame pinned to the bottom edge of the panel.
 */
private const val DRAWER_GROW_MS = 200
private const val DRAWER_REVEAL_MS = 240
private const val DRAWER_REVEAL_LEAD_MS = 70L
private const val DRAWER_CONCEAL_MS = 180

/**
 * Parses an ICO resource into a list of [BufferedImage] at every embedded resolution.
 */
private fun loadMultiResolutionIcoImages(resourcePath: String): List<BufferedImage> {
    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(resourcePath)
        ?: return emptyList()
    return try {
        val bytes = stream.use { it.readBytes() }
        if (bytes.size < 6) return emptyList()
        val count = (bytes[4].toInt() and 0xFF) or ((bytes[5].toInt() and 0xFF) shl 8)
        val images = mutableListOf<BufferedImage>()
        for (i in 0 until count) {
            val dirOffset = 6 + i * 16
            if (dirOffset + 16 > bytes.size) break
            val dataSize = ((bytes[dirOffset + 8].toInt() and 0xFF)) or
                    ((bytes[dirOffset + 9].toInt() and 0xFF) shl 8) or
                    ((bytes[dirOffset + 10].toInt() and 0xFF) shl 16) or
                    ((bytes[dirOffset + 11].toInt() and 0xFF) shl 24)
            val dataOffset = ((bytes[dirOffset + 12].toInt() and 0xFF)) or
                    ((bytes[dirOffset + 13].toInt() and 0xFF) shl 8) or
                    ((bytes[dirOffset + 14].toInt() and 0xFF) shl 16) or
                    ((bytes[dirOffset + 15].toInt() and 0xFF) shl 24)
            if (dataOffset + dataSize > bytes.size) continue
            val imageBytes = bytes.copyOfRange(dataOffset, dataOffset + dataSize)
            val isPng = imageBytes.size >= 8 &&
                    imageBytes[0] == 0x89.toByte() && imageBytes[1] == 0x50.toByte() &&
                    imageBytes[2] == 0x4E.toByte() && imageBytes[3] == 0x47.toByte()
            if (isPng) {
                val img = ImageIO.read(java.io.ByteArrayInputStream(imageBytes))
                if (img != null) images.add(img)
            } else {
                if (imageBytes.size < 40) continue
                val bmpWidth = ((imageBytes[4].toInt() and 0xFF)) or
                        ((imageBytes[5].toInt() and 0xFF) shl 8) or
                        ((imageBytes[6].toInt() and 0xFF) shl 16) or
                        ((imageBytes[7].toInt() and 0xFF) shl 24)
                val bmpHeightRaw = ((imageBytes[8].toInt() and 0xFF)) or
                        ((imageBytes[9].toInt() and 0xFF) shl 8) or
                        ((imageBytes[10].toInt() and 0xFF) shl 16) or
                        ((imageBytes[11].toInt() and 0xFF) shl 24)
                val bmpHeight = bmpHeightRaw / 2
                val bpp = ((imageBytes[14].toInt() and 0xFF)) or
                        ((imageBytes[15].toInt() and 0xFF) shl 8)
                if (bpp == 32 && bmpWidth > 0 && bmpHeight > 0) {
                    val img = BufferedImage(bmpWidth, bmpHeight, BufferedImage.TYPE_INT_ARGB)
                    val pixelDataOffset = 40
                    for (y in 0 until bmpHeight) {
                        for (x in 0 until bmpWidth) {
                            val pos = pixelDataOffset + ((bmpHeight - 1 - y) * bmpWidth + x) * 4
                            if (pos + 3 >= imageBytes.size) continue
                            val b = imageBytes[pos].toInt() and 0xFF
                            val g = imageBytes[pos + 1].toInt() and 0xFF
                            val r = imageBytes[pos + 2].toInt() and 0xFF
                            val a = imageBytes[pos + 3].toInt() and 0xFF
                            img.setRGB(x, y, (a shl 24) or (r shl 16) or (g shl 8) or b)
                        }
                    }
                    images.add(img)
                }
            }
        }
        images
    } catch (e: Exception) {
        emptyList()
    }
}

private fun isIgnorableSkikoDisposalException(throwable: Throwable?): Boolean {
    var current = throwable
    while (current != null) {
        if (current is IllegalArgumentException && current.message?.contains("RootNodeOwner is already disposed") == true) {
            return true
        }
        for (suppressed in current.suppressed) {
            if (isIgnorableSkikoDisposalException(suppressed)) {
                return true
            }
        }
        current = current.cause
    }
    return false
}

@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String> = emptyArray()) {
    val isAppStarted = AtomicBoolean(false)
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        if (isIgnorableSkikoDisposalException(throwable)) {
            return@setDefaultUncaughtExceptionHandler
        }
        try {
            CrashReportStore.save(
                CrashReport(
                    timestampMs = System.currentTimeMillis(),
                    appVersion = BuildConfig.APP_VERSION_NAME,
                    osName = System.getProperty("os.name", "Unknown"),
                    osVersion = System.getProperty("os.version", "Unknown"),
                    throwableClass = throwable.javaClass.name,
                    message = throwable.message,
                    stackTrace = throwable.stackTraceToString(),
                    crashedAtStartup = !isAppStarted.get()
                )
            )
        } catch (_: Exception) {
            // Crash reporting must never throw.
        }
        previousHandler?.uncaughtException(thread, throwable)
    }
    // Surface any crash that happened before the app could open (e.g. during Koin or
    // PlayerViewModel construction). The app cannot show an in-app dialog in that case,
    // so a native alert is shown instead. Crashes during normal use are kept on disk so
    // MainAppScaffold can surface them via an in-app dialog on the next launch.
    CrashReportStore.load()?.let { report ->
        if (report.crashedAtStartup) {
            showNativeCrashAlert(report)
            CrashReportStore.delete()
        }
    }

    val osName = System.getProperty("os.name", "").lowercase()
    if (osName.contains("mac") || osName.contains("darwin")) {
        System.setProperty("apple.awt.application.appearance", "system")
    }
    val appStartTime = System.currentTimeMillis()
    val isBenchmark = args.contains("--benchmark-first-frame")
    AppShutdownCoordinator.registerShutdownHook()
    FileKit.init("com.kayoi.pixelplayerdesktop")
    application {
        val windowPrefs = remember { java.util.prefs.Preferences.userNodeForPackage(WindowPlacement::class.java).node("pixelplayer-main-window") }
        val windowState = rememberWindowState(
            placement = if (windowPrefs.getBoolean("maximized", true)) {
                WindowPlacement.Maximized
            } else {
                WindowPlacement.Floating
            },
            position = if (windowPrefs.getInt("x", Int.MIN_VALUE) != Int.MIN_VALUE &&
                windowPrefs.getInt("y", Int.MIN_VALUE) != Int.MIN_VALUE
            ) {
                WindowPosition.Absolute(
                    windowPrefs.getInt("x", 0).dp,
                    windowPrefs.getInt("y", 0).dp
                )
            } else {
                WindowPosition.PlatformDefault
            },
            width = windowPrefs.getInt("width", 1100).coerceAtLeast(600).dp,
            height = windowPrefs.getInt("height", 800).coerceAtLeast(400).dp
        )

        LaunchedEffect(Unit) {
            // Only mark the app as "started" once the first composition completes. Any crash
            // before this point (Koin, PlayerViewModel, initial shell) is a startup crash.
            isAppStarted.set(true)
        }

    val koin = remember {
        val existing = GlobalContext.getOrNull()
        if (existing == null) {
            startKoin {
                modules(appModules)
            }.koin
        } else {
            existing.get()
        }
    }

    val playerViewModel = remember { koin.get<PlayerViewModel>() }
    val audioEngine = remember { koin.get<AudioEngine>() }
    val initialSetupDone by playerViewModel.initialSetupDone.collectAsState()
    val isDarkTheme by playerViewModel.isDarkMode.collectAsState()
    val uiScale by playerViewModel.uiScale.collectAsState()
    val currentSong by playerViewModel.currentSong.collectAsState()
    val queue by playerViewModel.queue.collectAsState()
    val playerInfo by playerViewModel.playerInfo.collectAsState()
    val closeToTray by playerViewModel.closeToTray.collectAsState()
    val showMenuBar by playerViewModel.showMenuBar.collectAsState()
    val isMiniPlayerMode by playerViewModel.isMiniPlayerMode.collectAsState()
    val isMiniPlayerAlwaysOnTop by playerViewModel.isMiniPlayerAlwaysOnTop.collectAsState()
    val isImmersivePlayerOpen by playerViewModel.isImmersivePlayerOpen.collectAsState()
    val miniPlayerWidthDp by playerViewModel.miniPlayerWidthDp.collectAsState()
    val miniPlayerHeightDp by playerViewModel.miniPlayerHeightDp.collectAsState()
    var isWindowVisible by remember { mutableStateOf(true) }
    var isExiting by remember { mutableStateOf(false) }
    // The real Compose window, captured from the Window content. Placement changes are issued
    // against it directly because Compose's `WindowState` listeners lag behind AWT fullscreen
    // transitions.
    var hostWindow by remember { mutableStateOf<ComposeWindow?>(null) }
    // Where the window was before the fullscreen stage took it over, so leaving the stage
    // restores the same windowed state it was entered from (maximized stays maximized,
    // floating stays floating).
    var placementBeforeImmersive by remember { mutableStateOf<WindowPlacement?>(null) }
    LaunchedEffect(isImmersivePlayerOpen, hostWindow) {
        val window = hostWindow ?: return@LaunchedEffect
        if (isImmersivePlayerOpen) {
            if (placementBeforeImmersive == null) {
                placementBeforeImmersive = window.placement
            }
            if (enterWindowFullscreen(window)) {
                windowState.placement = WindowPlacement.Fullscreen
            }
        } else {
            val previous = placementBeforeImmersive ?: return@LaunchedEffect
            exitWindowFullscreen(window, previous)
            windowState.placement = previous
            placementBeforeImmersive = null
        }
    }

    // Stopping playback / clearing the queue clears currentSong and leaves the stage with
    // nothing to show; close it so the app falls back to the shell. (A track simply ending keeps
    // the song on screen, which is the nicer fullscreen behaviour.)
    LaunchedEffect(currentSong) {
        if (currentSong == null) playerViewModel.exitImmersivePlayer()
    }

    val exitApp: () -> Unit = remember(audioEngine) {
        {
            if (!isExiting) {
                isExiting = true
                isWindowVisible = false
                AppShutdownCoordinator.shutdownAndExit(audioEngine = audioEngine) {
                    SwingUtilities.invokeLater {
                        exitApplication()
                    }
                }
            }
        }
    }

    val searchFocusRequester = remember { FocusRequester() }
    var isInputActive by remember { mutableStateOf(false) }
    val inputFocusTracker = remember { InputFocusTracker { isInputActive = it } }
    var isQueueSidePanelOpen by remember { mutableStateOf(true) }

    val backDispatcher = remember { DesktopBackDispatcher() }
    val defaultTabKey by playerViewModel.defaultTab.collectAsState()
    val initialNavTarget = remember(defaultTabKey) {
        DesktopNavDestination.entries.firstOrNull { it.name == defaultTabKey }?.toDefaultTarget() ?: DesktopNavDestination.HOME.toDefaultTarget()
    }
    val navigator = remember { DesktopNavigator(initialNavTarget) }

    var lastNavTimestamp by remember { mutableStateOf(0L) }
    val triggerBack: () -> Unit = remember(backDispatcher) {
        {
            val now = System.currentTimeMillis()
            if (now - lastNavTimestamp > 350L) {
                lastNavTimestamp = now
                backDispatcher.dispatchBack()
            }
        }
    }
    val triggerForward: () -> Unit = remember(backDispatcher) {
        {
            val now = System.currentTimeMillis()
            if (now - lastNavTimestamp > 350L) {
                lastNavTimestamp = now
                backDispatcher.dispatchForward()
            }
        }
    }

    val isWindows = remember { System.getProperty("os.name").startsWith("Windows", ignoreCase = true) }
    val isMac = remember { System.getProperty("os.name").contains("mac", ignoreCase = true) }

    // Windows keeps a real frame and only hides its caption (see WindowsWindowFrame.kt), which
    // is what gives the drag the native snap previews and layouts flyout. Everywhere else the
    // frame is removed outright and the Compose drag stands in for it.
    val usesNativeFrame = remember { isWindowsNativeFrameSupported }

    // Where Compose draws the window controls, published to the window procedure so Windows can
    // treat those points as the window's own caption buttons (snap layouts flyout on maximize,
    // system menu on right-click, the platform's click handling). Without it they are just
    // client-side buttons that happen to sit in the title bar row.
    val captionAreas = remember { if (usesNativeFrame) CaptionHitAreas() else null }

    val icoIconImages = remember {
        if (isWindows) loadMultiResolutionIcoImages("icons/icon.ico") else emptyList()
    }
    val isLinux = remember { System.getProperty("os.name").contains("linux", ignoreCase = true) }

    DisposableEffect(triggerBack, triggerForward, isLinux) {
        val mouseListener = AWTEventListener { event ->
            if (event is MouseEvent && event.id == MouseEvent.MOUSE_RELEASED) {
                // OpenJDK on X11 maps side buttons 8/9 to AWT 6/7; buttons 4/5 are horizontal scroll.
                val isBack = if (isLinux) event.button == 6 else event.button == 4
                val isForward = if (isLinux) event.button == 7 else event.button == 5
                if (isBack) {
                    triggerBack()
                } else if (isForward) {
                    triggerForward()
                }
            }
        }
        Toolkit.getDefaultToolkit().addAWTEventListener(
            mouseListener,
            AWTEvent.MOUSE_EVENT_MASK
        )
        onDispose {
            Toolkit.getDefaultToolkit().removeAWTEventListener(mouseListener)
        }
    }

    // System-Based Dynamic Theme (Windows / Linux Accent Color)
    val persistedAccent = playerViewModel.themeStateHolder.lastKnownAccentColor.value
    val initialAccent = remember {
        persistedAccent?.let { Color(it) } ?: SystemAccentColorProvider.defaultAccentColor
    }
    val systemColorSchemePair by produceState(
        initialValue = remember(initialAccent) { DynamicColorProcessor.generateColorSchemePair(initialAccent) }
    ) {
        val systemSeed = withContext(Dispatchers.IO) {
            SystemAccentColorProvider.getSystemAccentColor()
        }
        if (persistedAccent == null || Color(persistedAccent) != systemSeed) {
            playerViewModel.themeStateHolder.updateLastKnownAccentColor(systemSeed.toArgb())
        }
        if (systemSeed != initialAccent) {
            value = DynamicColorProcessor.generateColorSchemePair(systemSeed)
        }
    }
    val systemColorScheme = if (isDarkTheme) systemColorSchemePair.dark else systemColorSchemePair.light

    // Scan user's library on launch if setup already completed
    LaunchedEffect(initialSetupDone) {
        if (initialSetupDone) {
            playerViewModel.scanLibrary()
        }
    }

    LaunchedEffect(currentSong?.id) {
        if (currentSong != null && queue.isNotEmpty()) {
            if (windowState.size.width >= 800.dp) {
                isQueueSidePanelOpen = true
            }
        }
    }

    if (isBenchmark) {
        LaunchedEffect(Unit) {
            val ttf = System.currentTimeMillis() - appStartTime
            println("TIME_TO_FIRST_FRAME: ${ttf}ms")
            exitApp()
        }
    }

    Tray(
        icon = composePainterResource(if (isMac) Res.drawable.ic_tray_macos else Res.drawable.ic_tray),
        tooltip = "PixelPlayer",
        onAction = {
            isWindowVisible = true
            windowState.isMinimized = false
        },
        menu = {
            Item(
                text = "Open PixelPlayer",
                onClick = {
                    isWindowVisible = true
                    windowState.isMinimized = false
                }
            )
            Item(
                text = if (isMiniPlayerMode) "Switch to Full Player" else "Switch to Mini Player",
                onClick = {
                    isWindowVisible = true
                    playerViewModel.toggleMiniPlayerMode()
                }
            )
            Item(
                text = if (playerInfo.isPlaying) "Pause" else "Play",
                onClick = { playerViewModel.togglePlayPause() }
            )
            Item(
                text = "Next",
                onClick = { playerViewModel.playNext() }
            )
            Item(
                text = "Previous",
                onClick = { playerViewModel.playPrevious() }
            )
            Separator()
            Item(
                text = "Quit",
                onClick = exitApp
            )
        }
    )

    // Closing the window hides it to the tray when that is enabled, and quits otherwise. The
    // custom frame's close button goes through the same door.
    val requestClose: () -> Unit = {
        if (closeToTray) {
            isWindowVisible = false
        } else {
            exitApp()
        }
    }

    Window(
        visible = isWindowVisible && !isMiniPlayerMode,
        onCloseRequest = requestClose,
        title = "PixelPlayer",
        icon = painterResource("icons/icon.png"),
        state = windowState,
        // The app draws its own title bar (see AppTopBar), so the OS caption is removed. On
        // Windows the frame itself stays — hidden by the window procedure — because that is
        // what keeps snapping, the maximize animation and the resize border native. Elsewhere
        // the frame goes and Compose's edge resizers take over, which is why the thickness is
        // only about the grab band.
        decoration = if (usesNativeFrame || isMac) {
            WindowDecoration.SystemDefault
        } else {
            WindowDecoration.Undecorated(resizerThickness = 6.dp)
        },
        onPreviewKeyEvent = { keyEvent ->
            // Any key press wakes the fullscreen stage's auto-hidden chrome, even for keys the
            // handler below consumes (or ignores while the stage is open).
            if (keyEvent.type == KeyEventType.KeyDown && playerViewModel.isImmersivePlayerOpen.value) {
                playerViewModel.notifyImmersiveInteraction()
            }
            val isModifier = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
            if (keyEvent.type == KeyEventType.KeyDown) {
                when {
                    isModifier && keyEvent.key == Key.Comma -> {
                        if (playerViewModel.isImmersivePlayerOpen.value) {
                            playerViewModel.exitImmersivePlayer()
                        }
                        navigator.navigate(DesktopNavTarget.Settings())
                        true
                    }
                    isModifier && keyEvent.key == Key.K -> {
                        if (playerViewModel.isImmersivePlayerOpen.value) {
                            // The search bar lives in the shell behind the stage; in the stage
                            // Ctrl+K opens the lyrics search instead.
                            playerViewModel.requestImmersiveLyricsSearch()
                            true
                        } else {
                            searchFocusRequester.requestFocus()
                            true
                        }
                    }
                    isModifier && keyEvent.key == Key.DirectionRight -> {
                        if (!isInputActive) {
                            playerViewModel.playNext()
                            true
                        } else {
                            false
                        }
                    }
                    isModifier && keyEvent.key == Key.DirectionLeft -> {
                        if (!isInputActive) {
                            playerViewModel.playPrevious()
                            true
                        } else {
                            false
                        }
                    }
                    !isModifier && !keyEvent.isAltPressed && !isInputActive && keyEvent.key == Key.DirectionRight -> {
                        playerViewModel.seekForward(5000L)
                        true
                    }
                    !isModifier && !keyEvent.isAltPressed && !isInputActive && keyEvent.key == Key.DirectionLeft -> {
                        playerViewModel.seekBackward(5000L)
                        true
                    }
                    isModifier && keyEvent.key == Key.DirectionUp -> {
                        val currentVol = playerViewModel.playerInfo.value.volume
                        playerViewModel.setVolume((currentVol + 0.05f).coerceIn(0f, 1f))
                        true
                    }
                    isModifier && keyEvent.key == Key.DirectionDown -> {
                        val currentVol = playerViewModel.playerInfo.value.volume
                        playerViewModel.setVolume((currentVol - 0.05f).coerceIn(0f, 1f))
                        true
                    }
                    keyEvent.key == Key.M && !isInputActive && !isModifier -> {
                        playerViewModel.toggleMute()
                        true
                    }
                    isModifier && keyEvent.key == Key.S -> {
                        playerViewModel.toggleShuffle()
                        true
                    }
                    isModifier && keyEvent.key == Key.R -> {
                        playerViewModel.cycleRepeatMode()
                        true
                    }
                    keyEvent.key == Key.L && !isInputActive && !isModifier -> {
                        playerViewModel.toggleFavoriteCurrentSong()
                        true
                    }
                    (isModifier || keyEvent.isAltPressed) && keyEvent.key == Key.Q -> {
                        if (playerViewModel.isImmersivePlayerOpen.value) {
                            false
                        } else {
                            isQueueSidePanelOpen = !isQueueSidePanelOpen
                            true
                        }
                    }
                    isModifier && keyEvent.isShiftPressed && keyEvent.key == Key.M -> {
                        playerViewModel.toggleMiniPlayerMode()
                        true
                    }
                    keyEvent.key == Key.F11 -> {
                        when {
                            playerViewModel.isImmersivePlayerOpen.value -> {
                                playerViewModel.exitImmersivePlayer()
                            }
                            playerViewModel.currentSong.value != null && !isMiniPlayerMode -> {
                                // F11 is the fullscreen player: the window goes fullscreen and the
                                // shell is replaced by the now-playing stage.
                                playerViewModel.enterImmersivePlayer()
                            }
                            else -> {
                                // Nothing to stage (no current song, or the mini player owns the
                                // window): leave the window alone. F11 is the fullscreen player, not
                                // a plain window-fullscreen shortcut, so the shell (and its
                                // window-control pill) stays exactly as it is.
                            }
                        }
                        true
                    }
                    keyEvent.key == Key.Spacebar && !isInputActive -> {
                        playerViewModel.togglePlayPause()
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.DirectionLeft -> {
                        triggerBack()
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.DirectionRight -> {
                        triggerForward()
                        true
                    }
                    (isModifier && keyEvent.key == Key.Slash) || keyEvent.key == Key.F1 -> {
                        playerViewModel.toggleShortcutsDialog()
                        true
                    }
                    isModifier && (keyEvent.key == Key.Equals || keyEvent.key == Key.Plus || keyEvent.key == Key.NumPadAdd) -> {
                        playerViewModel.adjustUiScale(0.10f)
                        true
                    }
                    isModifier && (keyEvent.key == Key.Minus || keyEvent.key == Key.NumPadSubtract) -> {
                        playerViewModel.adjustUiScale(-0.10f)
                        true
                    }
                    isModifier && (keyEvent.key == Key.Zero || keyEvent.key == Key.NumPad0) -> {
                        playerViewModel.resetUiScale()
                        true
                    }
                    else -> false
                }
            } else if (keyEvent.type == KeyEventType.KeyUp) {
                when {
                    (isModifier && keyEvent.key == Key.Slash) || keyEvent.key == Key.F1 -> true
                    isModifier && (keyEvent.key == Key.Equals || keyEvent.key == Key.Plus || keyEvent.key == Key.NumPadAdd ||
                        keyEvent.key == Key.Minus || keyEvent.key == Key.NumPadSubtract ||
                        keyEvent.key == Key.Zero || keyEvent.key == Key.NumPad0) -> true
                    keyEvent.isAltPressed && (keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.DirectionRight) -> true
                    isModifier && (keyEvent.key == Key.K || keyEvent.key == Key.S || keyEvent.key == Key.R || keyEvent.key == Key.Q) -> true
                    isModifier && !isInputActive && (keyEvent.key == Key.DirectionRight || keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.DirectionUp || keyEvent.key == Key.DirectionDown) -> true
                    !isModifier && !keyEvent.isAltPressed && !isInputActive && (keyEvent.key == Key.DirectionRight || keyEvent.key == Key.DirectionLeft) -> true
                    keyEvent.isAltPressed && keyEvent.key == Key.Q -> true
                    keyEvent.key == Key.F11 -> true
                    (keyEvent.key == Key.M || keyEvent.key == Key.L || keyEvent.key == Key.Spacebar) && !isInputActive && !isModifier -> true
                    else -> false
                }
            } else {
                false
            }
         }
    ) {
        DisposableEffect(Unit) {
            if (java.awt.Desktop.isDesktopSupported()) {
                val desktop = java.awt.Desktop.getDesktop()
                if (desktop.isSupported(java.awt.Desktop.Action.APP_PREFERENCES)) {
                    desktop.setPreferencesHandler {
                        SwingUtilities.invokeLater {
                            if (playerViewModel.isImmersivePlayerOpen.value) {
                                playerViewModel.exitImmersivePlayer()
                            }
                            playerViewModel.setMiniPlayerMode(false)
                            isWindowVisible = true
                            windowState.isMinimized = false
                            navigator.navigate(DesktopNavTarget.Settings())
                        }
                    }
                }
                if (desktop.isSupported(java.awt.Desktop.Action.APP_ABOUT)) {
                    desktop.setAboutHandler {
                        SwingUtilities.invokeLater {
                            if (playerViewModel.isImmersivePlayerOpen.value) {
                                playerViewModel.exitImmersivePlayer()
                            }
                            playerViewModel.setMiniPlayerMode(false)
                            isWindowVisible = true
                            windowState.isMinimized = false
                            navigator.navigate(DesktopNavTarget.Settings(section = SettingsSection.ABOUT))
                        }
                    }
                }
            }
            onDispose {}
        }

        val windowMenuTitle = stringResource(Res.string.menu_window)
        LaunchedEffect(windowMenuTitle) {
            if (isMac) {
                // Allow Compose Desktop's AWT MenuBar to populate [NSApp mainMenu] first.
                delay(250L)
                registerMacWindowsMenu(windowMenuTitle)
            }
        }

        if (isMac || showMenuBar) {
        MenuBar {
            Menu(stringResource(Res.string.menu_edit), mnemonic = 'E') {
                Item(
                    stringResource(Res.string.menu_search),
                    shortcut = KeyShortcut(Key.K, meta = isMac, ctrl = !isMac),
                    onClick = {
                        if (playerViewModel.isImmersivePlayerOpen.value) {
                            playerViewModel.requestImmersiveLyricsSearch()
                        } else {
                            searchFocusRequester.requestFocus()
                        }
                    }
                )
                if (!isMac) {
                    Separator()
                    Item(
                        stringResource(Res.string.settings_title),
                        shortcut = KeyShortcut(Key.Comma, ctrl = true),
                        onClick = {
                            if (playerViewModel.isImmersivePlayerOpen.value) {
                                playerViewModel.exitImmersivePlayer()
                            }
                            navigator.navigate(DesktopNavTarget.Settings())
                        }
                    )
                }
            }
            Menu(stringResource(Res.string.menu_view), mnemonic = 'V') {
                Item(
                    if (isMiniPlayerMode) {
                        stringResource(Res.string.menu_switch_to_full_player)
                    } else {
                        stringResource(Res.string.menu_switch_to_mini_player)
                    },
                    shortcut = KeyShortcut(Key.M, meta = isMac, ctrl = !isMac, shift = true),
                    onClick = { playerViewModel.toggleMiniPlayerMode() }
                )
                Separator()
                Item(
                    stringResource(Res.string.menu_toggle_full_screen),
                    shortcut = if (isMac) {
                        KeyShortcut(Key.F, ctrl = true, meta = true)
                    } else {
                        KeyShortcut(Key.F11)
                    },
                    onClick = {
                        if (isMac) {
                            toggleMacFullscreen(window)
                        } else {
                            windowState.placement =
                                if (windowState.placement == WindowPlacement.Fullscreen) {
                                    WindowPlacement.Floating
                                } else {
                                    WindowPlacement.Fullscreen
                                }
                        }
                    }
                )
            }
            Menu(stringResource(Res.string.menu_controls), mnemonic = 'C') {
                Item(
                    if (playerInfo.isPlaying) {
                        stringResource(Res.string.menu_pause)
                    } else {
                        stringResource(Res.string.menu_play)
                    },
                    shortcut = KeyShortcut(Key.Spacebar),
                    onClick = { playerViewModel.togglePlayPause() }
                )
                Item(
                    stringResource(Res.string.menu_next_track),
                    shortcut = KeyShortcut(Key.DirectionRight, meta = isMac, ctrl = !isMac),
                    onClick = { playerViewModel.playNext() }
                )
                Item(
                    stringResource(Res.string.menu_previous_track),
                    shortcut = KeyShortcut(Key.DirectionLeft, meta = isMac, ctrl = !isMac),
                    onClick = { playerViewModel.playPrevious() }
                )
            }
            Menu(stringResource(Res.string.menu_window), mnemonic = 'W') {
                Item(
                    stringResource(Res.string.menu_minimize),
                    shortcut = KeyShortcut(Key.M, meta = isMac, ctrl = !isMac),
                    onClick = {
                        if (isMac) {
                            minimizeMacWindow(window)
                        } else if (!applyNativeWindowMinimize(window)) {
                            windowState.isMinimized = true
                        }
                    }
                )
                Item(
                    if (isMac) stringResource(Res.string.menu_zoom) else stringResource(Res.string.menu_maximize),
                    onClick = {
                        if (isMac) {
                            toggleMacFullscreen(window)
                        } else if (windowState.placement == WindowPlacement.Maximized) {
                            windowState.placement = WindowPlacement.Floating
                        } else {
                            windowState.placement = WindowPlacement.Maximized
                        }
                    }
                )
                if (isMac) {
                    Separator()
                    Item(
                        stringResource(Res.string.menu_move_window_left),
                        onClick = { moveMacWindowToLeftHalf(window) }
                    )
                    Item(
                        stringResource(Res.string.menu_move_window_right),
                        onClick = { moveMacWindowToRightHalf(window) }
                    )
                    Separator()
                    Item(
                        stringResource(Res.string.menu_bring_all_to_front),
                        onClick = {
                            window.toFront()
                            window.requestFocus()
                        }
                    )
                }
                Separator()
                Item(
                    stringResource(Res.string.menu_show_main_window),
                    onClick = {
                        isWindowVisible = true
                        windowState.isMinimized = false
                    }
                )
            }
            Menu(stringResource(Res.string.menu_help), mnemonic = 'H') {
                Item(
                    "PixelPlayer Desktop",
                    enabled = isMac.not(),
                    onClick = {
                        if (playerViewModel.isImmersivePlayerOpen.value) {
                            playerViewModel.exitImmersivePlayer()
                        }
                        navigator.navigate(DesktopNavTarget.Settings(section = SettingsSection.ABOUT))
                    }
                )
            }
        }
        }

        // Hide the caption of the real frame before the window is first shown, so the bar the
        // app paints is the only title bar there is.
        DisposableEffect(window, usesNativeFrame) {
            val frameHandle = if (usesNativeFrame) installWindowsWindowFrame(window, captionAreas) else null
            onDispose { releaseWindowsWindowFrame(frameHandle) }
        }

        // Publish the real window to the placement effects above (and the F11 handler) once it
        // exists. Assigning the same instance is a no-op for Compose state.
        SideEffect { hostWindow = window }

        DisposableEffect(window) {
            if (icoIconImages.isNotEmpty()) {
                window.iconImages = icoIconImages
            }

            // minimumSize is in physical pixels on Windows; insets use logical units.
            fun applyMinimumContentSize() {
                val insets = window.insets ?: Insets(0, 0, 0, 0)
                val dpiScale = if (isWindows) {
                    window.graphicsConfiguration?.defaultTransform?.scaleX ?: 1.0
                } else {
                    1.0
                }
                val target = Dimension(
                    (MIN_CONTENT_WIDTH_DP * dpiScale).roundToInt() +
                        (insets.left * dpiScale).roundToInt() +
                        (insets.right * dpiScale).roundToInt(),
                    (MIN_CONTENT_HEIGHT_DP * dpiScale).roundToInt() +
                        (insets.top * dpiScale).roundToInt() +
                        (insets.bottom * dpiScale).roundToInt()
                )
                if (window.minimumSize != target) {
                    window.minimumSize = target
                }
            }
            applyMinimumContentSize()
            // Insets can be zero before the window is displayable.
            SwingUtilities.invokeLater(::applyMinimumContentSize)

            fun availableScreenBounds(): Rectangle? {
                val config = window.graphicsConfiguration ?: return null
                val insets = Toolkit.getDefaultToolkit().getScreenInsets(config)
                val bounds = config.bounds
                return Rectangle(
                    bounds.x + insets.left,
                    bounds.y + insets.top,
                    bounds.width - insets.left - insets.right,
                    bounds.height - insets.top - insets.bottom
                )
            }

            fun updateMaximizedBounds() {
                if (!isWindows) return
                window.maximizedBounds = availableScreenBounds() ?: return
            }

            updateMaximizedBounds()

            // Restoring from maximized should not shrink back to the previous floating
            // height on Windows; stretch the window to the full available height of its
            // monitor. With the real frame installed the window manager restores the bounds
            // it remembers, including a snapped half, so this correction would undo it.
            val windowStateListener = WindowStateListener { event ->
                if (!isWindows || usesNativeFrame) return@WindowStateListener
                val wasMaximized = (event.oldState and Frame.MAXIMIZED_BOTH) != 0
                val isMaximized = (event.newState and Frame.MAXIMIZED_BOTH) != 0
                if (wasMaximized && !isMaximized) {
                    SwingUtilities.invokeLater {
                        if ((window.extendedState and Frame.MAXIMIZED_BOTH) != 0 || !window.isShowing) {
                            return@invokeLater
                        }
                        val available = availableScreenBounds() ?: return@invokeLater
                        val current = window.bounds
                        val width = current.width.coerceAtMost(available.width)
                        val minVisibleMargin = 120
                        val minX = available.x - width + minVisibleMargin
                        val maxX = available.x + available.width - minVisibleMargin
                        val x = current.x.coerceIn(minX, maxX.coerceAtLeast(minX))
                        val target = Rectangle(x, available.y, width, available.height)
                        if (window.bounds != target) {
                            window.bounds = target
                        }
                    }
                }
            }
            window.addWindowStateListener(windowStateListener)

            val componentListener = object : ComponentAdapter() {
                private fun saveWindowBounds() {
                    val isMax = windowState.placement == WindowPlacement.Maximized
                    windowPrefs.putBoolean("maximized", isMax)
                    if (!isMax && windowState.placement == WindowPlacement.Floating) {
                        windowPrefs.putInt("x", window.x)
                        windowPrefs.putInt("y", window.y)
                        windowPrefs.putInt("width", window.width)
                        windowPrefs.putInt("height", window.height)
                    }
                    runCatching { windowPrefs.flush() }
                }
                override fun componentMoved(e: ComponentEvent?) {
                    updateMaximizedBounds()
                    // Keep the minimum size in sync with the monitor's DPI.
                    applyMinimumContentSize()
                    saveWindowBounds()
                }
                override fun componentResized(e: ComponentEvent?) {
                    updateMaximizedBounds()
                    saveWindowBounds()
                }
            }
            window.addComponentListener(componentListener)

            onDispose {
                window.removeComponentListener(componentListener)
                window.removeWindowStateListener(windowStateListener)
            }
        }

        DisposableEffect(window, isDarkTheme) {
            applyNativeWindowAppearance(window, isDarkTheme)
            onDispose {}
        }

        val navDispatcherOwner = LocalNavigationEventDispatcherOwner.current
        DisposableEffect(navDispatcherOwner, triggerBack) {
            val dispatcher = navDispatcherOwner?.navigationEventDispatcher ?: return@DisposableEffect onDispose {}
            val handler = object : NavigationEventHandler<NavigationEventInfo>(
                object : NavigationEventInfo() {},
                true
            ) {
                override fun onBackCompleted() {
                    triggerBack()
                }
            }
            dispatcher.addHandler(handler)
            onDispose {
                handler.remove()
            }
        }

        val baseDensity = LocalDensity.current
        val scaledDensity = remember(baseDensity, uiScale) {
            Density(
                density = baseDensity.density * uiScale,
                fontScale = baseDensity.fontScale
            )
        }

        // Everything the OS frame used to provide, wired to the Compose title bar the app
        // paints itself. A fullscreen window is pinned; a maximized one is restored the way a
        // native title bar restores it, so pulling the bar down brings the window back.
        //
        // Maximizing asks the window manager first: that is the path that carries the
        // platform's own maximize/restore transition, and the state listeners bring the
        // result back into WindowState. Setting the placement directly stays as the fallback
        // for platforms that do not expose the command.
        val maximizeWindow: () -> Unit = {
            if (!applyNativeWindowTransition(window, maximize = true) &&
                windowState.placement != WindowPlacement.Maximized
            ) {
                windowState.placement = WindowPlacement.Maximized
            }
        }
        val restoreWindow: () -> Unit = {
            if (!applyNativeWindowTransition(window, maximize = false) &&
                windowState.placement != WindowPlacement.Floating
            ) {
                windowState.placement = WindowPlacement.Floating
            }
        }
        val windowDrag = remember(window, usesNativeFrame) {
            AwtWindowDrag(
                window = window,
                canStart = { windowState.placement != WindowPlacement.Fullscreen },
                snapping = false,
                nativeMove = if (isMac) ({ performMacNativeWindowDrag(window) }) else null,
                restoreFromMaximized = {
                    if (windowState.placement == WindowPlacement.Maximized) {
                        windowState.placement = WindowPlacement.Floating
                    }
                },
                onMaximizeCommitted = {
                    // The drag has already laid the window out over the work area; this only
                    // turns that into the maximized state so a later drag restores it again.
                    if (windowState.placement != WindowPlacement.Maximized) {
                        maximizeWindow()
                    }
                },
                // No message-driven move loop here: the title bar's own drag regions answer
                // HTCAPTION to the shell, which is what runs the real move loop. Everything
                // else (the mini player, the setup wizard) keeps the Compose drag.
            )
        }
        val windowChrome = WindowChrome(
            isAvailable = true,
            captionAreas = captionAreas,
            isMaximized = windowState.placement == WindowPlacement.Maximized,
            // The stage paints its own exit pill and covers the shell, so the shell's window
            // controls only hide while it is open. Tying this to the stage (not raw placement)
            // guarantees the pill is back the instant the stage closes, even while AWT's
            // asynchronous fullscreen exit is still settling.
            isFullscreen = isImmersivePlayerOpen && windowState.placement == WindowPlacement.Fullscreen,
            onMinimize = {
                if (isMac) {
                    if (!minimizeMacWindow(window)) {
                        windowState.isMinimized = true
                    }
                } else if (!applyNativeWindowMinimize(window)) {
                    windowState.isMinimized = true
                }
            },
            onToggleMaximize = {
                if (isMac) {
                    if (!toggleMacFullscreen(window)) {
                        if (windowState.placement == WindowPlacement.Maximized) {
                            restoreWindow()
                        } else {
                            maximizeWindow()
                        }
                    }
                } else if (windowState.placement == WindowPlacement.Maximized) {
                    restoreWindow()
                } else {
                    maximizeWindow()
                }
            },
            onClose = requestClose,
            drag = windowDrag
        )

        val isWindowFocused = rememberWindowFocused(window)
        val isWindowActive = isWindowFocused &&
            !windowState.isMinimized &&
            isWindowVisible &&
            !isMiniPlayerMode

        CompositionLocalProvider(
            LocalDensity provides scaledDensity,
            LocalWindowMinimized provides windowState.isMinimized,
            LocalWindowActive provides isWindowActive,
            LocalInputFocusTracker provides inputFocusTracker,
            LocalBackDispatcher provides backDispatcher,
            LocalWindowChrome provides windowChrome
        ) {
            PixelPlayerTheme(
                darkTheme = isDarkTheme,
                colorSchemeOverride = systemColorScheme
            ) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val systemDefaultLocale = remember { java.util.Locale.getDefault() }
                    val appLanguage by playerViewModel.appLanguage.collectAsState()
                    val targetLocale = remember(appLanguage) {
                        if (appLanguage == "system") systemDefaultLocale else java.util.Locale.forLanguageTag(appLanguage)
                    }
                    java.util.Locale.setDefault(targetLocale)
                    androidx.compose.runtime.key(appLanguage) {
                        if (!initialSetupDone) {
                            SetupScreen(
                            viewModel = playerViewModel,
                            onSetupComplete = {
                                playerViewModel.setInitialSetupDone(true)
                                playerViewModel.scanLibrary(forceRescan = true)
                            }
                        )
                    } else {
                        val isImmersiveStageVisible = isImmersivePlayerOpen && currentSong != null
                        MainAppScaffold(
                            viewModel = playerViewModel,
                            searchFocusRequester = searchFocusRequester,
                            onSearchFocusChange = { inputFocusTracker.onFocusChanged(it) },
                            isQueueSidePanelOpen = isQueueSidePanelOpen,
                            onToggleQueueSidePanel = { isQueueSidePanelOpen = !isQueueSidePanelOpen },
                            onCloseQueueSidePanel = { isQueueSidePanelOpen = false },
                            navigator = navigator,
                            backDispatcher = backDispatcher,
                            isImmersiveStageOpen = isImmersiveStageVisible,
                            immersiveStageContent = {
                                ImmersivePlayerScreen(
                                    viewModel = playerViewModel,
                                    onExit = { playerViewModel.exitImmersivePlayer() },
                                    onOpenPlayerLayoutSettings = {
                                        playerViewModel.exitImmersivePlayer()
                                        navigator.navigate(
                                            DesktopNavTarget.Settings(
                                                section = SettingsSection.APPEARANCE,
                                                subDetail = LibrarySubDetail.PLAYER_STYLE
                                            )
                                        )
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
    }

    val miniWindowState = rememberWindowState(
        width = miniPlayerWidthDp.dp,
        height = miniPlayerHeightDp.dp
    )

    if (isMiniPlayerMode && !isExiting) {
        Window(
            visible = isWindowVisible,
            onCloseRequest = {
                playerViewModel.setMiniPlayerMode(false)
            },
            title = currentSong?.let { "${it.title} • ${it.artist}" } ?: "PixelPlayer Mini",
            icon = painterResource("icons/icon.png"),
            state = miniWindowState,
            alwaysOnTop = isMiniPlayerAlwaysOnTop,
            resizable = !isMac,
            // Same treatment as the main window: on Windows the caption is hidden while the
            // frame — and with it the native resize border and shadow — stays; elsewhere the
            // frame goes entirely and Compose keeps the edge resizers.
            decoration = if (usesNativeFrame || isMac) {
                WindowDecoration.SystemDefault
            } else {
                WindowDecoration.Undecorated(resizerThickness = 4.dp)
            },
            onPreviewKeyEvent = { keyEvent ->
                val isModifier = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when {
                        isModifier && keyEvent.isShiftPressed && keyEvent.key == Key.M -> {
                            playerViewModel.setMiniPlayerMode(false)
                            true
                        }
                        keyEvent.key == Key.Spacebar -> {
                            playerViewModel.togglePlayPause()
                            true
                        }
                        isModifier && keyEvent.key == Key.DirectionRight -> {
                            playerViewModel.playNext()
                            true
                        }
                        isModifier && keyEvent.key == Key.DirectionLeft -> {
                            playerViewModel.playPrevious()
                            true
                        }
                        !isModifier && !keyEvent.isAltPressed && keyEvent.key == Key.DirectionRight -> {
                            playerViewModel.seekForward(5000L)
                            true
                        }
                        !isModifier && !keyEvent.isAltPressed && keyEvent.key == Key.DirectionLeft -> {
                            playerViewModel.seekBackward(5000L)
                            true
                        }
                        isModifier && keyEvent.key == Key.DirectionUp -> {
                            val currentVol = playerViewModel.playerInfo.value.volume
                            playerViewModel.setVolume((currentVol + 0.05f).coerceIn(0f, 1f))
                            true
                        }
                        isModifier && keyEvent.key == Key.DirectionDown -> {
                            val currentVol = playerViewModel.playerInfo.value.volume
                            playerViewModel.setVolume((currentVol - 0.05f).coerceIn(0f, 1f))
                            true
                        }
                        keyEvent.key == Key.M && !isModifier -> {
                            playerViewModel.toggleMute()
                            true
                        }
                        keyEvent.key == Key.L -> {
                            playerViewModel.toggleFavoriteCurrentSong()
                            true
                        }
                        else -> false
                    }
                } else false
            }
        ) {
            // The window's own height says where the drawer is right now; the separate intent
            // flag remembers whether the user wants it open, so loading cannot close it.
            val miniDpiScale = remember(window) {
                if (isWindows) {
                    window.graphicsConfiguration?.defaultTransform?.scaleX ?: 1.0
                } else {
                    1.0
                }
            }
            val screenHeightDp = remember(window) {
                window.graphicsConfiguration
                    ?.bounds
                    ?.let { (it.height / miniDpiScale).toFloat() }
                    ?: MINI_PLAYER_PREFERRED_MAX_HEIGHT_DP.toFloat()
            }
            val miniHeightDp = miniWindowState.size.height.value
            val hasLyricsContent =
                !playerInfo.lyrics?.synced.isNullOrEmpty() ||
                    !playerInfo.lyrics?.plain.isNullOrEmpty()
            val isLoadingLyrics = playerInfo.isLoadingLyrics
            val isArtworkTier = miniWindowState.size.width.value < ARTWORK_TIER_MAX_WIDTH_DP
            val heightCapDp = miniPlayerHeightCap(
                screenHeightDp,
                isArtworkTier,
                lyricsCapEligible(hasLyricsContent, isLoadingLyrics)
            )
            val isLyricsOpen = miniHeightDp > MINI_PLAYER_CLOSED_HEIGHT_DP + 1

            val scope = rememberCoroutineScope()
            val limitHandle = remember(window) { mutableStateOf<Any?>(null) }

            // What the user last asked the drawer to do, as opposed to where it currently is.
            // Kept apart from the window height so loading and auto-close cannot overwrite it.
            var drawerIntent by remember { mutableStateOf(false) }

            // The window frame is taller than the bar it contains by the title bar / borders,
            // so the bar's own content height is measured off the insets.
            var decorationDp by remember(window) { mutableStateOf(0f) }
            val miniWindowMenuTitle = stringResource(Res.string.menu_window)
            LaunchedEffect(miniWindowMenuTitle) {
                if (isMac) {
                    delay(250L)
                    registerMacWindowsMenu(miniWindowMenuTitle)
                }
            }

            if (isMac || showMenuBar) {
        MenuBar {
                Menu(stringResource(Res.string.menu_view), mnemonic = 'V') {
                    Item(
                        stringResource(Res.string.menu_switch_to_full_player),
                        shortcut = KeyShortcut(Key.M, meta = isMac, ctrl = !isMac, shift = true),
                        onClick = { playerViewModel.setMiniPlayerMode(false) }
                    )
                }
                Menu(stringResource(Res.string.menu_controls), mnemonic = 'C') {
                    Item(
                        if (playerInfo.isPlaying) {
                            stringResource(Res.string.menu_pause)
                        } else {
                            stringResource(Res.string.menu_play)
                        },
                        shortcut = KeyShortcut(Key.Spacebar),
                        onClick = { playerViewModel.togglePlayPause() }
                    )
                    Item(
                        stringResource(Res.string.menu_next_track),
                        shortcut = KeyShortcut(Key.DirectionRight, meta = isMac, ctrl = !isMac),
                        onClick = { playerViewModel.playNext() }
                    )
                    Item(
                        stringResource(Res.string.menu_previous_track),
                        shortcut = KeyShortcut(Key.DirectionLeft, meta = isMac, ctrl = !isMac),
                        onClick = { playerViewModel.playPrevious() }
                    )
                }
                Menu(miniWindowMenuTitle, mnemonic = 'W') {
                    Item(
                        stringResource(Res.string.menu_minimize),
                        shortcut = KeyShortcut(Key.M, meta = isMac, ctrl = !isMac),
                        onClick = {
                            if (isMac) {
                                minimizeMacWindow(window)
                            } else if (!applyNativeWindowMinimize(window)) {
                                miniWindowState.isMinimized = true
                            }
                        }
                    )
                    Separator()
                    Item(
                        stringResource(Res.string.menu_show_main_window),
                        onClick = {
                            playerViewModel.setMiniPlayerMode(false)
                            isWindowVisible = true
                            windowState.isMinimized = false
                        }
                    )
                }
            }
            }

            LaunchedEffect(window, isMiniPlayerAlwaysOnTop) {
                if (isMac) {
                    delay(150L)
                    promoteMacMiniToPanel(window, isMiniPlayerAlwaysOnTop)
                }
            }

            DisposableEffect(window) {
                if (isMac) {
                    onDispose { restoreMacMiniFromPanel() }
                } else {
                    onDispose {}
                }
            }

            DisposableEffect(window) {
                fun updateDecoration() {
                    val insets = window.insets ?: Insets(0, 0, 0, 0)
                    decorationDp = (insets.top + insets.bottom).toFloat()
                }
                updateDecoration()
                // Insets can be zero before the window is displayable.
                SwingUtilities.invokeLater(::updateDecoration)
                val decorationListener = object : ComponentAdapter() {
                    override fun componentResized(e: ComponentEvent?) {
                        updateDecoration()
                    }
                }
                window.addComponentListener(decorationListener)
                onDispose {
                    window.removeComponentListener(decorationListener)
                }
            }
            val barHeightDp =
                miniPlayerBarContentHeightDp(MINI_PLAYER_CLOSED_HEIGHT_DP, decorationDp)

            // Only the closed height is persisted. An expanded window is meant to be
            // transient, and reopening at drawer height on a track with no lyrics would
            // leave a panel with nothing in it.
            LaunchedEffect(miniWindowState.size) {
                delay(400L)
                val width = miniWindowState.size.width.value.roundToInt()
                val height = miniWindowState.size.height.value.roundToInt()
                    .coerceAtMost(MINI_PLAYER_CLOSED_HEIGHT_DP)
                if (width != miniPlayerWidthDp || height != miniPlayerHeightDp) {
                    playerViewModel.setMiniPlayerSize(width, height)
                }
            }

            DisposableEffect(window, isDarkTheme) {
                applyNativeWindowAppearance(window, isDarkTheme)
                // minimumSize/maximumSize are physical pixels on Windows, so the dp limits
                // are multiplied by the monitor scale to keep their physical size constant
                // whatever the OS zoom (e.g. 100% vs 150%).
                window.minimumSize = Dimension(
                    (MINI_PLAYER_MIN_WIDTH_DP * miniDpiScale).roundToInt(),
                    (MINI_PLAYER_MIN_HEIGHT_DP * miniDpiScale).roundToInt()
                )

                // AWT ignores maximumSize, so the drag limit is enforced by the OS itself.
                // A resize listener cannot do this: it only reacts after the drag has
                // already passed the limit, which is the spring-back this replaces.
                limitHandle.value = limitNativeMaxTrackingSize(
                    window,
                    (MINI_PLAYER_MAX_WIDTH_DP * miniDpiScale).roundToInt(),
                    (heightCapDp * miniDpiScale).roundToInt(),
                    miniDpiScale,
                    // The same floor the app persists, so the drag limits and the stored size
                    // can never disagree about how small the window is allowed to be.
                    (MINI_PLAYER_MIN_WIDTH_DP * miniDpiScale).roundToInt(),
                    (MINI_PLAYER_MIN_HEIGHT_DP * miniDpiScale).roundToInt()
                )
                onDispose {
                    restoreNativeMaxTrackingSize(limitHandle.value)
                    limitHandle.value = null
                }
            }

            // The cap follows the track (lyrics or not) and the tier (artwork keeps the
            // taller cap). Moving a cap down does not shrink a window that is already past
            // it, so the second half of this does that. The cap no longer drops while lyrics
            // load, so a real decrease means the track or tier changed; the one case left out
            // is an open drawer with no lyrics, which the animated close handles instead of
            // snapping shut.
            LaunchedEffect(heightCapDp) {
                (limitHandle.value as? NativeTrackingLimit)?.updateMaxSize(
                    (MINI_PLAYER_MAX_WIDTH_DP * miniDpiScale).roundToInt(),
                    (heightCapDp * miniDpiScale).roundToInt()
                )
                val isAnimatedCloseCase =
                    !isArtworkTier && isLyricsOpen && !hasLyricsContent && !isLoadingLyrics
                if (!isAnimatedCloseCase && miniWindowState.size.height.value > heightCapDp) {
                    miniWindowState.size = DpSize(miniWindowState.size.width, heightCapDp.dp)
                }
            }

            // The drawer's frame and its content run on two clocks on purpose. Resizing the OS
            // window every frame is what the compositor punishes: it keeps presenting the
            // previous frame scaled into the new bounds until the next one lands, so anything
            // sitting under the moving edge smears. The frame therefore leads and the panel
            // follows inside it, which keeps the strip being uncovered pure window background
            // — a flat colour that stretches invisibly.
            val lyricsReveal = remember { Animatable(0f) }
            var isAnimatingLyrics by remember { mutableStateOf(false) }
            var drawerJob by remember { mutableStateOf<Job?>(null) }
            val panelFullDp =
                (heightCapDp - MINI_PLAYER_CLOSED_HEIGHT_DP).coerceAtLeast(0).toFloat()

            // Dragging the edge moves the drawer directly; only the button animates.
            LaunchedEffect(miniHeightDp) {
                if (!isAnimatingLyrics) {
                    lyricsReveal.snapTo(
                        if (panelFullDp <= 0f) {
                            0f
                        } else {
                            ((miniHeightDp - MINI_PLAYER_CLOSED_HEIGHT_DP) / panelFullDp)
                                .coerceIn(0f, 1f)
                        }
                    )
                    if (!isLoadingLyrics && !isArtworkTier) {
                        drawerIntent = isLyricsOpen
                    }
                }
            }

            /**
             * Walks the window height to [targetDp] one whole dp per frame. Whole dp keeps
             * the frame edge on device-pixel boundaries while it travels, so the border does
             * not shimmer on fractional scale factors.
             */
            suspend fun animateWindowHeightTo(targetDp: Float, durationMs: Int) {
                val width = miniWindowState.size.width
                Animatable(miniWindowState.size.height.value).animateTo(
                    targetValue = targetDp,
                    animationSpec = tween(durationMs, easing = FastOutSlowInEasing)
                ) {
                    val h = value.roundToInt()
                    miniWindowState.size = DpSize(width, h.dp)
                    if (isMac) {
                        setMacMiniPanelSize(width.value.toDouble(), h.toDouble())
                    }
                }
            }

            fun animateDrawer(open: Boolean) {
                drawerJob?.cancel()
                isAnimatingLyrics = true
                drawerJob = scope.launch {
                    val self = coroutineContext[Job]
                    try {
                        if (open) {
                            // The frame gets a head start and the reveal follows it up.
                            launch {
                                animateWindowHeightTo(
                                    drawerWindowHeightDp(1f, panelFullDp).toFloat(),
                                    DRAWER_GROW_MS
                                )
                            }
                            delay(DRAWER_REVEAL_LEAD_MS)
                            lyricsReveal.animateTo(1f, tween(DRAWER_REVEAL_MS))
                        } else {
                            // One clock for both: the window's bottom edge is the panel's
                            // bottom edge on every frame, so the drawer reads as sliding up
                            // into the bar instead of collapsing and then jumping. Shrinking
                            // exposes no new area, so there is no strip to cover here.
                            val width = miniWindowState.size.width
                            lyricsReveal.animateTo(0f, tween(DRAWER_CONCEAL_MS)) {
                                val h = drawerWindowHeightDp(value, panelFullDp)
                                miniWindowState.size = DpSize(width, h.dp)
                                if (isMac) {
                                    setMacMiniPanelSize(width.value.toDouble(), h.toDouble())
                                }
                            }
                        }
                    } finally {
                        if (drawerJob === self) {
                            isAnimatingLyrics = false
                        }
                    }
                }
            }

            fun toggleLyrics() {
                drawerIntent = !isLyricsOpen
                animateDrawer(!isLyricsOpen)
            }

            LaunchedEffect(
                hasLyricsContent,
                isLoadingLyrics,
                drawerIntent,
                isLyricsOpen,
                isArtworkTier
            ) {
                if (isArtworkTier || isAnimatingLyrics) return@LaunchedEffect
                when (
                    resolveDrawerAction(
                        drawerIntent,
                        isLyricsOpen,
                        hasLyricsContent,
                        isLoadingLyrics
                    )
                ) {
                    DrawerAction.OPEN -> animateDrawer(true)
                    DrawerAction.CLOSE -> animateDrawer(false)
                    DrawerAction.NONE -> Unit
                }
            }

            DisposableEffect(window) {
                if (icoIconImages.isNotEmpty()) {
                    window.iconImages = icoIconImages
                }
                onDispose {}
            }

            DisposableEffect(window, usesNativeFrame) {
                // The mini window's own controls stay client-drawn for now: it has no caption
                // buttons of its own to publish, and its drag strip is enough window furniture.
                val frameHandle = if (usesNativeFrame) installWindowsWindowFrame(window) else null
                onDispose { releaseWindowsWindowFrame(frameHandle) }
            }

            // The mini player gets the same frame as the main window: the app paints its own
            // chrome here too, so the OS caption is hidden and the controls live in the bar.
            val miniChrome = WindowChrome(
                isAvailable = true,
                onMinimize = {
                    if (!applyNativeWindowMinimize(window)) {
                        miniWindowState.isMinimized = true
                    }
                },
                onClose = { playerViewModel.setMiniPlayerMode(false) },
                drag = remember(window, usesNativeFrame) {
                    // No edge snapping: the mini player is a size the user chose, so dragging
                    // it to a screen edge must move it there, not throw it into half the screen.
                    AwtWindowDrag(
                        window = window,
                        snapping = false,
                        nativeMove = if (isMac) ({ performMacNativeWindowDrag(window) }) else null
                    )
                }
            )

            val isMiniWindowFocused = rememberWindowFocused(window)
            val isMiniWindowActive = isMiniWindowFocused &&
                !miniWindowState.isMinimized &&
                isWindowVisible

            PixelPlayerTheme(
                darkTheme = isDarkTheme,
                colorSchemeOverride = systemColorScheme
            ) {
                CompositionLocalProvider(
                    LocalWindowMinimized provides miniWindowState.isMinimized,
                    LocalWindowActive provides isMiniWindowActive,
                    LocalWindowChrome provides miniChrome
                ) {
                    MiniPlayerWindowFrame(
                        modifier = Modifier.fillMaxSize(),
                        barHeight = barHeightDp.dp,
                        barHasTrailingActions = !isArtworkTier
                    ) {
                        MiniPlayerWindowView(
                            viewModel = playerViewModel,
                            isAlwaysOnTop = isMiniPlayerAlwaysOnTop,
                            onToggleAlwaysOnTop = { playerViewModel.toggleMiniPlayerAlwaysOnTop() },
                            hasLyrics = (hasLyricsContent && !isLoadingLyrics) || isLyricsOpen,
                            isLyricsOpen = isLyricsOpen,
                            windowWidthDp = miniWindowState.size.width.value,
                            windowHeightDp = miniHeightDp,
                            barHeight = barHeightDp.dp,
                            lyricsPanelHeight = (heightCapDp - MINI_PLAYER_CLOSED_HEIGHT_DP)
                                .coerceAtLeast(0).dp,
                            revealFraction = { lyricsReveal.value },
                            onToggleLyrics = { toggleLyrics() },
                            onBackgroundColor = { applyWindowBackground(window, it.toArgb()) }
                        )
                    }
                }
            }
        }
    }
}
    AppShutdownCoordinator.performTeardown(timeoutMs = 1000L)
    exitProcess(0)
}

private fun showNativeCrashAlert(report: CrashReport) {
    val details = buildString {
        append("PixelPlayer closed unexpectedly during startup.\n\n")
        append("Time: ${Date(report.timestampMs)}\n")
        append("Version: ${report.appVersion}\n")
        append("OS: ${report.osName} ${report.osVersion}\n")
        append("Error: ${report.throwableClass}\n")
        report.message?.let { append("Message: $it\n") }
    }
    try {
        SwingUtilities.invokeLater {
            JOptionPane.showMessageDialog(
                null,
                details,
                "PixelPlayer Crashed",
                JOptionPane.ERROR_MESSAGE
            )
        }
    } catch (_: Exception) {
        // Native alert may be unavailable in headless environments.
    }
}
