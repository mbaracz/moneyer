package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ConversionTest {
    private val usdToEur = Rate(USD, EUR, "0.9234")
    private val eurToJpy = Rate(EUR, JPY, "162.5")

    @Test
    fun convertsToTheTargetOfTheRate() {
        val euros: Money<EUR> = USD(100).convert(usdToEur, Rounding.Unnecessary)

        assertEquals(EUR.ofMinorUnits(9234), euros)
        assertEquals(EUR(0), USD(0).convert(usdToEur, Rounding.Up))
    }

    @Test
    fun fromTwoFractionDigitsToNone() {
        // 10.50 * 150.25 is 1577.625
        val rate = Rate(USD, JPY, "150.25")
        val price = USD.ofMinorUnits(1050)

        assertEquals(JPY(1577), price.convert(rate, Rounding.Down))
        assertEquals(JPY(1578), price.convert(rate, Rounding.HalfUp))
        assertEquals(JPY(-1577), (-price).convert(rate, Rounding.Ceiling))
        assertEquals(JPY(-1578), (-price).convert(rate, Rounding.Floor))
    }

    @Test
    fun fromNoFractionDigitsToEight() {
        // 1001 * 0.0000000625 is 0.0000625625
        val rate = Rate(JPY, Bitcoin, "0.0000000625")

        assertEquals(Bitcoin.ofMinorUnits(6250), JPY(1000).convert(rate, Rounding.Unnecessary))
        assertEquals(Bitcoin.ofMinorUnits(6256), JPY(1001).convert(rate, Rounding.HalfEven))
        assertEquals(Bitcoin.ofMinorUnits(6257), JPY(1001).convert(rate, Rounding.Up))
    }

    @Test
    fun fromThreeFractionDigitsToTwo() {
        // 1.234 * 2.65 is 3.2701
        val rate = Rate(BHD, USD, "2.65")
        val price = BHD.ofMinorUnits(1234)

        assertEquals(USD.ofMinorUnits(327), price.convert(rate, Rounding.HalfUp))
        assertEquals(USD.ofMinorUnits(328), price.convert(rate, Rounding.Ceiling))
    }

    @Test
    fun tieIsTieOnlyIfNothingIsLeftBelowIt() {
        // Half a yen, and then a third of a sen more
        val half = Rate(USD, JPY, 1, 2)
        val more = Rate(USD, JPY, 151, 300)

        assertEquals(JPY(0), USD(1).convert(half, Rounding.HalfDown))
        assertEquals(JPY(0), USD(1).convert(half, Rounding.HalfEven))
        assertEquals(JPY(1), USD(1).convert(half, Rounding.HalfUp))
        assertEquals(JPY(1), USD(1).convert(more, Rounding.HalfDown))
        assertEquals(JPY(1), USD(1).convert(more, Rounding.HalfEven))
    }

    @Test
    fun unitPricesBecomeLedgerAmountsOnlyWithoutLoss() {
        val sameWorth = Rate(UnitPriceUsd, USD, 1, 1)
        val exact = UnitPriceUsd.ofMinorUnits(105_000)
        val finer = UnitPriceUsd.ofMinorUnits(105_050)

        assertEquals(USD.ofMinorUnits(1050), exact.convert(sameWorth, Rounding.Unnecessary))
        assertEquals(
            exact,
            USD.ofMinorUnits(1050).convert(sameWorth.inverse(), Rounding.Unnecessary),
        )

        val error =
            assertFailsWith<ArithmeticException> { finer.convert(sameWorth, Rounding.Unnecessary) }
        assertEquals(
            "10.5050 USD at 1 USD = 1 USD in minor units is not a whole number",
            error.message,
        )
    }

    @Test
    fun composedRateRoundsOnceAndTwoStepsRoundTwice() {
        val price = USD.ofMinorUnits(101)

        // 1.01 * 0.9234 * 162.5 is 151.553025
        assertEquals(JPY(152), price.convert(usdToEur * eurToJpy, Rounding.HalfUp))
        // 1.01 * 0.9234 rounds to 0.93, and 0.93 * 162.5 is 151.125
        assertEquals(
            JPY(151),
            price.convert(usdToEur, Rounding.HalfUp).convert(eurToJpy, Rounding.HalfUp),
        )
    }

    @Test
    fun largeSecondRateMultipliesTheErrorOfTheFirstRounding() {
        val eurToIdr = Rate(EUR, IDR, 17_000, 1)

        // 10 * 0.9234 * 17000 is 156978
        assertEquals(IDR(156_978), USD(10).convert(usdToEur * eurToIdr, Rounding.HalfUp))
        // 9.234 euros round to 9.23, and the 0.004 that is lost is worth 68 rupiah
        assertEquals(
            IDR(156_910),
            USD(10).convert(usdToEur, Rounding.HalfUp).convert(eurToIdr, Rounding.HalfUp),
        )
    }

    @Test
    fun throwsOnlyIfTheResultDoesNotFit() {
        // The denominator in minor units, 5000 * 10^16, does not fit in a Long
        assertEquals(
            USD.ofMinorUnits(250_012),
            Wei(1).convert(Rate(Wei, USD, "2500.1234"), Rounding.HalfUp),
        )

        val largest = UnitPriceUsd.ofMinorUnits(Long.MAX_VALUE)
        val identity = Rate(UnitPriceUsd, UnitPriceUsd, 1, 1)
        assertEquals(largest, largest.convert(identity, Rounding.Unnecessary))

        val smallest = UnitPriceUsd.ofMinorUnits(Long.MIN_VALUE)
        assertEquals(smallest, smallest.convert(identity, Rounding.Unnecessary))

        assertEquals(
            Wei.ofMinorUnits(9_000_000_000_000_000_000),
            JPY(9).convert(Rate(JPY, Wei, 1, 1), Rounding.Unnecessary),
        )

        val error =
            assertFailsWith<ArithmeticException> {
                JPY(10).convert(Rate(JPY, Wei, 1, 1), Rounding.Down)
            }
        assertEquals("10 JPY at 1 JPY = 1 ETH in minor units does not fit in a Long", error.message)
        assertFailsWith<ArithmeticException> {
            largest.convert(Rate(UnitPriceUsd, JPY, Long.MAX_VALUE, 1), Rounding.Down)
        }
        assertFailsWith<ArithmeticException> {
            largest.convert(Rate(UnitPriceUsd, Wei, Long.MAX_VALUE, 1), Rounding.Down)
        }
    }

    @Test
    fun rateFromUnequalCurrencyOfTheSameTypeThrows() {
        class Token(code: String) : Currency<Token>(code, 0)

        val rate = Rate(Token("A"), EUR, 1, 2)
        assertEquals(EUR(1), Token("A")(2).convert(rate, Rounding.Unnecessary))

        val error =
            assertFailsWith<IllegalArgumentException> {
                Token("B")(2).convert(rate, Rounding.Unnecessary)
            }
        assertEquals(
            "Expected a rate from B with 0 fraction digits, found one from A with 0 fraction digits",
            error.message,
        )
    }

    @Test
    fun conversionThroughComposedRateIsTheExactResultRoundedOnce() {
        // 100 * limit * limit fits in a Long
        val limit = 300_000_000L

        assertLaw({ nextWideLong(limit) to List(4) { nextPositive(limit) } }) { (minorUnits, parts)
            ->
            val (n1, d1, n2, d2) = parts
            val composed = Rate(USD, EUR, n1, d1) * Rate(EUR, JPY, n2, d2)

            for (rounding in Rounding.entries) {
                assertEquals(
                    orNull {
                        JPY.ofMinorUnits(minorUnits).multiply(n1 * n2, 100 * d1 * d2, rounding)
                    },
                    orNull { USD.ofMinorUnits(minorUnits).convert(composed, rounding) },
                    "$rounding",
                )
            }
        }
    }

    private fun <T> orNull(operation: () -> T): T? =
        try {
            operation()
        } catch (_: ArithmeticException) {
            null
        }
}
