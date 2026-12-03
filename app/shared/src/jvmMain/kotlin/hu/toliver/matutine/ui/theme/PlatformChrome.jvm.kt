package hu.toliver.matutine.ui.theme

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

/** Desktop: an 8dp scrollbar thumb, 4dp corners, `rule` at rest and `border` under the pointer. */
@Composable
actual fun ProvidePlatformChrome(content: @Composable () -> Unit) {
    val colors = LocalMatutineColors.current
    val scrollbar = remember(colors) {
        defaultScrollbarStyle().copy(
            thickness = Space.s2,
            shape = RoundedCornerShape(4.dp),
            hoverDurationMillis = MatutineMotion.fast.durationMillis,
            unhoverColor = colors.rule,
            hoverColor = colors.border,
        )
    }
    CompositionLocalProvider(LocalScrollbarStyle provides scrollbar, content = content)
}
