package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.android.memosnap.R
import com.android.memosnap.feature.note.presentation.addeditnote.has
import com.android.memosnap.feature.note.presentation.addeditnote.toggle
import com.android.memosnap.feature.note.util.Markdown.LineStyle
import com.android.memosnap.feature.note.util.Markdown.TextStyle

/** Formats the selected text or line. A button is highlighted while its formatting is in use. */
@Composable
fun FormattingBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
    ) {
        TextStyle.entries.forEach { style ->
            FormattingButton(value.has(style), style.icon, style.label) {
                onValueChange(value.toggle(style))
            }
        }
        LineStyle.entries.forEach { style ->
            FormattingButton(value.has(style), style.icon, style.label) {
                onValueChange(value.toggle(style))
            }
        }
    }
}

@Composable
private fun FormattingButton(
    isActive: Boolean,
    icon: ImageVector,
    @StringRes name: Int,
    onClick: () -> Unit
) {
    val contentColor = MaterialTheme.colorScheme.onSurface
    IconToggleButton(
        checked = isActive,
        onCheckedChange = { onClick() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = contentColor,
            checkedContainerColor = contentColor.copy(alpha = 0.16f),
            checkedContentColor = contentColor
        )
    ) {
        Icon(icon, stringResource(name))
    }
}

private val TextStyle.icon: ImageVector
    get() = when (this) {
        TextStyle.BOLD -> Icons.Filled.FormatBold
        TextStyle.ITALIC -> Icons.Filled.FormatItalic
        TextStyle.STRIKETHROUGH -> Icons.Filled.FormatStrikethrough
    }

@get:StringRes
private val TextStyle.label: Int
    get() = when (this) {
        TextStyle.BOLD -> R.string.format_bold
        TextStyle.ITALIC -> R.string.format_italic
        TextStyle.STRIKETHROUGH -> R.string.format_strikethrough
    }

private val LineStyle.icon: ImageVector
    get() = when (this) {
        LineStyle.HEADING -> Icons.Filled.Title
        LineStyle.BULLETS -> Icons.AutoMirrored.Filled.FormatListBulleted
        LineStyle.NUMBERS -> Icons.Filled.FormatListNumbered
    }

@get:StringRes
private val LineStyle.label: Int
    get() = when (this) {
        LineStyle.HEADING -> R.string.format_heading
        LineStyle.BULLETS -> R.string.format_bullets
        LineStyle.NUMBERS -> R.string.format_numbers
    }
