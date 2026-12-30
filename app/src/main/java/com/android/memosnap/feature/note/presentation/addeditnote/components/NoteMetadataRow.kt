package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.android.memosnap.R

@Composable
fun NoteMetadataRow(
    dateCreated: String,
    contentLength: Int,
    modifier: Modifier = Modifier
) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = dateCreated, style = MaterialTheme.typography.bodySmall)
        Text(
            text = pluralStringResource(R.plurals.characters, contentLength, contentLength),
            style = MaterialTheme.typography.bodySmall
        )
    }
}
