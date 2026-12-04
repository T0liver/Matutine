package hu.toliver.matutine.ui.components.shell

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system back here: Desktop and the web keep their own Back and Escape.
}
