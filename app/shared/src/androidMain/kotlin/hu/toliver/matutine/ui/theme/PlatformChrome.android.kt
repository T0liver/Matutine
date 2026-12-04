package hu.toliver.matutine.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** The pressed ripple is `ink` at 10%. */
internal const val PressedRippleAlpha: Float = 0.10f

/** Paper lighter than this takes dark system-bar icons; darker paper takes light icons. */
private const val LightPaperLuminance: Float = 0.5f

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Android: an `ink` ripple at 10% for pressed and dragged states, and none for hover or focus.
 * It also sets the status-bar and navigation-bar icons from the paper the theme resolved, so the
 * icons stay readable when the theme setting and the system dark setting differ.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun ProvidePlatformChrome(content: @Composable () -> Unit) {
    val colors = LocalMatutineColors.current
    val ink = colors.ink
    val view = LocalView.current
    val lightPaper = colors.bg.luminance() > LightPaperLuminance
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = lightPaper
            controller.isAppearanceLightNavigationBars = lightPaper
        }
    }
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
