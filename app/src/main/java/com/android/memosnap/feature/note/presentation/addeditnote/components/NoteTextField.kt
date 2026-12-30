package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/** A text field without a frame, in the content color of the note. */
@Composable
fun NoteTextField(
    text: String,
    hint: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    maxLines: Int = Int.MAX_VALUE
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(text)) }
    if (fieldValue.text != text) fieldValue = fieldValue.copy(text = text)

    // The field only scrolls to its cursor when it gets the focus, so without this new lines
    // would disappear behind the keyboard.
    val margin = with(LocalDensity.current) { 16.dp.toPx() }
    LaunchedEffect(fieldValue.selection, layout) {
        val currentLayout = layout ?: return@LaunchedEffect
        val cursor = fieldValue.selection.end
        if (isFocused && cursor <= currentLayout.layoutInput.text.length) {
            val rect = currentLayout.getCursorRect(cursor)
            bringIntoViewRequester.bringIntoView(rect.copy(bottom = rect.bottom + margin))
        }
    }

    BasicTextField(
        value = fieldValue,
        onValueChange = {
            fieldValue = it
            if (it.text != text) onValueChange(it.text)
        },
        onTextLayout = { layout = it },
        maxLines = maxLines,
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { isFocused = it.isFocused },
        textStyle = textStyle.copy(color = LocalContentColor.current),
        cursorBrush = SolidColor(LocalContentColor.current),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { textField ->
            Box {
                if (text.isEmpty()) {
                    // Italic instead of translucent, which would be hard to read on some notes.
                    Text(text = hint, style = textStyle.copy(fontStyle = FontStyle.Italic))
                }
                textField()
            }
        }
    )
}
