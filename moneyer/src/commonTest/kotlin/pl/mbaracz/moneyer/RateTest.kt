package pl.mbaracz.moneyer

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class RateTest {
    private val usdToEur = Rate(USD, EUR, "0.9234")
    private val eurToJpy = Rate(EUR, JPY, "162.5")

    private fun <A : Currency<A>, B : Currency<B>> Random.nextRate(
        source: A,
        target: B,
        limit: Long = Long.MAX_VALUE,
    ) = Rate(source, target, nextPositive(limit), nextPositive(limit))

    @Test
    fun decimalStringAndTwoWholeNumbersGiveTheSameRate() {
        assertEquals(Rate(USD, EUR, 9234, 10_000), usdToEur)
        assertEquals(Rate(USD, EUR, 4617, 5000), usdToEur)
        assertEquals(Rate(USD, JPY, 150, 1), Rate(USD, JPY, "150"))
        assertEquals(Rate(USD, EUR, 1, 2), Rate(USD, EUR, "00.50"))
    }

    @Test
    fun printsTheWorthOfOneMajorUnitOfTheSource() {
        assertEquals("1 USD = 4617/5000 EUR", usdToEur.toString())
        assertEquals("1 USD = 150 JPY", Rate(USD, JPY, 300, 2).toString())
    }

    @Test
    fun zeroAndNegativeRatesAreRejected() {
        for (decimal in listOf("0", "0.00", "-0", "-0.9234", "-99999999999999999999")) {
            assertFailsWith<IllegalArgumentException>(decimal) { Rate(USD, EUR, decimal) }
        }

        val fractions =
            listOf(0L to 1L, 1L to 0L, -1L to 2L, 1L to -2L, -1L to -2L, Long.MIN_VALUE to 1L)

        for ((numerator, denominator) in fractions) {
            assertFailsWith<IllegalArgumentException>("$numerator/$denominator") {
                Rate(USD, EUR, numerator, denominator)
            }
        }
    }

    @Test
    fun malformedDecimalStringsAreRejected() {
        val malformed =
            listOf("", "-", ".", ".5", "1.", "+1", " 1", "1 ", "1,5", "1.2.3", "1e3", "NaN", "٣")

        for (decimal in malformed) {
            assertFailsWith<IllegalArgumentException>(decimal) { Rate(USD, EUR, decimal) }
        }
    }

    @Test
    fun decimalStringThatDoesNotFitThrows() {
        assertEquals(
            Rate(Wei, USD, 1, 1_000_000_000_000_000_000),
            Rate(Wei, USD, "0.000000000000000001"),
        )
        assertFailsWith<ArithmeticException> { Rate(Wei, USD, "0.0000000000000000001") }

        assertEquals(Rate(USD, Wei, Long.MAX_VALUE, 1), Rate(USD, Wei, "9223372036854775807"))

        val error = assertFailsWith<ArithmeticException> { Rate(USD, Wei, "9223372036854775808") }
        assertEquals("The rate 9223372036854775808 does not fit in a Long", error.message)
    }

    @Test
    fun zerosAtTheEndsOfDecimalStringDoNotCount() {
        val zeros = "0".repeat(40)

        assertEquals(usdToEur, Rate(USD, EUR, "${zeros}0.9234$zeros"))
    }

    @Test
    fun inversionSwapsTheCurrenciesAndTheFraction() {
        val eurToUsd: Rate<EUR, USD> = usdToEur.inverse()

        assertEquals(Rate(EUR, USD, 5000, 4617), eurToUsd)
    }

    @Test
    fun compositionMultipliesTheRates() {
        val usdToJpy: Rate<USD, JPY> = usdToEur * eurToJpy

        // 0.9234 * 162.5 is 150.0525
        assertEquals(Rate(USD, JPY, "150.0525"), usdToJpy)
    }

    @Test
    fun compositionThrowsOnlyIfTheResultDoesNotFit() {
        val largest = Rate(USD, EUR, Long.MAX_VALUE, 2)
        assertEquals(Rate(USD, JPY, Long.MAX_VALUE, 1), largest * Rate(EUR, JPY, 2, 1))
        assertFailsWith<ArithmeticException> { largest * Rate(EUR, JPY, 4, 1) }

        val smallest = Rate(USD, EUR, 2, Long.MAX_VALUE)
        assertEquals(Rate(USD, JPY, 1, Long.MAX_VALUE), smallest * Rate(EUR, JPY, 1, 2))
        assertFailsWith<ArithmeticException> { smallest * Rate(EUR, JPY, 1, 4) }
    }

    @Test
    fun twoRatesBelowTenWithEightDigitsAlwaysCompose() {
        val scale = 100_000_000L

        assertLaw({ List(2) { nextLong(1, 10 * scale) } }) { (a, b) ->
            assertEquals(
                Rate(USD, JPY, a * b, scale * scale),
                Rate(USD, EUR, a, scale) * Rate(EUR, JPY, b, scale),
            )
        }
    }

    @Test
    fun composingThroughUnequalCurrenciesOfOneTypeThrows() {
        class Token(code: String) : Currency<Token>(code, 0)

        val toA = Rate(USD, Token("A"), 1, 2)
        assertEquals(Rate(USD, EUR, 1, 6), toA * Rate(Token("A"), EUR, 1, 3))

        val error = assertFailsWith<IllegalArgumentException> { toA * Rate(Token("B"), EUR, 1, 3) }
        assertEquals(
            "Expected a rate from A with 0 fraction digits, found one from B with 0 fraction digits",
            error.message,
        )
    }

    @Test
    fun ratesAreEqualWhenTheirFractionsAndCurrenciesAre() {
        assertEquals(usdToEur.hashCode(), Rate(USD, EUR, 4617, 5000).hashCode())
        assertNotEquals(usdToEur, Rate(USD, EUR, "0.9235"))
        assertNotEquals(Rate(USD, EUR, 1, 2), Rate(USD, EUR, 1, 3))
        assertNotEquals<Any>(usdToEur, "1 USD = 4617/5000 EUR")

        val otherCurrencies: List<Rate<*, *>> =
            listOf(
                Rate(USD, GBP, "0.9234"),
                Rate(GBP, EUR, "0.9234"),
                Rate(UnitPriceUsd, EUR, "0.9234"),
            )
        for (other in otherCurrencies) assertNotEquals(other, usdToEur)
    }

    @Test
    fun inverseOfTheInverseIsTheRate() {
        assertLaw({ nextRate(USD, EUR) }) { rate -> assertEquals(rate, rate.inverse().inverse()) }
    }

    @Test
    fun rateComposedWithItsInverseIsTheIdentityRate() {
        assertLaw({ nextRate(USD, EUR) }) { rate ->
            assertEquals(Rate(USD, USD, 1, 1), rate * rate.inverse())
            assertEquals(Rate(EUR, EUR, 1, 1), rate.inverse() * rate)
        }
    }

    @Test
    fun inverseOfCompositionIsTheReversedCompositionOfTheInverses() {
        // The square of the limit fits in a Long
        val limit = 3_000_000_000

        assertLaw({ nextRate(USD, EUR, limit) to nextRate(EUR, JPY, limit) }) { (first, second) ->
            assertEquals((first * second).inverse(), second.inverse() * first.inverse())
        }
    }
}
