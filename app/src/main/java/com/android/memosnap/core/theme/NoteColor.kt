package com.android.memosnap.core.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.android.memosnap.R

/**
 * The colors that a note can have, in the order of the color picker.
 *
 * Notes store the [id], which never changes. What is shown depends on the theme: a soft tint in the
 * light one and a deep, muted tone in the dark one. The theme's onSurface is readable on all of them.
 */
enum class NoteColor(
    val id: Int,
    val light: Color,
    val dark: Color,
    @get:StringRes val label: Int
) {
    PINK(0xFFF48FB1.toInt(), Color(0xFFFADCE7), Color(0xFF593243), R.string.color_pink),
    RED(0xFFDC143C.toInt(), Color(0xFFF8CDCD), Color(0xFF622C30), R.string.color_red),
    CORAL(0xFFFF2400.toInt(), Color(0xFFFDD5C4), Color(0xFF633827), R.string.color_coral),
    BLUE(0xFF1E90FF.toInt(), Color(0xFFD5E5FA), Color(0xFF27415F), R.string.color_blue),
    SLATE(0xFF1E3A5F.toInt(), Color(0xFFD5DAE4), Color(0xFF3A414F), R.string.color_slate),
    YELLOW(0xFFF9A825.toInt(), Color(0xFFFCF0B8), Color(0xFF524718), R.string.color_yellow),
    GREEN(0xFF388E3C.toInt(), Color(0xFFD6ECD2), Color(0xFF2E4A2F), R.string.color_green),
    ORANGE(0xFFEF6C00.toInt(), Color(0xFFFFE0B5), Color(0xFF5C4119), R.string.color_orange),
    LAVENDER(0xFFE1BEE7.toInt(), Color(0xFFE9DFF8), Color(0xFF473B5E), R.string.color_lavender),
    TEAL(0xFF4DB6AC.toInt(), Color(0xFFCCECE7), Color(0xFF1F4B48), R.string.color_teal);

    /** The color to show in the current theme. */
    val themed: Color
        @Composable get() = if (MaterialTheme.colorScheme.isLight) light else dark

    companion object {
        val Default = BLUE

        fun of(id: Int): NoteColor = entries.find { it.id == id } ?: Default
    }
}

/** The background of labels on a note. Translucent, so that they take on the note's color. */
val labelBackground: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
