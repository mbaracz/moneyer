package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class CurrencyTest {
    private class Points(code: String, fractionDigits: Int) : Currency<Points>(code, fractionDigits)

    @Test
    fun codeAndFractionDigitsTogetherIdentifyCurrency() {
        assertEquals(Points("PTS", 2), Points("PTS", 2))
        assertEquals(Points("PTS", 2).hashCode(), Points("PTS", 2).hashCode())
        assertNotEquals(Points("PTS", 2), Points("PTS", 4))
        assertNotEquals(Points("PTS", 2), Points("XTS", 2))
    }

    @Test
    fun exposesCodeAndFractionDigits() {
        assertEquals("USD", USD.code)
        assertEquals(2, USD.fractionDigits)
    }

    @Test
    fun refusesFractionDigitsOutsideTheRange() {
        assertEquals(0, Points("PTS", 0).fractionDigits)
        assertEquals(18, Points("PTS", 18).fractionDigits)
        for (fractionDigits in listOf(-1, 19)) {
            assertFailsWith<IllegalArgumentException> { Points("PTS", fractionDigits) }
        }
    }

    @Test
    fun refusesCodeThatIsEmptyOrContainsWhitespace() {
        for (code in listOf("", " ", "P S", "PTS ", "PTS\n", "P\u00A0S")) {
            assertFailsWith<IllegalArgumentException>("\"$code\"") { Points(code, 0) }
        }
    }

    @Test
    fun printsAsItsCode() {
        assertEquals("USD", USD.toString())
    }
}
