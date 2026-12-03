package hu.toliver.matutine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.InputKind
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineColors
import hu.toliver.matutine.ui.theme.MatutineMotion
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space
import hu.toliver.matutine.ui.theme.fieldHeight
import hu.toliver.matutine.ui.theme.readingMeasure
import hu.toliver.matutine.ui.theme.tween

/*
 * The text field of the First Light design (DESIGN.md, Text fields; spec section 3.4): a label
 * above, a `field` box with a 1dp `border` edge and 12dp corners, `input` text, a `sig` caret,
 * and help or an error below.
 *
 * It is a top-level composable on purpose. An inline `OutlinedTextField` at a call site in
 * Settings once crashed Android text layout (a null string reached the paragraph measure; see
 * `SettingsScreen.kt`, the feed field). Call this function; never rebuild the field inline in
 * a screen. Every string it passes to a `Text` is a non-null `String`.
 */

/** The 1dp control edge. */
private val FieldEdgeWidth: Dp = 1.dp

/** A focused field has a 1dp `ink` edge and a 1dp `ink` inner ring: 2dp in all. */
private val FieldFocusedEdgeWidth: Dp = 2.dp

/** The text starts 14dp inside the edge. */
private val FieldSidePadding: Dp = 14.dp

/** The alert icon in an error is 16dp. */
private val FieldErrorIconSize: Dp = 16.dp

/** How a field is painted in one state. Alpha 0 in [fill] means no fill. */
internal data class FieldLook(
    val fill: Color,
    val edge: Color,
    val edgeWidth: Dp,
    val text: Color,
    /** A read-only value has no box, so it sits flush with its label. */
    val boxed: Boolean,
)

/**
 * The look of a field (spec section 3.4, States). Read-only first: no edge and no fill, an
 * `ink` value. Disabled: a `rule` edge and `ink2` text. Then focus (an `ink` edge, 2dp), hover
 * (an `ink2` edge) and rest (a `border` edge). An error never changes the edge: the sentence
 * and the alert icon say it, and the caret stays the signal.
 */
internal fun fieldLook(
    colors: MatutineColors,
    enabled: Boolean,
    readOnly: Boolean,
    focused: Boolean,
    hovered: Boolean,
): FieldLook {
    val none = colors.field.copy(alpha = 0f)
    return when {
        readOnly -> FieldLook(none, none, FieldEdgeWidth, colors.ink, boxed = false)
        !enabled -> FieldLook(colors.field, colors.rule, FieldEdgeWidth, colors.ink2, boxed = true)
        focused -> FieldLook(colors.field, colors.ink, FieldFocusedEdgeWidth, colors.ink, boxed = true)
        hovered -> FieldLook(colors.field, colors.ink2, FieldEdgeWidth, colors.ink, boxed = true)
        else -> FieldLook(colors.field, colors.border, FieldEdgeWidth, colors.ink, boxed = true)
    }
}

/** A password field always asks the keyboard for a password, whatever type the caller named. */
internal fun fieldKeyboardType(password: Boolean, keyboardType: KeyboardType): KeyboardType =
    if (password) KeyboardType.Password else keyboardType

/** What the reader sees of the text: dots for a password, the text as it is otherwise. */
internal fun fieldVisualTransformation(password: Boolean): VisualTransformation =
    if (password) PasswordVisualTransformation() else VisualTransformation.None

/** A field is 48dp high on touch and 42dp with a pointer. */
internal fun textFieldMinHeight(inputKind: InputKind): Dp = fieldHeight(inputKind)

/**
 * The message under a field: the error when there is one (it replaces the help), otherwise
 * the help, otherwise nothing. Blank strings count as nothing, so no empty row is drawn.
 */
internal fun fieldMessage(error: String?, help: String?): FieldMessage? = when {
    !error.isNullOrBlank() -> FieldMessage.Error(error)
    !help.isNullOrBlank() -> FieldMessage.Help(help)
    else -> null
}

internal sealed interface FieldMessage {
    val text: String

    data class Error(override val text: String) : FieldMessage

    data class Help(override val text: String) : FieldMessage
}

