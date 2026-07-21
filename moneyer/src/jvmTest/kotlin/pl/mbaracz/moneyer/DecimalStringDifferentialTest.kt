package pl.mbaracz.moneyer

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

// 1 million cases per test, each checked in every mode
private const val SEEDS = 8
private const val CASES_PER_SEED = 125_000
private const val MAX_EXTRA_DIGITS = 4
private const val MAX_SCALE = 24

class DecimalStringDifferentialTest {
    private val currencies = listOf(Points, USD, UnitPriceUsd, Bitcoin, Wei)

    @Test
    fun creationFromDecimalMatchesBigDecimal() {
        (1..SEEDS).toList().parallelStream().forEach { seed ->
            assertLaw({ currencies.random(this) to nextDecimal() }, CASES_PER_SEED, seed) {
                (currency, decimal) ->
                for ((rounding, javaMode) in javaModes) {
                    val expected =
                        decimal
                            .setScaleOrNull(currency.fractionDigits, javaMode)
                            ?.movePointRight(currency.fractionDigits)
                            ?.toLongOrNull()
                            ?.let { currency.ofMinorUnits(it) }

                    val fromString = currency.parseOrNull(decimal.toPlainString(), rounding)

                    val fromBigDecimal =
                        try {
                            currency.ofBigDecimal(decimal, rounding)
                        } catch (_: ArithmeticException) {
                            null
                        }

                    assertEquals(expected, fromString, "$rounding")
                    assertEquals(expected, fromBigDecimal, "$rounding")
                }
            }
        }
    }

    @Test
    fun multiplicationByDecimalStringMatchesBigDecimal() {
        (1..SEEDS).toList().parallelStream().forEach { seed ->
            assertLaw({ nextWideLong() to nextDecimal() }, CASES_PER_SEED, seed) {
                (minorUnits, decimal) ->
                val product = BigDecimal(minorUnits) * decimal

                for ((rounding, javaMode) in javaModes) {
                    val expected = product.setScaleOrNull(0, javaMode)?.toLongOrNull()

                    val actual =
                        try {
                            USD.ofMinorUnits(minorUnits).multiply(decimal.toPlainString(), rounding)
                        } catch (_: ArithmeticException) {
                            null
                        }

                    assertEquals(expected?.let { USD.ofMinorUnits(it) }, actual, "$rounding")
                }
            }
        }
    }

    // The extra digits put values between and beyond the numbers that fit in a Long
    private fun Random.nextDecimal(): BigDecimal {
        val digits =
            nextWideLong().toString() +
                "0123456789".random(this).toString().repeat(nextInt(MAX_EXTRA_DIGITS))

        return BigDecimal(digits.toBigInteger(), nextInt(MAX_SCALE))
    }

    private fun BigDecimal.setScaleOrNull(scale: Int, mode: RoundingMode): BigDecimal? =
        try {
            setScale(scale, mode)
        } catch (_: ArithmeticException) {
            null
        }
}
