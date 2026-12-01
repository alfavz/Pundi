package id.pundi.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RupiahVisualTransformationTest {
    @Test
    fun sanitizeRupiahInput_stripsNonDigitsLeadingZerosAndCapsLength() {
        assertEquals("1500000", sanitizeRupiahInput("Rp 1.500.000"))
        assertEquals("", sanitizeRupiahInput("0"))
        assertEquals("", sanitizeRupiahInput("000"))
        assertEquals("50", sanitizeRupiahInput("0050"))
        assertEquals("1234567890123", sanitizeRupiahInput("123456789012345"))
    }

    @Test
    fun filter_formatsIndonesianThousandsCorrectly() {
        val cases = listOf(
            "" to "",
            "5" to "5",
            "500" to "500",
            "1000" to "1.000",
            "123456" to "123.456",
            "1234567" to "1.234.567",
            "9999999999999" to "9.999.999.999.999",
        )
        for ((input, expected) in cases) {
            val result = RupiahVisualTransformation.filter(AnnotatedString(input))
            assertEquals("input='$input'", expected, result.text.text)
        }
    }

    @Test
    fun offsetMapping_isValidMonotonicAndKeepsCaretAtRightEnd() {
        for (len in 0..13) {
            val raw = "1234567890123".take(len)
            val transformed = RupiahVisualTransformation.filter(AnnotatedString(raw))
            val formattedLen = transformed.text.text.length
            val mapping = transformed.offsetMapping

            assertEquals(0, mapping.originalToTransformed(0))
            assertEquals(formattedLen, mapping.originalToTransformed(len))
            if (len > 3) {
                assertEquals(0, mapping.transformedToOriginal(-1))
                assertEquals(len, mapping.transformedToOriginal(formattedLen + 10))
                assertEquals(0, mapping.originalToTransformed(-1))
                assertEquals(formattedLen, mapping.originalToTransformed(len + 10))
            }

            var prevTransformed = -1
            for (o in 0..len) {
                val t = mapping.originalToTransformed(o)
                assertTrue("o=$o t=$t out of bounds", t in 0..formattedLen)
                assertTrue("originalToTransformed not monotonic at o=$o", t >= prevTransformed)
                assertEquals("round-trip failed at o=$o len=$len", o, mapping.transformedToOriginal(t))
                prevTransformed = t
            }

            var prevOriginal = -1
            for (t in 0..formattedLen) {
                val o = mapping.transformedToOriginal(t)
                assertTrue("t=$t o=$o out of bounds", o in 0..len)
                assertTrue("transformedToOriginal not monotonic at t=$t", o >= prevOriginal)
                prevOriginal = o
            }
        }
    }
}
