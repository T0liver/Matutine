package hu.toliver.matutine.ui.theme

import android.provider.Settings
import hu.toliver.matutine.MatutineActivityHolder

/** Android: "Remove animations" in Developer options or Accessibility sets the animator scale to 0. */
actual fun prefersReducedMotion(): Boolean {
    val context = MatutineActivityHolder.context ?: return false
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    return scale == 0f
}
