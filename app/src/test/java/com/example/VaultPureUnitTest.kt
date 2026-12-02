package com.example

import com.example.data.model.ActiveTextFormat
import com.example.data.model.RichTextCodec
import com.example.data.model.RichTextSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultPureUnitTest {

    @Test
    fun richTextSpansPreserveColorsAndSizesAcrossEdits() {
        val initial = "مرحبا بكم في المعطن"
        var spans = listOf(RichTextSpan(0, 5, colorArgb = 0xFFE2AD47L, bold = true))
        spans = RichTextCodec.applyStyleToRange(
            spans = spans,
            textLength = initial.length,
            rangeStart = 13,
            rangeEnd = initial.length
        ) { it.copy(fontSizeSp = 24f, highlightArgb = 0x5532C4A6L) }

        val updatedText = "مرحبا بكم جدا في المعطن"
        val shifted = RichTextCodec.updateSpansOnTextChange(
            oldText = initial,
            newText = updatedText,
            oldSpans = spans,
            activeFormat = ActiveTextFormat()
        )

        assertEquals(2, shifted.size)
        assertTrue(shifted.any { it.start == 0 && it.end == 5 && it.bold })
        assertTrue(shifted.any { it.fontSizeSp == 24f && it.highlightArgb == 0x5532C4A6L })
    }

    @Test
    fun richTextActiveFormatAppliesToInsertedCharacters() {
        val updated = RichTextCodec.updateSpansOnTextChange(
            oldText = "أهلا",
            newText = "أهلا وسهلا",
            oldSpans = emptyList(),
            activeFormat = ActiveTextFormat(colorArgb = 0xFF32C4A6L, italic = true)
        )
        assertEquals(1, updated.size)
        assertEquals(4, updated.first().start)
        assertEquals(10, updated.first().end)
        assertTrue(updated.first().italic)
        assertEquals(0xFF32C4A6L, updated.first().colorArgb)
    }
}
