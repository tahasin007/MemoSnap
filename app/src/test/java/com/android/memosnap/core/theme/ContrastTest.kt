package com.android.memosnap.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG asks for a contrast of at least 4.5:1 for text. Notes are read for longer and get 7:1. */
class ContrastTest {

    private fun assertReadable(
        name: String,
        text: Color,
        background: Color,
        minimum: Float = 4.5f
    ) {
        val lighter = maxOf(text.luminance(), background.luminance())
        val darker = minOf(text.luminance(), background.luminance())
        val contrast = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue("$name has a contrast of only $contrast", contrast >= minimum)
    }

    private fun assertReadable(scheme: ColorScheme) = with(scheme) {
        assertReadable("onPrimary", onPrimary, primary)
        assertReadable("onPrimaryContainer", onPrimaryContainer, primaryContainer)
        assertReadable("onSecondaryContainer", onSecondaryContainer, secondaryContainer)
        assertReadable("onErrorContainer", onErrorContainer, errorContainer)
        assertReadable("inverseOnSurface", inverseOnSurface, inverseSurface)
        assertReadable("inversePrimary", inversePrimary, inverseSurface)
        listOf(surface, surfaceContainerLow, surfaceContainer, surfaceContainerHigh).forEach {
            assertReadable("onSurface", onSurface, it)
            assertReadable("onSurfaceVariant", onSurfaceVariant, it)
            assertReadable("primary", primary, it)
            assertReadable("error", error, it)
        }
    }

    private fun assertNotesReadable(scheme: ColorScheme, color: (NoteColor) -> Color) =
        NoteColor.entries.forEach {
            val background = color(it)
            val label = scheme.onSurface.copy(alpha = 0.08f).compositeOver(background)
            assertReadable("$it", scheme.onSurface, background, minimum = 7f)
            assertReadable("A label on $it", scheme.onSurface, label)
        }

    @Test
    fun `text is readable in the light theme`() = assertReadable(LightColorScheme)

    @Test
    fun `text is readable in the dark theme`() = assertReadable(DarkColorScheme)

    @Test
    fun `notes are readable in the light theme`() =
        assertNotesReadable(LightColorScheme, NoteColor::light)

    @Test
    fun `notes are readable in the dark theme`() =
        assertNotesReadable(DarkColorScheme, NoteColor::dark)

    @Test
    fun `saved notes keep their color`() {
        assertEquals(NoteColor.BLUE, NoteColor.of(0xFF1E90FF.toInt()))
        assertEquals(NoteColor.SLATE, NoteColor.of(0xFF1E3A5F.toInt()))
        assertEquals(NoteColor.Default, NoteColor.of(0))
    }
}
