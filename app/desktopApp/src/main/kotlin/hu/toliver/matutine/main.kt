package hu.toliver.matutine

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberWindowState
import hu.toliver.matutine.store.desktopDataRoot
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.ComponentListener

/** The window opens at a reading size, centered (RD10). */
private val OpeningWindowSize = DpSize(1280.dp, 860.dp)

/** The smallest the user can drag the window to (RD10). */
private val MinWindowSize = DpSize(720.dp, 560.dp)

/** Breathing room kept around the opening window on a screen that is too small for it. */
private val ScreenMargin = 24.dp

/** The opening size, shrunk to fit the usable area of the primary screen (taskbar excluded). */
private fun openingWindowSizeForScreen(): DpSize = try {
    val config = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration
    val insets = Toolkit.getDefaultToolkit().getScreenInsets(config)
    val bounds = config.bounds
    val usableWidth = (bounds.width - insets.left - insets.right).dp - ScreenMargin * 2
    val usableHeight = (bounds.height - insets.top - insets.bottom).dp - ScreenMargin * 2
    DpSize(
        width = minOf(OpeningWindowSize.width, usableWidth).coerceAtLeast(MinWindowSize.width),
        height = minOf(OpeningWindowSize.height, usableHeight).coerceAtLeast(MinWindowSize.height),
    )
} catch (_: Exception) {
    OpeningWindowSize
}

/**
 * Holds the window at [MinWindowSize]. AWT's own minimum size is applied by the Windows
 * window in physical pixels, so on a display scaled above 100% it lets the window shrink
 * below the minimum in dp. Snapping the size back on every resize holds the dp value on
 * every platform. [java.awt.Window.setMinimumSize] stays set so the OS still stops a drag early.
 */
private fun holdMinimumSize(window: java.awt.Window): ComponentListener {
    val minWidth = MinWindowSize.width.value.toInt()
    val minHeight = MinWindowSize.height.value.toInt()
    window.minimumSize = Dimension(minWidth, minHeight)
    val listener = object : ComponentAdapter() {
        override fun componentResized(event: ComponentEvent) {
            val width = maxOf(window.width, minWidth)
            val height = maxOf(window.height, minHeight)
            if (width != window.width || height != window.height) window.setSize(width, height)
        }
    }
    window.addComponentListener(listener)
    return listener
}

fun main() = application {
    var windowVisible by remember { mutableStateOf(true) }
    var trayOpenRequest by remember { mutableIntStateOf(0) }
    var trayGenerateRequest by remember { mutableIntStateOf(0) }
    val trayIcon = rememberMatutineTrayIcon()
    val windowState = rememberWindowState(
        position = WindowPosition.Aligned(Alignment.Center),
        size = remember { openingWindowSizeForScreen() },
    )
    val windowFlush = remember { WindowFlush() }

    if (isTraySupported) {
        Tray(
            icon = trayIcon,
            tooltip = "Matutine",
            menu = {
                Item(
                    text = "Open",
                    onClick = {
                        trayOpenRequest++
                        windowVisible = true
                    },
                )
                Item(
                    text = "Generate today's edition",
                    onClick = {
                        trayGenerateRequest++
                        windowVisible = true
                    },
                )
                Item(
                    text = "Quit",
                    onClick = ::exitApplication,
                )
            },
        )
    }

    Window(
        onCloseRequest = {
            val hideOrLeave = {
                if (isTraySupported) {
                    windowVisible = false
                } else {
                    exitApplication()
                }
            }
            val save = windowFlush.saveOpenTypewriter
            if (save == null) hideOrLeave() else save(hideOrLeave)
        },
        visible = windowVisible,
        title = "Matutine",
        icon = trayIcon,
        state = windowState,
    ) {
        DisposableEffect(window) {
            val listener = holdMinimumSize(window)
            onDispose { window.removeComponentListener(listener) }
        }
        MatutineApp(
            dataRoot = desktopDataRoot(),
            trayOpenRequest = trayOpenRequest,
            trayGenerateRequest = trayGenerateRequest,
            windowFlush = windowFlush,
        ) { pane ->
            TypewriterScreen(pane)
        }
    }
}
