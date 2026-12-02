package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

data class RichTextSpan(
    val start: Int,
    val end: Int,
    val colorArgb: Long? = null,
    val highlightArgb: Long? = null,
    val fontSizeSp: Float? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false
) {
    fun isEmpty(): Boolean {
        return colorArgb == null &&
            highlightArgb == null &&
            fontSizeSp == null &&
            !bold &&
            !italic &&
            !underline
    }
}

data class ActiveTextFormat(
    val colorArgb: Long? = null,
    val highlightArgb: Long? = null,
    val fontSizeSp: Float? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false
) {
    fun isDefault(): Boolean {
        return colorArgb == null &&
            highlightArgb == null &&
            fontSizeSp == null &&
            !bold &&
            !italic &&
            !underline
    }

    fun toSpan(start: Int, end: Int): RichTextSpan = RichTextSpan(
        start = start,
        end = end,
        colorArgb = colorArgb,
        highlightArgb = highlightArgb,
        fontSizeSp = fontSizeSp,
        bold = bold,
        italic = italic,
        underline = underline
    )
}

object RichTextCodec {

    fun encodeSpans(spans: List<RichTextSpan>): String {
        if (spans.isEmpty()) return "[]"
        val arr = JSONArray()
        for (span in spans) {
            if (span.end <= span.start || span.isEmpty()) continue
            val obj = JSONObject().apply {
                put("s", span.start)
                put("e", span.end)
                span.colorArgb?.let { put("c", it) }
                span.highlightArgb?.let { put("h", it) }
                span.fontSizeSp?.let { put("fs", it.toDouble()) }
                if (span.bold) put("b", true)
                if (span.italic) put("i", true)
                if (span.underline) put("u", true)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeSpans(json: String?): List<RichTextSpan> {
        if (json.isNullOrBlank() || json == "[]") return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val s = obj.optInt("s", 0)
                    val e = obj.optInt("e", 0)
                    if (e > s) {
                        add(
                            RichTextSpan(
                                start = s,
                                end = e,
                                colorArgb = if (obj.has("c")) obj.getLong("c") else null,
                                highlightArgb = if (obj.has("h")) obj.getLong("h") else null,
                                fontSizeSp = if (obj.has("fs")) obj.getDouble("fs").toFloat() else null,
                                bold = obj.optBoolean("b", false),
                                italic = obj.optBoolean("i", false),
                                underline = obj.optBoolean("u", false)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun buildAnnotatedString(
        text: String,
        spans: List<RichTextSpan>,
        defaultTextColor: Color? = null
    ): AnnotatedString {
        return buildAnnotatedString {
            append(text)
            val len = text.length
            for (span in spans) {
                val safeStart = span.start.coerceIn(0, len)
                val safeEnd = span.end.coerceIn(0, len)
                if (safeEnd <= safeStart) continue
                val decoration = if (span.underline) TextDecoration.Underline else null
                addStyle(
                    style = SpanStyle(
                        color = span.colorArgb?.let { Color(it) } ?: (defaultTextColor ?: Color.Unspecified),
                        background = span.highlightArgb?.let { Color(it) } ?: Color.Unspecified,
                        fontSize = span.fontSizeSp?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                        fontWeight = if (span.bold) FontWeight.Bold else null,
                        fontStyle = if (span.italic) FontStyle.Italic else null,
                        textDecoration = decoration
                    ),
                    start = safeStart,
                    end = safeEnd
                )
            }
        }
    }

    /**
     * Adjusts existing spans when text changes from [oldText] to [newText],
     * and applies [activeFormat] to any newly inserted characters.
     */
    fun updateSpansOnTextChange(
        oldText: String,
        newText: String,
        oldSpans: List<RichTextSpan>,
        activeFormat: ActiveTextFormat
    ): List<RichTextSpan> {
        if (oldText == newText) return oldSpans
        if (newText.isEmpty()) return emptyList()

        val oldLen = oldText.length
        val newLen = newText.length
        var prefix = 0
        val minLen = min(oldLen, newLen)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }
        var suffix = 0
        while (
            suffix < (oldLen - prefix) &&
            suffix < (newLen - prefix) &&
            oldText[oldLen - 1 - suffix] == newText[newLen - 1 - suffix]
        ) {
            suffix++
        }

        val removedCount = oldLen - prefix - suffix
        val insertedCount = newLen - prefix - suffix
        val delta = insertedCount - removedCount
        val changeEndOld = prefix + removedCount

        val adjusted = mutableListOf<RichTextSpan>()
        for (span in oldSpans) {
            if (span.end <= prefix) {
                adjusted.add(span)
            } else if (span.start >= changeEndOld) {
                val ns = span.start + delta
                val ne = span.end + delta
                if (ne > ns) adjusted.add(span.copy(start = ns, end = ne))
            } else {
                // Span overlaps the edited region
                val newStart = if (span.start < prefix) span.start else prefix + insertedCount
                val newEnd = if (span.end > changeEndOld) span.end + delta else prefix
                if (newEnd > newStart) {
                    adjusted.add(span.copy(start = newStart.coerceIn(0, newLen), end = newEnd.coerceIn(0, newLen)))
                }
            }
        }

        if (insertedCount > 0 && !activeFormat.isDefault()) {
            adjusted.add(activeFormat.toSpan(prefix, prefix + insertedCount))
        }

        return normalizeSpans(adjusted, newLen)
    }

    /**
     * Applies a specific formatting attribute change to [rangeStart, rangeEnd).
     */
    fun applyStyleToRange(
        spans: List<RichTextSpan>,
        textLength: Int,
        rangeStart: Int,
        rangeEnd: Int,
        transform: (RichTextSpan) -> RichTextSpan
    ): List<RichTextSpan> {
        val start = min(rangeStart, rangeEnd).coerceIn(0, textLength)
        val end = max(rangeStart, rangeEnd).coerceIn(0, textLength)
        if (end <= start) return spans

        // Collect all split boundaries
        val points = sortedSetOf(0, start, end, textLength)
        for (s in spans) {
            points.add(s.start.coerceIn(0, textLength))
            points.add(s.end.coerceIn(0, textLength))
        }
        val pts = points.toList()
        val result = mutableListOf<RichTextSpan>()
        for (i in 0 until pts.size - 1) {
            val segStart = pts[i]
            val segEnd = pts[i + 1]
            if (segEnd <= segStart) continue

            // Merge existing spans covering [segStart, segEnd)
            var merged = RichTextSpan(segStart, segEnd)
            var hadAny = false
            for (s in spans) {
                if (s.start <= segStart && s.end >= segEnd) {
                    hadAny = true
                    merged = RichTextSpan(
                        start = segStart,
                        end = segEnd,
                        colorArgb = s.colorArgb ?: merged.colorArgb,
                        highlightArgb = s.highlightArgb ?: merged.highlightArgb,
                        fontSizeSp = s.fontSizeSp ?: merged.fontSizeSp,
                        bold = s.bold || merged.bold,
                        italic = s.italic || merged.italic,
                        underline = s.underline || merged.underline
                    )
                }
            }
            val inTarget = segStart >= start && segEnd <= end
            val finalSeg = if (inTarget) transform(merged) else if (hadAny) merged else continue
            if (!finalSeg.isEmpty()) {
                result.add(finalSeg.copy(start = segStart, end = segEnd))
            }
        }
        return normalizeSpans(result, textLength)
    }

    fun normalizeSpans(spans: List<RichTextSpan>, maxLen: Int): List<RichTextSpan> {
        val clean = spans
            .map { it.copy(start = it.start.coerceIn(0, maxLen), end = it.end.coerceIn(0, maxLen)) }
            .filter { it.end > it.start && !it.isEmpty() }
            .sortedWith(compareBy({ it.start }, { it.end }))

        if (clean.isEmpty()) return emptyList()
        val merged = mutableListOf<RichTextSpan>()
        for (item in clean) {
            val prev = merged.lastOrNull()
            if (prev != null &&
                prev.end == item.start &&
                prev.colorArgb == item.colorArgb &&
                prev.highlightArgb == item.highlightArgb &&
                prev.fontSizeSp == item.fontSizeSp &&
                prev.bold == item.bold &&
                prev.italic == item.italic &&
                prev.underline == item.underline
            ) {
                merged[merged.lastIndex] = prev.copy(end = item.end)
            } else {
                merged.add(item)
            }
        }
        return merged
    }
}

class RichTextVisualTransformation(
    private val spans: List<RichTextSpan>
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = RichTextCodec.buildAnnotatedString(text.text, spans)
        return TransformedText(styled, OffsetMapping.Identity)
    }
}
