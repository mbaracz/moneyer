package pl.mbaracz.moneyer

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals

// 1 million cases in total, each checked in every mode
private const val SEEDS = 8
private const val CASES_PER_SEED = 125_000

class FractionDifferentialTest {
    @Test
    fun roundingModesMatchTheJdkOneToOne() {
        assertEquals(RoundingMode.entries.toSet(), javaModes.values.toSet())
    }

    @Test
    fun multiplicationByFractionMatchesBigDecimal() {
        (1..SEEDS).toList().parallelStream().forEach { seed -> assertMatchesBigDecimal(seed) }
    }

    private fun assertMatchesBigDecimal(seed: Int) {
        assertLaw({ List(3) { nextWideLong() } }, CASES_PER_SEED, seed) { (minorUnits, numerator, d)
            ->
            val denominator = if (d == 0L) 1 else d
            val product = BigDecimal(minorUnits) * BigDecimal(numerator)
            val divisor = BigDecimal(denominator)
            val money = USD.ofMinorUnits(minorUnits)
            val isExact = product.remainder(divisor).signum() == 0

            for ((rounding, javaMode) in javaModes) {
                val expected =
                    if (javaMode == RoundingMode.UNNECESSARY && !isExact) null
                    else product.divide(divisor, 0, javaMode).toLongOrNull()

                val actual =
                    try {
                        money.multiply(numerator, denominator, rounding)
                    } catch (_: ArithmeticException) {
                        null
                    }

                assertEquals(expected?.let { USD.ofMinorUnits(it) }, actual, "$rounding")
            }
        }
    }
}
