package com.android.memosnap.feature.note.util

/**
 * The part of Markdown that notes support. It is stored as part of the text, so formatted notes
 * stay readable everywhere, and older notes need no conversion.
 */
object Markdown {

    enum class TextStyle(val marker: String) {
        BOLD("**"),
        ITALIC("*"),
        STRIKETHROUGH("~~")
    }

    enum class LineStyle { HEADING, BULLETS, NUMBERS }

    /** Formatted text from [start] until [end], with a marker right before and after it. */
    data class StyledText(val style: TextStyle, val start: Int, val end: Int) {
        private val markerLength get() = style.marker.length
        val openingMarker get() = start - markerLength until start
        val closingMarker get() = end until end + markerLength
    }

    /** What makes a line a heading or a list item, such as "# ", "- " or "1. ". */
    data class LinePrefix(val style: LineStyle, val text: String, val number: Int? = null) {

        /** The prefix of the item after this one. */
        fun next(): String =
            if (number == null) text else text.replaceFirst("$number", "${number + 1}")
    }

    class Document(
        val styledTexts: List<StyledText>,
        val headings: List<IntRange>,
        /** Where the bullets are, which are typed as a hyphen, asterisk or plus. */
        val bullets: Set<Int>,
        /** The characters that only describe the formatting. */
        val markers: List<IntRange>
    )

    fun parse(text: String): Document {
        val styledTexts = mutableListOf<StyledText>()
        val headings = mutableListOf<IntRange>()
        val bullets = mutableSetOf<Int>()
        val markers = mutableListOf<IntRange>()

        var lineStart = 0
        text.split('\n').forEach { line ->
            val prefix = prefixOf(line)
            val contentStart = lineStart + (prefix?.text?.length ?: 0)
            when (prefix?.style) {
                LineStyle.HEADING -> {
                    markers += lineStart until contentStart
                    headings += contentStart until lineStart + line.length
                }

                LineStyle.BULLETS -> bullets += lineStart + line.indexOfFirst { !it.isWhitespace() }
                LineStyle.NUMBERS, null -> Unit
            }
            styledTexts += parseStyles(line.substring(contentStart - lineStart), contentStart)
            lineStart += line.length + 1
        }

        styledTexts.forEach { markers += listOf(it.openingMarker, it.closingMarker) }
        return Document(styledTexts, headings, bullets, markers)
    }

    fun prefixOf(line: String): LinePrefix? {
        headingPrefix.find(line)?.let { return LinePrefix(LineStyle.HEADING, it.value) }
        bulletPrefix.find(line)?.let { return LinePrefix(LineStyle.BULLETS, it.value) }
        return numberPrefix.find(line)?.let {
            LinePrefix(LineStyle.NUMBERS, it.value, it.groupValues[1].toInt())
        }
    }

    /** The text without the characters that only describe its formatting. */
    fun plainText(text: String): String {
        val hidden = parse(text).markers.flatten().toSet()
        return if (hidden.isEmpty()) text else text.filterIndexed { index, _ -> index !in hidden }
    }

    private fun parseStyles(content: String, offset: Int): List<StyledText> {
        // Markers that are already used are blanked out, so that ** is not taken for two *.
        val remaining = StringBuilder(content)
        return stylePatterns.flatMap { (style, pattern) ->
            pattern.findAll(remaining.toString()).map { match ->
                val length = style.marker.length
                val start = match.range.first
                val end = match.range.last + 1
                (0 until length).forEach {
                    remaining[start + it] = USED
                    remaining[end - 1 - it] = USED
                }
                StyledText(style, offset + start + length, offset + end - length)
            }.toList()
        }
    }

    private const val USED = '\uFFFC'

    private val headingPrefix = Regex("^#{1,3} +")
    private val bulletPrefix = Regex("^\\s*[-*+] +")
    private val numberPrefix = Regex("^\\s*(\\d{1,6})\\. +")

    // A marker followed by a space does not start anything, and neither does the one in 2*3*4.
    // Underscores have to be around whole words, which leaves names like my_file_name alone.
    private val stylePatterns = listOf(
        TextStyle.BOLD to Regex("\\*\\*(?!\\s)(.+?)\\*\\*(?!\\*)"),
        TextStyle.STRIKETHROUGH to Regex("~~(?!\\s)(.+?)~~"),
        TextStyle.ITALIC to Regex("(?!(?<=\\d)\\*\\d)\\*(?!\\s)([^*]+?)\\*"),
        TextStyle.ITALIC to Regex("(?<![\\p{L}\\p{N}_])_(?!\\s)([^_]+?)_(?![\\p{L}\\p{N}_])")
    )
}
