package com.android.memosnap.feature.note.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTextTest {

    private val text = "# **A** b\n- c *d*\n~~e~~"

    @Test
    fun `hides the markers and shows bullets`() {
        assertEquals("A b\n• c d\ne", markdownPreview(text).text)
    }

    @Test
    fun `keeps every character while editing`() {
        val shown = MarkdownTransformation(Color.Gray).filter(AnnotatedString(text))

        assertEquals(text.replace("- c", "• c"), shown.text.text)
        (0..text.length).forEach {
            assertEquals(it, shown.offsetMapping.originalToTransformed(it))
            assertEquals(it, shown.offsetMapping.transformedToOriginal(it))
        }
    }

    @Test
    fun `a tap on formatted text finds the same character in the stored text`() {
        val shown = MarkdownTransformation(null).filter(AnnotatedString(text))
        val length = shown.text.length

        listOf("A", "b", "c", "d", "e").forEach {
            assertEquals(
                text.indexOf(it),
                shown.offsetMapping.transformedToOriginal(shown.text.text.indexOf(it))
            )
        }
        assertTrue((0..text.length).all {
            shown.offsetMapping.originalToTransformed(it) in 0..length
        })
        assertEquals(text.length, shown.offsetMapping.transformedToOriginal(length))
    }
}
