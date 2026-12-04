package hu.toliver.matutine.ui.components.paper

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.tween
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * The cursor wash of the First Light design (DESIGN.md, Front-page signatures; spec section 3.7):
 * a `glide` shape with 16dp corners behind the story the cursor is on. It is the one authored
 * motion of the paper: it glides from story to story over 340ms (`motion.glide`). With reduced
 * motion it jumps. With no target it fades out over `motion.fast`.
 */

/** The wash bleeds 20dp past the target on each side, as far as a story's own top padding. */
internal val GlideBleed: Dp = Space.s5

/**
 * The wash behind [target], a rectangle in the coordinates of the box this is drawn in. It
 * draws [bleed] past the target on every side. Moves between targets on `motion.glide`, position
 * and size together; `null` fades it out where it was. A wash that was hidden appears where the
 * target is, instead of gliding in from wherever it last was.
 *
 * Place it first in a `Box` and give it `Modifier.matchParentSize()`, so it sits under the
 * content, in the same scroll container: it is decoration, not content, and takes no focus.
 */
@Composable
fun GlideHighlight(
    target: Rect?,
    modifier: Modifier = Modifier,
    bleed: Dp = GlideBleed,
) {
    val glide = MatutineTheme.colors.glide
    val rect = remember { Animatable(Rect.Zero, Rect.VectorConverter) }
    val alpha = remember { Animatable(0f) }
    // Under reduced motion both specs are snaps, so the wash jumps and appears at once.
    val glideSpec = tween<Rect>(MatutineMotion.glide)
    val fadeSpec = tween<Float>(MatutineMotion.fast)

    LaunchedEffect(target) {
        if (target == null) {
            alpha.animateTo(0f, fadeSpec)
        } else {
            launch { alpha.animateTo(1f, fadeSpec) }
            if (alpha.value == 0f) rect.snapTo(target) else rect.animateTo(target, glideSpec)
        }
    }

    Spacer(
        modifier = modifier.drawBehind {
            val shown = alpha.value
            if (shown <= 0f) return@drawBehind
            val place = rect.value
            val grow = bleed.toPx()
            val size = Size(place.width + grow * 2, place.height + grow * 2)
            val outline = MatutineShapes.md.createOutline(size, layoutDirection, this)
            translate(left = place.left - grow, top = place.top - grow) {
                drawOutline(outline = outline, color = glide, alpha = shown)
            }
        },
    )
}

/**
 * Where to scroll so that a block between [top] and [bottom] (in scroll content pixels) is in
 * view with [margin] to spare. [scroll] is where the content is scrolled to and [viewport] is the
 * height of the visible area. Already in view: [scroll] itself, so nothing moves. Too tall to
 * fit: its top. The result is never negative; the scroll state clamps it at the far end.
 */
internal fun scrollToReveal(scroll: Int, viewport: Int, top: Float, bottom: Float, margin: Float): Int {
    val from = top - margin
    val to = bottom + margin
    val target = when {
        to - from >= viewport -> from
        from < scroll -> from
        to > scroll + viewport -> to - viewport
        else -> return scroll
    }
    return target.roundToInt().coerceAtLeast(0)
}
