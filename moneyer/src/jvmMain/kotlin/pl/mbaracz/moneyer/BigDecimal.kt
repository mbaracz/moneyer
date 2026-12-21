package pl.mbaracz.moneyer

import java.math.BigDecimal

// Beyond 10^19 no amount fits in a Long, and below 10^-19 an amount is less than half of the
// smallest minor unit
private const val MAX_EXPONENT = 19

/**
 * Returns the amount in major units, with the fraction digits of the currency as the scale, so
 * `USD(10).toBigDecimal()` is `10.00`.
 *
 * @sample pl.mbaracz.moneyer.BigDecimalSamples.toBigDecimal
 */
public fun Money<*>.toBigDecimal(): BigDecimal = BigDecimal(toDecimalString())

/**
 * Creates money from a [BigDecimal] in major units, so `10.50` in USD is 10.50 dollars.
 *
 * The scale of [amount] can differ from the fraction digits of the currency. The value is rounded
 * once, to a whole number of minor units, and [Rounding.Unnecessary] accepts `10.0000` for USD and
 * throws for `10.0050`.
 *
 * For a currency of unknown type, such as one found in a [CurrencySet], the money is untyped.
 *
 * @throws ArithmeticException if the rounded amount does not fit, or if [rounding] is
 *   [Rounding.Unnecessary] and the amount is not a whole number of minor units
 * @sample pl.mbaracz.moneyer.BigDecimalSamples.ofBigDecimal
 */
public fun <C : Currency<C>> Currency<C>.ofBigDecimal(
    amount: BigDecimal,
    rounding: Rounding,
): Money<C> {
    val exponent = amount.precision().toLong() - amount.scale()

    // Written out in full, 1E+1000000000 would take a gigabyte.
    // A power of ten of the same sign beyond the limit gives the same result, and zero stays zero
    val writable =
        when {
            exponent > MAX_EXPONENT -> BigDecimal.valueOf(amount.signum().toLong(), -MAX_EXPONENT)
            exponent < -MAX_EXPONENT -> BigDecimal.valueOf(amount.signum().toLong(), MAX_EXPONENT)
            else -> amount
        }

    return ofMinorUnits(
        multiplyByDecimal(minorUnitsPerMajor(), writable.toPlainString(), rounding) {
            "$amount $code in minor units"
        },
    )
}
