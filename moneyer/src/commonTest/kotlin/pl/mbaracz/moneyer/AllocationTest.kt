package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AllocationTest {
    private fun usd(vararg minorUnits: Long) = minorUnits.map { USD.ofMinorUnits(it) }

    @Test
    fun leftoverUnitsGoToTheLargestLostFractions() {
        assertEquals(usd(3334, 3333, 3333), USD(100).allocate(listOf(1, 1, 1)))
        assertEquals(usd(-3334, -3333, -3333), USD(-100).allocate(listOf(1, 1, 1)))
        assertEquals(usd(2, 3), USD.ofMinorUnits(5).allocate(listOf(3, 7)))
        assertEquals(usd(3, 7), USD.ofMinorUnits(10).allocate(listOf(1, 2)))
    }

    @Test
    fun invalidWeightsThrow() {
        for (weights in listOf(emptyList(), listOf(0L), listOf(0L, 0L), listOf(2L, -1L))) {
            assertFailsWith<IllegalArgumentException> { USD(1).allocate(weights) }
        }
    }

    @Test
    fun weightsWhoseSumIsOutOfRangeThrow() {
        assertFailsWith<ArithmeticException> { USD(1).allocate(listOf(Long.MAX_VALUE, 1)) }
    }

    @Test
    fun amountsAtTheEndsOfTheRangeAreAllocated() {
        val largest = USD.ofMinorUnits(Long.MAX_VALUE)
        val smallest = USD.ofMinorUnits(Long.MIN_VALUE)

        // The exact shares end in .33 and .67
        assertEquals(
            usd(3_074_457_345_618_258_602, 6_148_914_691_236_517_205),
            largest.allocate(listOf(1, 2)),
        )
        assertEquals(
            usd(
                -3_074_457_345_618_258_603,
                -3_074_457_345_618_258_603,
                -3_074_457_345_618_258_602,
            ),
            smallest.allocate(listOf(1, 1, 1)),
        )
        assertEquals(usd(Long.MIN_VALUE, 0), smallest.allocate(listOf(Long.MAX_VALUE, 0)))
        assertEquals(
            usd(1, Long.MAX_VALUE - 1),
            largest.allocate(listOf(1, Long.MAX_VALUE - 1)),
        )
    }

    @Test
    fun sharesAddUpToTheAmount() {
        assertAllocationLaw { money, weights ->
            assertEquals(money, money.allocate(weights).sum(USD))
        }
    }

    @Test
    fun everyShareIsWithinOneMinorUnitOfItsExactProportion() {
        // Every product is at most 10^12 * 10^6, which fits in a Long
        val amounts = 1_000_000_000_000
        val weightSums = 1_000_000L

        assertLaw({ nextWideLong(amounts) to nextWeights(weightSums) }) { (minorUnits, weights) ->
            val total = weights.sum()
            val shares = USD.ofMinorUnits(minorUnits).allocate(weights)

            assertEquals(weights.size, shares.size)

            for ((share, weight) in shares.zip(weights)) {
                val exactTimesTotal = USD.ofMinorUnits(minorUnits * weight)
                val distance = (share * total - exactTimesTotal).absoluteValue

                assertTrue(distance < USD.ofMinorUnits(total), "$share for the weight $weight")
            }
        }
    }

    @Test
    fun negativeAmountMirrorsThePositiveOne() {
        assertLaw({ nextWideLong(Long.MAX_VALUE) to nextWeights() }) { (minorUnits, weights) ->
            val money = USD.ofMinorUnits(minorUnits)

            assertEquals(money.allocate(weights).map { -it }, (-money).allocate(weights))
        }
    }

    @Test
    fun zeroWeightGetsZero() {
        assertAllocationLaw { money, weights ->
            val shares = money.allocate(listOf(0L) + weights + 0L)

            assertEquals(listOf(USD(0)) + money.allocate(weights) + USD(0), shares)
        }
    }

    @Test
    fun untypedMoneyKeepsItsCurrency() {
        val money: Money<*> = UnitPriceUsd.ofMinorUnits(100)

        val shares: List<Money<*>> = money.allocate(listOf(1, 2))

        assertEquals(
            listOf(UnitPriceUsd.ofMinorUnits(33), UnitPriceUsd.ofMinorUnits(67)),
            shares,
        )
    }

    private fun assertAllocationLaw(law: (Money<USD>, List<Long>) -> Unit) {
        assertLaw({ USD.ofMinorUnits(nextWideLong()) to nextWeights() }) { (money, weights) ->
            law(money, weights)
        }
    }
}
