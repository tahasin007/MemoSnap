package com.android.memosnap.feature.note.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object NoteUtils {

    fun getCurrentFormattedDate(): String {
        val currentDate = Calendar.getInstance().time

        val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.ENGLISH)
        return dateFormat.format(currentDate)
    }

    /** Formats the day of a point in time in the user's language, such as "Dec 29". */
    fun formatDay(epochMillis: Long): String =
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMillis))

    fun getTotalCharacters(body: String): Int {
        return body.replace("\\s".toRegex(), "").length
    }
}
