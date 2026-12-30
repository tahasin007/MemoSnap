package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.android.memosnap.R
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDatePicker(
    dueAt: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = dueAtToPickerDate(dueAt ?: System.currentTimeMillis())
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onDateSelected(pickerDateToDueAt(it)) }
                    onDismiss()
                },
                enabled = state.selectedDateMillis != null
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    ) {
        DatePicker(state = state)
    }
}

private val DueTime: LocalTime = LocalTime.of(9, 0)

// The picker describes a day by its start in UTC. Using that as a local time would select the
// day before in every time zone west of Greenwich.

internal fun pickerDateToDueAt(
    pickerDate: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long = Instant.ofEpochMilli(pickerDate).atZone(ZoneOffset.UTC).toLocalDate()
    .atTime(DueTime).atZone(zone).toInstant().toEpochMilli()

internal fun dueAtToPickerDate(
    dueAt: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate()
    .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
