package hu.toliver.matutine.ui.theme

/** Web: a phone browser is a touch device and a desktop browser is not, so the input kind follows the window width. */
actual fun platformInput(): PlatformInput = PlatformInput.FollowsWidth
