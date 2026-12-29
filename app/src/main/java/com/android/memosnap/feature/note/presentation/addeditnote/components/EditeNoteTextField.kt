package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EditeNoteTextField(
    text: String,
    hint: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    textSize: TextUnit = 16.sp,
    singleLine: Boolean = false,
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

    Box(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 5.dp)
    ) {
        BasicTextField(
            value = fieldValue,
            onValueChange = {
                fieldValue = it
                if (it.text != text) onValueChange(it.text)
            },
            onTextLayout = { layout = it },
            singleLine = singleLine,
            maxLines = maxLines,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { isFocused = it.isFocused },
            textStyle = TextStyle.Default.copy(
                fontSize = textSize,
                color = MaterialTheme.colorScheme.surface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.surface)
        )
        if (text.isEmpty()) {
            Text(
                text = hint,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                fontSize = textSize
            )
        }
    }
}