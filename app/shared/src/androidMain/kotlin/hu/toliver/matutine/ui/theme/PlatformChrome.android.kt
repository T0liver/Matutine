package hu.toliver.matutine.ui.theme

import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

/** The pressed ripple is `ink` at 10%. */
internal const val PressedRippleAlpha: Float = 0.10f

/** Android: an `ink` ripple at 10% for pressed and dragged states, and none for hover or focus. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun ProvidePlatformChrome(content: @Composable () -> Unit) {
    val ink = LocalMatutineColors.current.ink
    val ripple = remember(ink) {
        RippleConfiguration(
            color = ink,
            rippleAlpha = RippleAlpha(
                draggedAlpha = PressedRippleAlpha,
                focusedAlpha = 0f,
                hoveredAlpha = 0f,
                pressedAlpha = PressedRippleAlpha,
            ),
        )
    }
    CompositionLocalProvider(LocalRippleConfiguration provides ripple, content = content)
}
