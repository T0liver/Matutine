package hu.toliver.matutine.ui.components

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.theme.MatutineTheme

/*
 * The hairline of the First Light design (spec section 3.5): 1dp in `rule`. It divides stories,
 * events, settings groups and source rows, and it is the docked bar's bottom edge. It is
 * decorative, so it is never text and never a control edge. There is no vertical hairline: the
 * rail is set apart by space.
 */

/** A hairline is 1dp thick. */
internal val HairlineThickness: Dp = 1.dp

/** A horizontal hairline in `rule` across the width it is given. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = HairlineThickness,
        color = MatutineTheme.colors.rule,
    )
}
