package hu.toliver.matutine.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.toliver.matutine.ui.icons.MatutineIcons
import hu.toliver.matutine.ui.theme.LocalInputKind
import hu.toliver.matutine.ui.theme.MatutineShapes
import hu.toliver.matutine.ui.theme.MatutineTheme
import hu.toliver.matutine.ui.theme.Space

/*
 * The add field (spec section 3.4): a text field and a round `+` button, for "Add a task",
 * "Add a feed", "Add a calendar link" and "Add your own topic".
 */

/** The `+` button's control edge is 1dp. */
private val AddButtonEdgeWidth: Dp = 1.dp

/**
 * What an add field hands to `onAdd`: the text with its edges trimmed, or null when nothing is
 * left, in which case pressing add does nothing.
 */
internal fun addFieldSubmission(text: String): String? = text.trim().takeIf { it.isNotEmpty() }

/**
 * The text in the field after an add: cleared when `onAdd` accepted the entry, kept when it
 * refused, so the reader can correct it.
 */
internal fun addFieldTextAfter(current: String, accepted: Boolean): String = if (accepted) "" else current

/**
 * A field with a `+` button 8dp after it. Enter or the button calls [onAdd] with the trimmed
 * text. The field clears only when [onAdd] returns true; when it returns false the text stays.
 * Blank text does nothing. While [busy] the button shows a spinner and ignores presses, and
 * Enter does too. [error] shows under the field like any text field error.
 */
@Composable
fun AddField(
    label: String,
    addContentDescription: String,
    onAdd: (String) -> Boolean,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    busy: Boolean = false,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val submit = {
        if (!busy) {
            val entry = addFieldSubmission(text)
            if (entry != null) text = addFieldTextAfter(text, accepted = onAdd(entry))
        }
    }
    AppTextFieldLayout(
        value = text,
        onValueChange = { text = it },
        label = label,
        modifier = modifier,
        error = error,
        help = null,
        placeholder = placeholder,
        password = false,
        keyboardType = keyboardType,
        imeAction = ImeAction.Done,
        onDone = submit,
        enabled = true,
        readOnly = false,
        showLabel = true,
        trailing = null,
        beside = {
            if (busy) {
                BusyAddButton(addContentDescription)
            } else {
                AppIconButton(
                    icon = MatutineIcons.Plus,
                    contentDescription = addContentDescription,
                    onClick = submit,
                    outlined = true,
                )
            }
        },
    )
}

/**
 * The `+` button while busy: the same round, outlined shape with the spinner in place of the
 * icon, so the row does not move. It stays in the accessibility tree, disabled.
 */
@Composable
private fun BusyAddButton(contentDescription: String) {
    val colors = MatutineTheme.colors
    val description = requireContentDescription(contentDescription)
    Box(
        modifier = Modifier
            .size(iconButtonSize(LocalInputKind.current))
            .border(AddButtonEdgeWidth, colors.rule, MatutineShapes.full)
            .semantics {
                this.contentDescription = description
                role = Role.Button
                disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.ink2) {
            BusySpinner(Space.s4)
        }
    }
}
