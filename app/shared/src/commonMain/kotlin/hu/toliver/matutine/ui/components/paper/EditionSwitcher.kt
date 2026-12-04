package hu.toliver.matutine.ui.components.paper

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.components.chipHeight
import hu.toliver.matutine.ui.components.toggleChipLook
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.focusRing
import hu.toliver.matutine.ui.theme.minTouchTarget
import hu.toliver.matutine.ui.theme.tween

/*
 * The edition switcher (spec section 3.7): one pill for today's morning edition and one for
 * each extra edition of the day. The open one is filled `ink`.
 */

/** One edition the reader can open. [id] is `null` for the morning edition. */
data class EditionChoice(val id: String?, val label: String)

/** Pills sit 8dp apart. */
internal val SwitcherGap: Dp = Space.s2

/** A pill's edge is 1dp, as on every control. */
private val SwitcherEdgeWidth: Dp = 1.dp

/** A pill is a radio button to assistive technology. */
internal val SwitcherPillRole: Role = Role.RadioButton

/** Whether the switcher is drawn: two editions or more to choose between. */
internal fun editionSwitcherVisible(choices: List<EditionChoice>): Boolean = choices.size >= 2

/** What choosing [choice] does while [currentId] is open. Choosing the open pill does nothing. */
internal fun editionSwitcherAction(choice: EditionChoice, currentId: String?): EditionSwitcherAction? = when {
    choice.id == currentId -> null
    choice.id == null -> EditionSwitcherAction.OpenMorning
    else -> EditionSwitcherAction.OpenExtra(choice.id)
}

internal sealed interface EditionSwitcherAction {
    data object OpenMorning : EditionSwitcherAction
    data class OpenExtra(val id: String) : EditionSwitcherAction
}

/**
 * A wrapping row of pills, [choices] in order, the one whose id is [currentId] selected.
 * [onOpenMorning] runs for the morning pill and [onOpenExtra] for the others; neither runs for
 * the pill that is already open. The pills are one radio group. With fewer than two choices
 * nothing is drawn.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditionSwitcher(
    choices: List<EditionChoice>,
    currentId: String?,
    onOpenMorning: () -> Unit,
    onOpenExtra: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!editionSwitcherVisible(choices)) return
    FlowRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SwitcherGap),
        verticalArrangement = Arrangement.spacedBy(SwitcherGap),
    ) {
        choices.forEach { choice ->
            SwitcherPill(
                label = choice.label,
                selected = choice.id == currentId,
                onClick = {
                    when (val action = editionSwitcherAction(choice, currentId)) {
                        EditionSwitcherAction.OpenMorning -> onOpenMorning()
                        is EditionSwitcherAction.OpenExtra -> onOpenExtra(action.id)
                        null -> Unit
                    }
                },
            )
        }
    }
}

/** The toggle chip's look without its icon. */
@Composable
private fun SwitcherPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MatutineTheme.colors
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.full
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val look = toggleChipLook(colors, selected, hovered, pressed, inputKind)
    val fill = animateColorAsState(look.fill, animationSpec = tween(MatutineMotion.fast), label = "switcherFill")
    val edge = animateColorAsState(look.edge, animationSpec = tween(MatutineMotion.fast), label = "switcherEdge")
    Row(
        modifier = Modifier
            .heightIn(min = chipHeight(inputKind))
            .focusRing(shape)
            .clip(shape)
            .drawBehind { drawRect(fill.value) }
            .border(SwitcherEdgeWidth, edge.value, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = if (inputKind == InputKind.Touch) LocalIndication.current else null,
                role = SwitcherPillRole,
                onClick = onClick,
            )
            .minTouchTarget()
            .padding(horizontal = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MatutineTheme.type.control,
            color = look.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
