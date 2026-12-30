package com.android.memosnap.feature.note.presentation.addeditnote

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.android.memosnap.feature.note.util.Markdown
import com.android.memosnap.feature.note.util.Markdown.LineStyle
import com.android.memosnap.feature.note.util.Markdown.StyledText
import com.android.memosnap.feature.note.util.Markdown.TextStyle

/** What the formatting buttons do to the text and its selection. */

fun TextFieldValue.has(style: TextStyle): Boolean =
    isBetweenMarkers(style) || styledTextsInUse(style).isNotEmpty()

fun TextFieldValue.has(style: LineStyle): Boolean =
    formattableLines().all { Markdown.prefixOf(text.substring(it))?.style == style }

fun TextFieldValue.toggle(style: TextStyle): TextFieldValue {
    val marker = style.marker
    val cursor = selection.min

    val inUse = styledTextsInUse(style)
    if (inUse.isNotEmpty()) {
        // At the end of formatted text, the button means: continue without the formatting.
        return if (selection.collapsed && cursor == inUse.first().end) {
            copy(selection = TextRange(cursor + marker.length))
        } else {
            edit(inUse.flatMap { it.markers() }.map { Replacement(it, "") })
        }
    }

    if (selection.collapsed) {
        return if (isBetweenMarkers(style)) {
            // Pressed twice without typing anything.
            edit(listOf(Replacement(cursor - marker.length until cursor + marker.length, "")))
        } else {
            TextFieldValue(
                text = text.replaceRange(cursor, cursor, marker + marker),
                selection = TextRange(cursor + marker.length)
            )
        }
    }

    val styledTexts = Markdown.parse(text).styledTexts.filter { it.style == style }
    val replacements = selectedPieces().flatMap { piece ->
        // Text that is partly formatted already becomes one piece.
        val merged = styledTexts.filter {
            it.openingMarker.first <= piece.last && it.closingMarker.last >= piece.first
        }
        val start = minOf(piece.first, merged.minOfOrNull { it.openingMarker.first } ?: piece.first)
        val end = maxOf(piece.last, merged.maxOfOrNull { it.closingMarker.last } ?: piece.last) + 1
        buildList {
            add(Replacement(start until start, marker))
            merged.forEach { styled -> styled.markers().forEach { add(Replacement(it, "")) } }
            add(Replacement(end until end, marker))
        }
    }
    return edit(replacements)
}

fun TextFieldValue.toggle(style: LineStyle): TextFieldValue {
    val remove = has(style)
    return edit(
        formattableLines().mapIndexed { index, line ->
            val oldPrefix = Markdown.prefixOf(text.substring(line))?.text.orEmpty()
            val newPrefix = when {
                remove -> ""
                style == LineStyle.HEADING -> "# "
                style == LineStyle.BULLETS -> "- "
                else -> "${index + 1}. "
            }
            Replacement(line.first until line.first + oldPrefix.length, newPrefix)
        }
    )
}

/**
 * Starts the next list item after Enter, or ends the list if the current one is empty.
 *
 * To be called on the new value of a text field, with the [previous] one.
 */
fun TextFieldValue.continueListAfter(previous: TextFieldValue): TextFieldValue {
    val cursor = selection.min
    val isEnter = selection.collapsed && cursor > 0 && text[cursor - 1] == '\n' &&
            text.count { it == '\n' } == previous.text.count { it == '\n' } + 1 &&
            text.substring(cursor) == previous.text.substring(previous.selection.max)
    if (!isEnter) return this

    val lineStart = text.lastIndexOf('\n', cursor - 2) + 1
    if (lineStart >= cursor) return this
    val line = text.substring(lineStart, cursor - 1)
    val prefix = Markdown.prefixOf(line)?.takeIf { it.style != LineStyle.HEADING } ?: return this

    return if (line.length == prefix.text.length) {
        TextFieldValue(text.removeRange(lineStart, cursor), TextRange(lineStart))
    } else {
        val next = prefix.next()
        TextFieldValue(text.replaceRange(cursor, cursor, next), TextRange(cursor + next.length))
    }
}

/** Whether formatting was turned on and nothing has been typed yet. */
private fun TextFieldValue.isBetweenMarkers(style: TextStyle): Boolean {
    if (!selection.collapsed) return false
    val character = style.marker.first()
    val count = minOf(
        text.take(selection.min).takeLastWhile { it == character }.length,
        text.drop(selection.min).takeWhile { it == character }.length
    )
    // Two asterisks are bold, one is italic and three are both.
    return if (style == TextStyle.ITALIC) count % 2 == 1 else count >= 2
}

/** The formatted texts that the selection is in, or none if a part of it is not formatted. */
private fun TextFieldValue.styledTextsInUse(style: TextStyle): List<StyledText> {
    val styledTexts = Markdown.parse(text).styledTexts.filter { it.style == style }
    if (selection.collapsed) {
        return listOfNotNull(styledTexts.find { selection.min in it.start..it.end })
    }
    val inUse = selectedPieces().map { piece ->
        // Selected text may include the markers, for example after a double tap.
        styledTexts.find {
            piece.first >= it.openingMarker.first && piece.last <= it.closingMarker.last
        }
    }
    return if (null in inUse) emptyList() else inUse.filterNotNull()
}

/**
 * The selected text of every line, since formatting ends with the line. Leaves out bullets and the
 * spaces around the text, where markers would not work.
 */
private fun TextFieldValue.selectedPieces(): List<IntRange> = selectedLines().mapNotNull { line ->
    val prefixLength = Markdown.prefixOf(text.substring(line))?.text?.length ?: 0
    val start = maxOf(selection.min, line.first + prefixLength)
    val end = minOf(selection.max, line.last + 1)
    val characters = (start until end).filterNot { text[it].isWhitespace() }
    if (characters.isEmpty()) null else characters.first()..characters.last()
}

private fun StyledText.markers() = listOf(openingMarker, closingMarker)

/** The lines that the selection touches, without their line breaks. */
private fun TextFieldValue.selectedLines(): List<IntRange> {
    var start = 0
    return text.split('\n').map { line ->
        (start until start + line.length).also { start += line.length + 1 }
    }.filter { it.first <= selection.max && it.last + 1 >= selection.min }
}

/** The selected lines without the blank ones between them, which stay blank. */
private fun TextFieldValue.formattableLines(): List<IntRange> = selectedLines().let { lines ->
    lines.filter { text.substring(it).isNotBlank() }.ifEmpty { lines }
}

private class Replacement(val range: IntRange, val text: String)

/** Applies replacements, which are in order, and keeps the same text selected. */
private fun TextFieldValue.edit(replacements: List<Replacement>): TextFieldValue {
    val result = StringBuilder()
    var position = 0
    var start = selection.min
    var end = selection.max
    replacements.forEach { replacement ->
        val from = replacement.range.first
        val to = replacement.range.last + 1
        result.append(text, position, from).append(replacement.text)
        position = to

        val change = replacement.text.length - (to - from)
        // A marker added after the selected text does not become part of the selection.
        val isAfterSelection = from == to && !selection.collapsed && selection.max == from
        start += if (selection.min >= to) change else minOf(0, from - selection.min)
        end += when {
            isAfterSelection -> 0
            selection.max >= to -> change
            else -> minOf(0, from - selection.max)
        }
    }
    result.append(text, position, text.length)
    return TextFieldValue(result.toString(), TextRange(start, maxOf(start, end)))
}
