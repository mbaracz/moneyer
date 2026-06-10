package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MoneyTest {
    // Two vouchers share a type, so only the runtime check can tell them apart
    private class Voucher(code: String, fractionDigits: Int = 0) :
        Currency<Voucher>(code, fractionDigits)

    private val largest = USD.ofMinorUnits(Long.MAX_VALUE)
    private val smallest = USD.ofMinorUnits(Long.MIN_VALUE)

    @Test
    fun majorUnitsBecomeMinorUnits() {
        assertEquals(USD.ofMinorUnits(1000), USD(10))
        assertEquals(USD.ofMinorUnits(1000), USD(10L))
        assertEquals(USD.ofMinorUnits(-1000), USD(-10))
        assertEquals(Points.ofMinorUnits(10), Points(10))
        assertEquals(Wei.ofMinorUnits(9_000_000_000_000_000_000), Wei(9))
        assertEquals(USD.ofMinorUnits(9_223_372_036_854_775_800), USD(92_233_720_368_547_758))
    }

    @Test
    fun majorUnitsOutOfRangeThrow() {
        assertFailsWith<ArithmeticException> { USD(92_233_720_368_547_759) }
        assertFailsWith<ArithmeticException> { USD(-92_233_720_368_547_759) }
        assertFailsWith<ArithmeticException> { USD(Long.MIN_VALUE) }
        assertFailsWith<ArithmeticException> { Wei(10) }
    }

    @Test
    fun currencyOfUnknownTypeCreatesUntypedMoney() {
        val currency: Currency<*> = USD

        assertEquals(USD(10), currency.ofMinorUnits(1000))
    }

    @Test
    fun givesItsCountOfMinorUnits() {
        assertEquals(1000L, USD(10).minorUnits)
        assertEquals(-1000L, USD(-10).minorUnits)
        assertEquals(7L, Points(7).minorUnits)
        assertEquals(1000L, BHD(1).minorUnits)
        assertEquals(Long.MAX_VALUE, largest.minorUnits)
        assertEquals(Long.MIN_VALUE, smallest.minorUnits)
    }

    @Test
    fun countOfMinorUnitsRoundTrips() {
        assertLaw({ nextWideLong() }) { count ->
            assertEquals(count, USD.ofMinorUnits(count).minorUnits)
        }
    }

    @Test
    fun addsAndSubtractsAmountsOfOneCurrency() {
        assertEquals(USD(15), USD(10) + USD(5))
        assertEquals(USD(-5), USD(5) - USD(10))
    }

    @Test
    fun multipliesByWholeNumber() {
        assertEquals(USD(30), USD(10) * 3)
        assertEquals(USD(-30), USD(10) * -3L)
        assertEquals(USD(0), USD(10) * 0)
    }

    @Test
    fun negatesAndTakesTheAbsoluteValue() {
        assertEquals(USD(-10), -USD(10))
        assertEquals(USD(10), USD(-10).absoluteValue)
        assertEquals(USD(10), USD(10).absoluteValue)
        assertEquals(USD(0), USD(0).absoluteValue)
    }

    @Test
    fun exactlyOneSignCheckHolds() {
        fun signs(money: Money<USD>) =
            listOf(money.isNegative(), money.isZero(), money.isPositive())

        assertEquals(listOf(true, false, false), signs(USD.ofMinorUnits(-1)))
        assertEquals(listOf(false, true, false), signs(USD(0)))
        assertEquals(listOf(false, false, true), signs(USD.ofMinorUnits(1)))
    }

    @Test
    fun resultsOutOfRangeThrow() {
        val cent = USD.ofMinorUnits(1)

        val error = assertFailsWith<ArithmeticException> { largest + cent }
        assertEquals("9223372036854775807 + 1 does not fit in a Long", error.message)
        assertFailsWith<ArithmeticException> { smallest + -cent }
        assertFailsWith<ArithmeticException> { smallest - cent }
        assertFailsWith<ArithmeticException> { largest - -cent }
        assertFailsWith<ArithmeticException> { largest * 2 }
        assertFailsWith<ArithmeticException> { smallest * -1 }
        assertFailsWith<ArithmeticException> { USD.ofMinorUnits(-1) * Long.MIN_VALUE }
        assertFailsWith<ArithmeticException> { -smallest }
        assertFailsWith<ArithmeticException> { smallest.absoluteValue }
    }

    @Test
    fun operationsOnTwoAmountsCompareTheirCurrencies() {
        val paper = Voucher("PAPER")
        val digital = Voucher("DIGITAL")

        for (operation in
            listOf<(Money<Voucher>, Money<Voucher>) -> Any>(
                { a, b -> a + b },
                { a, b -> a - b },
                { a, b -> a.compareTo(b) },
            )) {
            val error =
                assertFailsWith<IllegalArgumentException> { operation(paper(1), digital(1)) }
            assertEquals(
                "Expected money in PAPER with 0 fraction digits, " +
                    "found DIGITAL with 0 fraction digits",
                error.message,
            )
            assertFailsWith<IllegalArgumentException> {
                operation(paper(1), Voucher("PAPER", fractionDigits = 2)(1))
            }
        }
    }

    @Test
    fun twoInstancesOfOneCurrencyMix() {
        assertEquals(Voucher("PAPER")(3), Voucher("PAPER")(1) + Voucher("PAPER")(2))
    }

    @Test
    fun currencyAndMinorUnitsTogetherIdentifyMoney() {
        assertEquals(USD(15).hashCode(), (USD(10) + USD(5)).hashCode())
        assertNotEquals(USD(10), USD(15))
        assertNotEquals<Any>(USD(10), EUR(10))
        assertNotEquals<Any>(USD.ofMinorUnits(10), UnitPriceUsd.ofMinorUnits(10))
        assertFalse(USD(0).equals(EUR(0)))
        assertTrue(EUR(10) in setOf(USD(10), EUR(10)))
    }

    @Test
    fun printsTheFractionDigitsOfTheCurrencyAndItsCode() {
        assertEquals("10.00 USD", USD(10).toString())
        assertEquals("0.05 USD", USD.ofMinorUnits(5).toString())
        assertEquals("-0.05 USD", USD.ofMinorUnits(-5).toString())
        assertEquals("-1234.50 USD", USD.ofMinorUnits(-123_450).toString())
        assertEquals("0 PTS", Points(0).toString())
        assertEquals("-7 PTS", Points(-7).toString())
        assertEquals("1.234 BHD", BHD.ofMinorUnits(1234).toString())
        assertEquals("-0.001 BHD", BHD.ofMinorUnits(-1).toString())
        assertEquals("0.00000001 BTC", Bitcoin.ofMinorUnits(1).toString())
        assertEquals("-21.00000000 BTC", Bitcoin(-21).toString())
        assertEquals("-92233720368547758.08 USD", smallest.toString())
    }
}
