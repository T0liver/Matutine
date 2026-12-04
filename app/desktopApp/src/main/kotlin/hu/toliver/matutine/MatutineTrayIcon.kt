package hu.toliver.matutine

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import hu.toliver.matutine.ui.icons.MatutineIcons

/**
 * The Matutine mark (D11) as a painter, for the tray and the window icon. `MatutineIcons.Mark`
 * carries its own Frost paper tile and fixed colours, so it needs no tint and reads on a light or
 * a dark tray. The AWT bitmap this file used to draw is gone.
 */
@Composable
fun rememberMatutineTrayIcon(): Painter = rememberVectorPainter(MatutineIcons.Mark)
