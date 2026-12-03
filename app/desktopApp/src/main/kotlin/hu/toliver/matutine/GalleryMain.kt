package hu.toliver.matutine

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import hu.toliver.matutine.ui.components.gallery.ComponentGallery

/*
 * The developer entry for the component gallery (Story 1.14). Start it with
 * `.\gradlew.bat :app:desktopApp:runGallery`. The shipped Desktop app starts from `MainKt`
 * (`compose.desktop.application.mainClass`), which never refers to this file, so the gallery
 * cannot be reached from the app.
 */

/** Wide enough for the Expanded preview frame (1200dp) and its margins. */
private val GalleryWindowSize = DpSize(1320.dp, 1000.dp)

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Matutine component gallery",
        state = rememberWindowState(size = GalleryWindowSize),
    ) {
        ComponentGallery()
    }
}
