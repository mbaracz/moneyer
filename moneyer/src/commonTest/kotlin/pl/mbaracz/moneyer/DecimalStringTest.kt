package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DecimalStringTest {
    private val malformed =
        listOf("", "-", ".", "10.", ".50", "-.50", "+1.00", " 1.00", "1.00 ", "1.00\n", "--1") +
            listOf("1,00", "1,000.00", "1 000", "1.0.0", "1.-5", "1e2", "1E-2", "0x1", "1_0") +
            listOf("NaN", "Infinity", "١.٠٠", "10.00 USD")

    @Test
    fun unnecessaryReadsOnlyAmountThatFitsTheFractionDigits() {
        assertEquals(USD(10), USD.parse("10.0000", Rounding.Unnecessary))
        assertEquals(USD.ofMinorUnits(1050), USD.parse("10.5", Rounding.Unnecessary))
        assertEquals(USD(-10), USD.parse("-10", Rounding.Unnecessary))
        assertEquals(USD(0), USD.parse("-0.00", Rounding.Unnecessary))
        assertEquals(USD(7), USD.parse("007", Rounding.Unnecessary))

        val error =
            assertFailsWith<ArithmeticException> { USD.parse("10.0050", Rounding.Unnecessary) }
        assertEquals("10.0050 USD in minor units is not a whole number", error.message)
    }

    @Test
    fun otherModesRoundToTheFractionDigits() {
        assertEquals(USD.ofMinorUnits(1001), USD.parse("10.0050", Rounding.HalfUp))
        assertEquals(USD(10), USD.parse("10.0050", Rounding.HalfEven))
        assertEquals(USD.ofMinorUnits(1001), USD.parse("10.00500001", Rounding.HalfEven))
        assertEquals(USD(10), USD.parse("10.00499999", Rounding.HalfUp))
        assertEquals(USD.ofMinorUnits(-1), USD.parse("-0.001", Rounding.Floor))
        assertEquals(USD(0), USD.parse("-0.001", Rounding.Ceiling))
        assertEquals(Points(3), Points.parse("2.5", Rounding.HalfUp))
    }

    @Test
    fun malformedStringsAreRejected() {
        for (text in malformed) {
            assertFailsWith<IllegalArgumentException>(text) { USD.parse(text, Rounding.Down) }
            assertFailsWith<IllegalArgumentException>(text) { USD(0).multiply(text, Rounding.Down) }
            assertNull(USD.parseOrNull(text, Rounding.Down), text)
        }
        val error = assertFailsWith<IllegalArgumentException> { USD.parse("1e2", Rounding.Down) }
        assertEquals("Expected a decimal number such as -10.50, found \"1e2\"", error.message)
    }

    @Test
    fun readsEveryAmountInRange() {
        val largest = USD.ofMinorUnits(Long.MAX_VALUE)
        val smallest = USD.ofMinorUnits(Long.MIN_VALUE)

        assertEquals(largest, USD.parse("92233720368547758.07", Rounding.Unnecessary))
        assertEquals(smallest, USD.parse("-92233720368547758.08", Rounding.Unnecessary))
        assertEquals(largest, USD.parse("92233720368547758.079", Rounding.Down))
        assertEquals(smallest, USD.parse("-92233720368547758.089", Rounding.Down))
        assertEquals(Wei(9), Wei.parse("9", Rounding.Unnecessary))

        assertOutOfRange("92233720368547758.08", Rounding.Unnecessary)
        assertOutOfRange("92233720368547758.071", Rounding.Up)
        assertOutOfRange("-92233720368547758.081", Rounding.Up)
        assertOutOfRange("92233720368547759", Rounding.Down)
        assertOutOfRange("-18446744073709551616", Rounding.Down)
        assertOutOfRange("1" + "0".repeat(40), Rounding.Down)
    }

    private fun assertOutOfRange(amount: String, rounding: Rounding) {
        val error = assertFailsWith<ArithmeticException>(amount) { USD.parse(amount, rounding) }
        assertEquals("$amount USD in minor units does not fit in a Long", error.message)
        assertNull(USD.parseOrNull(amount, rounding), amount)
    }

    @Test
    fun stringCanHaveMoreDigitsThanLong() {
        val zeros = "0".repeat(40)
        assertEquals(USD(10), USD.parse("${zeros}10.$zeros", Rounding.Unnecessary))
        assertEquals(USD.ofMinorUnits(1), USD.parse("0.${zeros}1", Rounding.Up))

        // Half of a minor unit, and the smallest step above it
        assertEquals(USD(0), USD.parse("0.005$zeros", Rounding.HalfDown))
        assertEquals(USD.ofMinorUnits(1), USD.parse("0.005${zeros}1", Rounding.HalfDown))
        assertEquals(USD(0), USD(0).multiply("1$zeros", Rounding.Unnecessary))
    }

    @Test
    fun parseOrNullReturnsWhatParseReturns() {
        assertEquals(USD.ofMinorUnits(1050), USD.parseOrNull("10.5", Rounding.Unnecessary))
        assertEquals(USD.ofMinorUnits(1001), USD.parseOrNull("10.0050", Rounding.HalfUp))
        assertNull(USD.parseOrNull("10.0050", Rounding.Unnecessary))
    }

    @Test
    fun currencyOfUnknownTypeReadsUntypedMoney() {
        val currency: Currency<*> = UnitPriceUsd

        assertEquals(UnitPriceUsd(10), currency.parse("10.00", Rounding.Unnecessary))
        assertEquals(
            UnitPriceUsd(10),
            currency.parseOrNull("10.00", Rounding.Unnecessary),
        )
    }

    @Test
    fun printedAmountReadsBackAsTheSameAmount() {
        for (currency in listOf(Points, USD, BHD, Bitcoin)) {
            assertLaw({ nextWideLong() }) { minorUnits ->
                val money: Money<*> = currency.ofMinorUnits(minorUnits)
                val amount = money.toString().substringBefore(' ')
                assertEquals(money, currency.parse(amount, Rounding.Unnecessary))
            }
        }
    }

    @Test
    fun multipliesByDecimalString() {
        assertEquals(USD.ofMinorUnits(825), USD(100).multiply("0.0825", Rounding.Unnecessary))
        // 19.99 * 0.0825 is 1.649175
        assertEquals(
            USD.ofMinorUnits(165),
            USD.ofMinorUnits(1999).multiply("0.0825", Rounding.HalfUp),
        )
        assertEquals(USD(-150), USD(100).multiply("-1.5", Rounding.Unnecessary))
        assertEquals(USD(150), USD(-100).multiply("-1.5", Rounding.Unnecessary))

        val inexact =
            assertFailsWith<ArithmeticException> {
                USD.ofMinorUnits(1).multiply("0.5", Rounding.Unnecessary)
            }
        assertEquals("1 * 0.5 is not a whole number", inexact.message)
        assertFailsWith<ArithmeticException> {
            USD.ofMinorUnits(Long.MAX_VALUE).multiply("1.1", Rounding.Down)
        }
    }

    @Test
    fun decimalStringMultipliesLikeTheEquivalentFraction() {
        // Wei prints 18 digits after the point, so the string is the numerator over 10^18
        val denominator = 1_000_000_000_000_000_000
        assertLaw({ nextWideLong() to nextWideLong() }) { (minorUnits, numerator) ->
            val money = USD.ofMinorUnits(minorUnits)
            val factor = Wei.ofMinorUnits(numerator).toString().substringBefore(' ')

            for (rounding in Rounding.entries) {
                assertEquals(
                    resultOrNull { money.multiply(numerator, denominator, rounding) },
                    resultOrNull { money.multiply(factor, rounding) },
                    "$rounding",
                )
            }
        }
    }

    private fun resultOrNull(operation: () -> Money<USD>): Money<USD>? =
        try {
            operation()
        } catch (_: ArithmeticException) {
            null
        }

    @Test
    fun multiplyingUntypedMoneyKeepsItsCurrency() {
        val money: Money<*> = UnitPriceUsd(1)

        assertEquals(
            UnitPriceUsd.ofMinorUnits(825),
            money.multiply("0.0825", Rounding.Unnecessary),
        )
    }
}
