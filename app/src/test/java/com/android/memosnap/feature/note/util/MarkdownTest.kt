package com.android.memosnap.feature.note.util

import com.android.memosnap.feature.note.util.Markdown.TextStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {

    /** The formatted parts of a text, such as "BOLD:word". */
    private fun stylesOf(text: String) =
        Markdown.parse(text).styledTexts.map { "${it.style}:${text.substring(it.start, it.end)}" }

    @Test
    fun `finds formatted text`() {
        assertEquals(listOf("BOLD:b"), stylesOf("a **b** c"))
        assertEquals(listOf("ITALIC:b"), stylesOf("a *b* c"))
        assertEquals(listOf("ITALIC:b c"), stylesOf("a _b c_ d"))
        assertEquals(listOf("STRIKETHROUGH:b"), stylesOf("a ~~b~~ c"))
        assertEquals(listOf("BOLD:a", "BOLD:b"), stylesOf("**a** and **b**"))
        assertEquals(listOf("BOLD:liev"), stylesOf("unbe**liev**able"))
    }

    @Test
    fun `combines formatting`() {
        assertEquals(listOf("BOLD:*both*", "ITALIC:both"), stylesOf("***both***"))
        assertEquals(listOf("BOLD:b *i*", "ITALIC:i"), stylesOf("**b *i***"))
        assertEquals("both", Markdown.plainText("~~***both***~~"))
    }

    @Test
    fun `leaves ordinary text alone`() {
        listOf(
            "2*3*4 = 24", "2 * 3 * 4", "my_file_name.txt", "****", "**", "a ** b ** c",
            "~5 to ~6", "#tag", "-5 degrees", "3.14", "price* and tax*", "**one\ntwo**"
        ).forEach {
            assertEquals(it, Markdown.plainText(it))
            assertEquals(emptyList<String>(), stylesOf(it))
        }
    }

    @Test
    fun `plain text has no markers but keeps lists`() {
        assertEquals(
            "Trip\n- Pack the tent\n1. Call Ana",
            Markdown.plainText("## Trip\n- Pack the **tent**\n1. Call *Ana*")
        )
    }

    @Test
    fun `formats inside list items that start with an asterisk`() {
        assertEquals(listOf("ITALIC:b"), stylesOf("* a *b*"))
        assertEquals(setOf(0), Markdown.parse("* a *b*").bullets)
    }

    @Test
    fun `every position is within the text`() {
        val text = "# **A**\n\n- _b_ ~~c~~\n12. ***d***\n"
        val document = Markdown.parse(text)
        (document.markers + document.headings).forEach {
            assertEquals(true, it.first >= 0 && it.last < text.length)
        }
        assertEquals(listOf(TextStyle.BOLD), document.styledTexts.map { it.style }.take(1))
    }
}
