package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FractionTest {
    private val largest = USD.ofMinorUnits(Long.MAX_VALUE)
    private val smallest = USD.ofMinorUnits(Long.MIN_VALUE)

    // The amounts and the results are those of the table in the documentation of
    // java.math.RoundingMode, with the amounts in tenths
    private val tenths = listOf(55, 25, 16, 11, 10, -10, -11, -16, -25, -55)

    private fun assertRoundsTenths(rounding: Rounding, vararg expected: Int) {
        assertEquals(
            expected.map { Points(it) },
            tenths.map { Points(it).multiply(1, 10, rounding) },
        )
    }

    @Test
    fun upRoundsAwayFromZero() {
        assertRoundsTenths(Rounding.Up, 6, 3, 2, 2, 1, -1, -2, -2, -3, -6)
    }

    @Test
    fun downRoundsTowardZero() {
        assertRoundsTenths(Rounding.Down, 5, 2, 1, 1, 1, -1, -1, -1, -2, -5)
    }

    @Test
    fun ceilingRoundsTowardPositiveInfinity() {
        assertRoundsTenths(Rounding.Ceiling, 6, 3, 2, 2, 1, -1, -1, -1, -2, -5)
    }

    @Test
    fun floorRoundsTowardNegativeInfinity() {
        assertRoundsTenths(Rounding.Floor, 5, 2, 1, 1, 1, -1, -2, -2, -3, -6)
    }

    @Test
    fun halfUpRoundsTieAwayFromZero() {
        assertRoundsTenths(Rounding.HalfUp, 6, 3, 2, 1, 1, -1, -1, -2, -3, -6)
    }

    @Test
    fun halfDownRoundsTieTowardZero() {
        assertRoundsTenths(Rounding.HalfDown, 5, 2, 2, 1, 1, -1, -1, -2, -2, -5)
    }

    @Test
    fun halfEvenRoundsTieToTheEvenNeighbour() {
        assertRoundsTenths(Rounding.HalfEven, 6, 2, 2, 1, 1, -1, -1, -2, -2, -6)
    }

    @Test
    fun unnecessaryAcceptsOnlyExactResult() {
        for (amount in tenths) {
            if (amount % 10 == 0) {
                assertEquals(
                    Points(amount / 10),
                    Points(amount).multiply(1, 10, Rounding.Unnecessary),
                )
            } else {
                assertFailsWith<ArithmeticException> {
                    Points(amount).multiply(1, 10, Rounding.Unnecessary)
                }
            }
        }

        val error =
            assertFailsWith<ArithmeticException> {
                USD(100).multiply(1, 3, Rounding.Unnecessary)
            }

        assertEquals("10000 * 1 / 3 is not a whole number", error.message)
    }

    @Test
    fun multipliesByFraction() {
        assertEquals(USD(23), USD(100).multiply(23, 100, Rounding.Unnecessary))
        assertEquals(
            USD.ofMinorUnits(230),
            USD.ofMinorUnits(999).multiply(23, 100, Rounding.HalfUp),
        )
        assertEquals(USD.ofMinorUnits(3333), USD(100).multiply(1, 3, Rounding.HalfEven))
        assertEquals(USD(0), USD(100).multiply(0, 3, Rounding.Up))
    }

    @Test
    fun signsOfTheFractionCount() {
        assertEquals(USD.ofMinorUnits(-3334), USD(100).multiply(-1, 3, Rounding.Floor))
        assertEquals(USD.ofMinorUnits(-3334), USD(100).multiply(1, -3, Rounding.Floor))
        assertEquals(USD.ofMinorUnits(3333), USD(100).multiply(-1, -3, Rounding.Floor))
    }

    @Test
    fun zeroDenominatorThrows() {
        assertFailsWith<IllegalArgumentException> { USD(1).multiply(1, 0, Rounding.Down) }
        assertFailsWith<IllegalArgumentException> { USD(0).multiply(0, 0, Rounding.Down) }
    }

    @Test
    fun roundsOnBothSidesOfTheLargestLongProduct() {
        // The product is 2^63 - 1, and a third of it ends in .33
        assertEquals(
            USD.ofMinorUnits(3_074_457_345_618_258_602),
            largest.multiply(1, 3, Rounding.HalfUp),
        )
        // The product is 2^63, and a third of it ends in .67
        assertEquals(
            USD.ofMinorUnits(3_074_457_345_618_258_603),
            USD.ofMinorUnits(1L shl 62).multiply(2, 3, Rounding.HalfUp),
        )
        assertEquals(
            USD.ofMinorUnits(-3_074_457_345_618_258_603),
            smallest.multiply(1, 3, Rounding.HalfUp),
        )
    }

    @Test
    fun productBeyondLongIsExact() {
        assertEquals(
            largest,
            largest.multiply(Long.MAX_VALUE, Long.MAX_VALUE, Rounding.Unnecessary),
        )
        assertEquals(
            smallest,
            smallest.multiply(Long.MIN_VALUE, Long.MIN_VALUE, Rounding.Unnecessary),
        )
        // (2^63 - 1)^2 / 2^63 is 2^63 - 2 + 1 / 2^63
        assertEquals(
            USD.ofMinorUnits(-9_223_372_036_854_775_806),
            largest.multiply(Long.MAX_VALUE, Long.MIN_VALUE, Rounding.HalfUp),
        )
        assertFailsWith<ArithmeticException> {
            largest.multiply(Long.MAX_VALUE, Long.MIN_VALUE, Rounding.Unnecessary)
        }
    }

    @Test
    fun resultOutOfRangeThrows() {
        val error = assertFailsWith<ArithmeticException> { largest.multiply(3, 2, Rounding.Down) }
        assertEquals("9223372036854775807 * 3 / 2 does not fit in a Long", error.message)
        assertFailsWith<ArithmeticException> { smallest.multiply(1, -1, Rounding.Down) }
        assertFailsWith<ArithmeticException> {
            largest.multiply(Long.MAX_VALUE, 1, Rounding.Down)
        }
    }

    @Test
    fun roundingAloneCanLeaveTheRange() {
        // The exact result is 2^63 - 1/2
        val amount = USD.ofMinorUnits(6_148_914_691_236_517_205)
        assertEquals(largest, amount.multiply(3, 2, Rounding.Down))
        assertFailsWith<ArithmeticException> { amount.multiply(3, 2, Rounding.Up) }
        assertEquals(smallest, amount.multiply(-3, 2, Rounding.Up))

        // The exact result is -2^63 - 1/2
        val negative = USD.ofMinorUnits(-67_280_421_310_721)
        assertEquals(smallest, negative.multiply(274_177, 2, Rounding.Down))
        assertFailsWith<ArithmeticException> { negative.multiply(274_177, 2, Rounding.Floor) }
    }

    @Test
    fun fractionEqualToOneKeepsTheAmount() {
        assertLaw({ nextWideLong() to nextWideLong() }) { (minorUnits, n) ->
            val money = USD.ofMinorUnits(minorUnits)
            val denominator = if (n == 0L) 1 else n
            for (rounding in Rounding.entries) {
                assertEquals(money, money.multiply(denominator, denominator, rounding))
            }
        }
    }

    @Test
    fun untypedMoneyKeepsItsCurrency() {
        val money: Money<*> = UnitPriceUsd.ofMinorUnits(100)

        assertEquals(
            UnitPriceUsd.ofMinorUnits(34),
            money.multiply(1, 3, Rounding.Ceiling),
        )
    }
}
