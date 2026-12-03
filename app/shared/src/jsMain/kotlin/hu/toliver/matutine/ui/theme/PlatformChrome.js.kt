package hu.toliver.matutine.ui.theme

import androidx.compose.runtime.Composable

/** Web: the browser draws its own scrollbar and has no ripple, so there is nothing to add. */
@Composable
actual fun ProvidePlatformChrome(content: @Composable () -> Unit) {
    content()
}
