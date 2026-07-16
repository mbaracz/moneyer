package pl.mbaracz.moneyer

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

// 1 million cases in total, each checked in every mode
private const val SEEDS = 8
private const val CASES_PER_SEED = 125_000
private const val MAX_FRACTION_DIGITS = 18

class ConversionDifferentialTest {
    private class Token(fractionDigits: Int) : Currency<Token>("TKN", fractionDigits)

    private data class Case(
        val sourceDigits: Int,
        val targetDigits: Int,
        val minorUnits: Long,
        val numerator: Long,
        val denominator: Long,
    )

    @Test
    fun conversionMatchesBigDecimal() {
        (1..SEEDS).toList().parallelStream().forEach { seed ->
            assertLaw({ nextCase() }, CASES_PER_SEED, seed) { case ->
                assertMatchesBigDecimal(case)
            }
        }
    }

    private fun Random.nextCase() =
        Case(
            nextInt(MAX_FRACTION_DIGITS + 1),
            nextInt(MAX_FRACTION_DIGITS + 1),
            nextWideLong(),
            nextPositive(),
            nextPositive(),
        )

    private fun assertMatchesBigDecimal(case: Case) {
        val target = Token(case.targetDigits)
        val money = Token(case.sourceDigits).ofMinorUnits(case.minorUnits)
        val rate = Rate(money.currency, target, case.numerator, case.denominator)

        val dividend =
            BigDecimal(case.minorUnits) *
                BigDecimal(case.numerator) *
                BigDecimal.TEN.pow(case.targetDigits)
        val divisor = BigDecimal(case.denominator) * BigDecimal.TEN.pow(case.sourceDigits)
        val isExact = dividend.remainder(divisor).signum() == 0

        for ((rounding, javaMode) in javaModes) {
            val expected =
                if (javaMode == RoundingMode.UNNECESSARY && !isExact) null
                else dividend.divide(divisor, 0, javaMode).toLongOrNull()

            val actual =
                try {
                    money.convert(rate, rounding)
                } catch (_: ArithmeticException) {
                    null
                }

            assertEquals(expected?.let { target.ofMinorUnits(it) }, actual, "$rounding")
        }
    }
}
