package com.android.memosnap.feature.note.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import com.android.memosnap.feature.note.util.Markdown

private val HeadingStyle = SpanStyle(fontWeight = FontWeight.Bold, fontSize = 1.3.em)

/** Formatted text for a preview, where headings are bold but not larger. */
fun markdownPreview(text: String): AnnotatedString =
    render(text, markerColor = null, headingStyle = SpanStyle(fontWeight = FontWeight.Bold)).text

/**
 * Formats the text of a text field.
 *
 * The markers are shown in [markerColor], which makes them editable, or hidden if it is null.
 */
data class MarkdownTransformation(private val markerColor: Color?) : VisualTransformation {
    override fun filter(text: AnnotatedString) = render(text.text, markerColor, HeadingStyle)
}

private fun render(text: String, markerColor: Color?, headingStyle: SpanStyle): TransformedText {
    val document = Markdown.parse(text)
    val hidden = BooleanArray(text.length)
    if (markerColor == null) document.markers.forEach { it.forEach { i -> hidden[i] = true } }

    // Which position each position has after hiding the markers, and the other way around.
    val shown = StringBuilder()
    val toShown = IntArray(text.length + 1)
    text.forEachIndexed { index, char ->
        toShown[index] = shown.length
        if (!hidden[index]) shown.append(if (index in document.bullets) '•' else char)
    }
    toShown[text.length] = shown.length
    val toOriginal = IntArray(shown.length + 1)
    toShown.forEachIndexed { original, position -> toOriginal[position] = original }

    val result = AnnotatedString.Builder(shown.toString()).apply {
        fun style(style: SpanStyle, start: Int, end: Int) {
            if (toShown[start] < toShown[end]) addStyle(style, toShown[start], toShown[end])
        }
        document.headings.forEach { style(headingStyle, it.first, it.last + 1) }
        document.styledTexts.forEach { style(it.style.spanStyle(), it.start, it.end) }
        if (markerColor != null) {
            document.markers.forEach { style(SpanStyle(markerColor), it.first, it.last + 1) }
        }
    }.toAnnotatedString()

    return TransformedText(
        result,
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = toShown[offset]
            override fun transformedToOriginal(offset: Int) = toOriginal[offset]
        }
    )
}

private fun Markdown.TextStyle.spanStyle() = when (this) {
    Markdown.TextStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
    Markdown.TextStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
    Markdown.TextStyle.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
}
