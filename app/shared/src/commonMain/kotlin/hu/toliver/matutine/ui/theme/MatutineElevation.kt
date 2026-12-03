package hu.toliver.matutine.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The two shadows of the First Light design (DESIGN.md, Elevation & Depth). Matutine is flat:
 * a shadow means "this is above the page" (pop) or "this one is chosen" (lift). Both are
 * drawn in the `shade` token, and a surface with a shadow has no border.
 *
 * This file is the only caller of `Modifier.shadow` in the app. Components use [lift] and [pop].
 */

/** How high a shadow floats and the colour it is drawn in, for both ambient and spot light. */
internal data class ShadowSpec(val elevation: Dp, val ambient: Color, val spot: Color)

/** `elevation.lift`: 2dp. */
internal val LiftElevation: Dp = 2.dp

/** `elevation.pop`: 16dp. */
internal val PopElevation: Dp = 16.dp

internal fun liftShadow(shade: Color) = ShadowSpec(LiftElevation, ambient = shade, spot = shade)

internal fun popShadow(shade: Color) = ShadowSpec(PopElevation, ambient = shade, spot = shade)

private fun Modifier.shadowOf(spec: ShadowSpec, shape: Shape): Modifier = shadow(
    elevation = spec.elevation,
    shape = shape,
    ambientColor = spec.ambient,
    spotColor = spec.spot,
)

/**
 * `elevation.lift`: a small lift for the selected segment and the selected radio pill only.
 * Pass `MatutineTheme.colors.shade` as [shade].
 */
fun Modifier.lift(shape: Shape, shade: Color): Modifier = shadowOf(liftShadow(shade), shape)

/**
 * `elevation.pop`: the shadow of things that float above the page: the command list, menus
 * and the bottom sheet. Pass `MatutineTheme.colors.shade` as [shade].
 */
fun Modifier.pop(shape: Shape, shade: Color): Modifier = shadowOf(popShadow(shade), shape)
