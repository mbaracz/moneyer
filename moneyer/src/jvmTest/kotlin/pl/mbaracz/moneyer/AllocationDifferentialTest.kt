package pl.mbaracz.moneyer

import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals

// 1 million cases in total
private const val SEEDS = 8
private const val CASES_PER_SEED = 125_000

class AllocationDifferentialTest {
    @Test
    fun allocationMatchesBigInteger() {
        (1..SEEDS).toList().parallelStream().forEach { seed ->
            assertLaw({ nextWideLong() to nextWeights() }, CASES_PER_SEED, seed) {
                (minorUnits, weights) ->
                assertEquals(
                    allocateBigInteger(minorUnits, weights).map { USD.ofMinorUnits(it) },
                    USD.ofMinorUnits(minorUnits).allocate(weights),
                )
            }
        }
    }

    // Hands out the leftover units one at a time, each to the first of the largest lost fractions
    private fun allocateBigInteger(minorUnits: Long, weights: List<Long>): List<Long> {
        val amount = BigInteger.valueOf(minorUnits)
        val total = weights.sumOf { BigInteger.valueOf(it) }
        val divisions = weights.map {
            (amount.abs() * BigInteger.valueOf(it)).divideAndRemainder(total)
        }
        val shares = divisions.map { it[0] }.toMutableList()
        val lost = divisions.map { it[1] }.toMutableList()

        while (shares.sumOf { it } < amount.abs()) {
            val winner = lost.indexOf(lost.max())

            shares[winner]++
            lost[winner] = -BigInteger.ONE
        }

        return shares.map { (it * amount.signum().toBigInteger()).longValueExact() }
    }
}
