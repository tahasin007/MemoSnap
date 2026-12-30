package com.android.memosnap.feature.note.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.android.memosnap.R
import com.android.memosnap.core.theme.isLight
import com.android.memosnap.core.theme.labelBackground
import com.android.memosnap.feature.note.domain.model.NotePriority

@get:StringRes
val NotePriority.label: Int
    get() = when (this) {
        NotePriority.NONE -> R.string.priority_none
        NotePriority.LOW -> R.string.priority_low
        NotePriority.MEDIUM -> R.string.priority_medium
        NotePriority.HIGH -> R.string.priority_high
    }

/** A color for the flag of this priority, to be shown on a note or on a surface of the theme. */
@Composable
fun NotePriority.flagColor(): Color {
    val isLightTheme = MaterialTheme.colorScheme.isLight
    return when (this) {
        NotePriority.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
        NotePriority.LOW -> if (isLightTheme) Color(0xFF006E1C) else Color(0xFF78DC77)
        NotePriority.MEDIUM -> if (isLightTheme) Color(0xFF8B5000) else Color(0xFFFFB870)
        NotePriority.HIGH -> MaterialTheme.colorScheme.error
    }
}

/** Shows the priority as text too, since not everyone can tell the flag colors apart. */
@Composable
fun PriorityBadge(priority: NotePriority, modifier: Modifier = Modifier) {
    val label = stringResource(priority.label)
    val description = stringResource(R.string.priority_value, label)

    Surface(
        shape = CircleShape,
        color = labelBackground,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.clearAndSetSemantics { contentDescription = description }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Flag,
                contentDescription = null,
                tint = priority.flagColor(),
                modifier = Modifier.size(14.dp)
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
