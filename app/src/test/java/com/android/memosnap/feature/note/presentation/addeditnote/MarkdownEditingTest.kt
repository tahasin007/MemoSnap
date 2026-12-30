package com.android.memosnap.feature.note.presentation.addeditnote

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.android.memosnap.feature.note.util.Markdown.LineStyle
import com.android.memosnap.feature.note.util.Markdown.TextStyle
import org.junit.Assert.assertEquals
import org.junit.Test

/** Texts are written with [ and ] around the selection, or | for a cursor. */
class MarkdownEditingTest {

    private fun value(marked: String): TextFieldValue {
        val text = marked.filterNot { it in "[]|" }
        val start = marked.indexOfFirst { it in "[|" }
        val end = if ('|' in marked) start else marked.indexOf(']') - 1
        return TextFieldValue(text, TextRange(start, end))
    }

    private fun TextFieldValue.marked() = if (selection.collapsed) {
        text.replaceRange(selection.min, selection.min, "|")
    } else {
        text.replaceRange(selection.max, selection.max, "]")
            .replaceRange(selection.min, selection.min, "[")
    }

    private fun assertToggle(before: String, after: String, style: TextStyle = TextStyle.BOLD) =
        assertEquals(after, value(before).toggle(style).marked())

    private fun assertToggle(before: String, after: String, style: LineStyle) =
        assertEquals(after, value(before).toggle(style).marked())

    private fun assertEnter(before: String, after: String) {
        val previous = value(before)
        val position = previous.selection.min
        val typed = TextFieldValue(
            previous.text.replaceRange(position, previous.selection.max, "\n"),
            TextRange(position + 1)
        )
        assertEquals(after, typed.continueListAfter(previous).marked())
    }

    @Test
    fun `formats the selection and removes it again`() {
        assertToggle("a [word] b", "a **[word]** b")
        assertToggle("a **[word]** b", "a [word] b")
        assertToggle("a [**word**] b", "a [word] b")
        assertToggle("a **wo|rd** b", "a wo|rd b")
        assertToggle("[word]", "~~[word]~~", TextStyle.STRIKETHROUGH)
    }

    @Test
    fun `adds a second style`() {
        assertToggle("**[word]**", "***[word]***", TextStyle.ITALIC)
        assertToggle("***[word]***", "**[word]**", TextStyle.ITALIC)
        assertToggle("***[word]***", "*[word]*", TextStyle.BOLD)
    }

    @Test
    fun `starts and ends formatting while typing`() {
        assertToggle("a |", "a **|**")
        assertToggle("a **|**", "a |")
        assertToggle("a **b|**", "a **b**|")
        assertToggle("|", "*|*", TextStyle.ITALIC)
        assertToggle("**|**", "***|***", TextStyle.ITALIC)
        assertToggle("***|***", "**|**", TextStyle.ITALIC)
        assertToggle("***|***", "*|*", TextStyle.BOLD)
    }

    @Test
    fun `does not put markers next to spaces or in front of bullets`() {
        assertToggle("a[ word ]b", "a[ **word** ]b")
        assertToggle("[- Milk\n\n- Eggs]", "[- **Milk**\n\n- **Eggs]**")
        assertToggle("[- **Milk**\n\n- **Eggs]**", "[- Milk\n\n- Eggs]")
        assertToggle("a[  ]b", "a[  ]b")
    }

    @Test
    fun `merges with text that is formatted already`() {
        assertToggle("[a **b] c**", "**[a b] c**")
        assertToggle("[a **b** c]", "**[a b c]**")
    }

    @Test
    fun `formats and unformats lines`() {
        assertToggle("a\nb|c", "a\n# b|c", LineStyle.HEADING)
        assertToggle("a\n# b|c", "a\nb|c", LineStyle.HEADING)
        assertToggle("|", "- |", LineStyle.BULLETS)
        assertToggle("- |", "|", LineStyle.BULLETS)
        assertToggle("a[a\n\nb]b", "- a[a\n\n- b]b", LineStyle.BULLETS)
        assertToggle("- a[a\n\n- b]b", "a[a\n\nb]b", LineStyle.BULLETS)
        assertToggle("- a[a\n- b]b", "1. a[a\n2. b]b", LineStyle.NUMBERS)
    }

    @Test
    fun `enter continues a list`() {
        assertEnter("- Milk|", "- Milk\n- |")
        assertEnter("x\n* Milk|\ny", "x\n* Milk\n* |\ny")
        assertEnter("9. Milk|", "9. Milk\n10. |")
        assertEnter("  - Mi|lk", "  - Mi\n  - |lk")
    }

    @Test
    fun `enter on an empty item ends the list`() {
        assertEnter("- Milk\n- |", "- Milk\n|")
        assertEnter("1. |", "|")
    }

    @Test
    fun `enter elsewhere is just a new line`() {
        assertEnter("Milk|", "Milk\n|")
        assertEnter("|- Milk", "\n|- Milk")
        assertEnter("# Title|", "# Title\n|")
        assertEnter("|", "\n|")
    }

    @Test
    fun `other changes do not continue a list`() {
        val before = value("- Milk\n|x")
        val afterDeleting = value("- Milk\n|")
        assertEquals("- Milk\n|", afterDeleting.continueListAfter(before).marked())
    }

    @Test
    fun `buttons know which formatting is in use`() {
        assertEquals(true, value("**|**").has(TextStyle.BOLD))
        assertEquals(false, value("**|**").has(TextStyle.ITALIC))
        assertEquals(true, value("**a|b**").has(TextStyle.BOLD))
        assertEquals(false, value("**ab** |c").has(TextStyle.BOLD))
        assertEquals(false, value("**a|b**").has(TextStyle.ITALIC))
        assertEquals(true, value("- a[\n- b]").has(LineStyle.BULLETS))
        assertEquals(true, value("[**a**\n**b**]").has(TextStyle.BOLD))
        assertEquals(false, value("[**a**\nb]").has(TextStyle.BOLD))
        assertEquals(false, value("- a[\nb]").has(LineStyle.BULLETS))
    }
}