/**
 * A labelled single-line text field.
 *
 * [label] sits 8dp above the box in `meta`; with [showLabel] false it stays as the semantic
 * label only (the day lines). [error] shows the alert icon and the sentence under the field
 * and is announced as the field's error; it replaces [help] while shown. [password] masks the
 * text with no reveal control. A [readOnly] field has no edge and no fill. [trailing] sits at
 * the end inside the box.
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    help: String? = null,
    placeholder: String? = null,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onDone: (() -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    showLabel: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) = AppTextFieldLayout(
    value = value,
    onValueChange = onValueChange,
    label = label,
    modifier = modifier,
    error = error,
    help = help,
    placeholder = placeholder,
    password = password,
    keyboardType = keyboardType,
    imeAction = imeAction,
    onDone = onDone,
    enabled = enabled,
    readOnly = readOnly,
    showLabel = showLabel,
    trailing = trailing,
    beside = null,
)

/**
 * The field with its label and message. [beside] is a control placed 8dp after the box and
 * centred on it, not on the label or the message (the add field's `+` button).
 */
@Composable
internal fun AppTextFieldLayout(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    error: String?,
    help: String?,
    placeholder: String?,
    password: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onDone: (() -> Unit)?,
    enabled: Boolean,
    readOnly: Boolean,
    showLabel: Boolean,
    trailing: (@Composable () -> Unit)?,
    beside: (@Composable () -> Unit)?,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val message = fieldMessage(error, help)
    Column(modifier = modifier.fillMaxWidth()) {
        if (showLabel) {
            // The field carries the label for assistive tech, so the visible copy is hidden from it.
            Text(
                text = label,
                style = type.meta,
                color = colors.ink,
                modifier = Modifier.padding(bottom = Space.s2).clearAndSetSemantics {},
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FieldBox(
                value = value,
                onValueChange = onValueChange,
                label = label,
                errorSentence = (message as? FieldMessage.Error)?.text,
                placeholder = placeholder,
                password = password,
                keyboardType = keyboardType,
                imeAction = imeAction,
                onDone = onDone,
                enabled = enabled,
                readOnly = readOnly,
                trailing = trailing,
                modifier = Modifier.weight(1f),
            )
            if (beside != null) {
                Box(Modifier.padding(start = Space.s2)) { beside() }
            }
        }
        when (message) {
            is FieldMessage.Error -> Row(
                modifier = Modifier.padding(top = Space.s2),
                horizontalArrangement = Arrangement.spacedBy(Space.s2),
            ) {
                Icon(
                    imageVector = MatutineIcons.Alert,
                    contentDescription = null,
                    tint = colors.sig,
                    // The 16dp icon centres on the first 20dp line of the sentence.
                    modifier = Modifier.padding(top = Space.s1 / 2).size(FieldErrorIconSize),
                )
                Text(text = message.text, style = type.meta, color = colors.sig)
            }
            is FieldMessage.Help -> Text(
                text = message.text,
                style = type.ui,
                color = colors.ink2,
                modifier = Modifier.padding(top = Space.s2).readingMeasure(type.ui),
            )
            null -> Unit
        }
    }
}

@Composable
private fun FieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorSentence: String?,
    placeholder: String?,
    password: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onDone: (() -> Unit)?,
    enabled: Boolean,
    readOnly: Boolean,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier,
) {
    val colors = MatutineTheme.colors
    val type = MatutineTheme.type
    val inputKind = LocalInputKind.current
    val shape = MatutineShapes.sm
    // Focus and hover read from two sources: the text field owns the first, and the box,
    // which also covers the padding around the text, owns the second.
    val focusSource = remember { MutableInteractionSource() }
    val hoverSource = remember { MutableInteractionSource() }
    val focused by focusSource.collectIsFocusedAsState()
    val hovered by hoverSource.collectIsHoveredAsState()
    val look = fieldLook(colors, enabled, readOnly, focused, hovered)
    val edge = animateColorAsState(look.edge, animationSpec = tween(MatutineMotion.fast), label = "fieldEdge")
    val textStyle = type.input.copy(color = look.text)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                if (errorSentence != null) error(errorSentence)
            },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(
            keyboardType = fieldKeyboardType(password, keyboardType),
            imeAction = imeAction,
        ),
        keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
        singleLine = true,
        visualTransformation = fieldVisualTransformation(password),
        interactionSource = focusSource,
        cursorBrush = SolidColor(colors.sig),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = textFieldMinHeight(inputKind))
                    .hoverable(hoverSource, enabled = enabled)
                    .then(
                        if (look.boxed) {
                            Modifier
                                .background(look.fill, shape)
                                .border(look.edgeWidth, edge.value, shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = if (look.boxed) FieldSidePadding else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && !placeholder.isNullOrEmpty()) {
                        Text(
                            text = placeholder,
                            style = type.input,
                            color = colors.ink2,
                            maxLines = 1,
                        )
                    }
                    inner()
                }
                if (trailing != null) trailing()
            }
        },
    )
}
