package hu.toliver.matutine.ui.components.shell

import androidx.compose.runtime.Composable

/**
 * The system back gesture or button, while [enabled]. Android calls [onBack] instead of closing
 * the app. Desktop and the web have no system back, so there it does nothing: the screens keep
 * their own Back and Escape.
 *
 * Call it from the screen that owns the navigation state; while [enabled] is false the system
 * handles back as before (on the front page, closing the app).
 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
