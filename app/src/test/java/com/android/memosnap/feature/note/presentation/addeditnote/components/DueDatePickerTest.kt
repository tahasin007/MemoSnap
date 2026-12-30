package com.android.memosnap.feature.note.presentation.addeditnote.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class DueDatePickerTest {

    @Test
    fun `the picked day is kept in every time zone`() {
        val day = LocalDate.of(2027, 1, 1)
        val pickerDate = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        listOf("Pacific/Honolulu", "UTC", "Asia/Dhaka", "Pacific/Kiritimati").forEach { id ->
            val zone = ZoneId.of(id)
            val dueAt = pickerDateToDueAt(pickerDate, zone)

            assertEquals(
                id,
                day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
                dueAt
            )
            assertEquals(id, pickerDate, dueAtToPickerDate(dueAt, zone))
        }
    }
}
