package pl.mbaracz.moneyer

import kotlinx.serialization.Serializable

private const val DECIMAL_BASE = 10

/**
 * An immutable amount in exactly one currency, held as a whole number of minor units.
 *
 * Money is created through a currency, as in `USD(10)` or `USD.ofMinorUnits(1000)`. The minor units
 * are a [Long], and an operation whose result does not fit throws an [ArithmeticException].
 *
 * Two amounts are equal when their currencies and their minor units are equal. Comparing amounts of
 * different currencies with `==` compiles, and the result is `false`.
 *
 * Amounts of one currency are ordered by their minor units. Ordering amounts of different
 * currencies does not compile, or throws where the compiler cannot see the mix, as in `sortedBy {
 * it }` and `compareValues`.
 *
 * `Money<*>` is untyped money, whose currency is known only when the program runs. An operation on
 * one untyped amount keeps its currency. For two untyped amounts `a + b`, `a - b` and `a < b` do
 * not compile.
 *
 * [asOrNull] narrows an untyped amount to typed money.
 *
 * @property minorUnits the amount as a count of minor units, so 1050 for 10.50 dollars and 1050 for
 *   1050 yen. [ofMinorUnits] on the [currency] gives the money back.
 * @property currency the currency of the amount, a `Currency<*>` for untyped money
 */
@Serializable(with = MoneySerializer::class)
public class Money<C : Currency<C>>
internal constructor(
    public val minorUnits: Long,
    public val currency: C,
) : Comparable<Money<C>> {
    /**
     * The amount without its sign.
     *
     * @throws ArithmeticException if the result does not fit, which happens only for
     *   [Long.MIN_VALUE] minor units
     */
    public val absoluteValue: Money<C>
        get() = if (isNegative()) -this else this

    /**
     * Returns the sum of two amounts of one currency.
     *
     * Adding another currency does not compile.
     *
     * @throws ArithmeticException if the sum does not fit
     * @throws IllegalArgumentException if the currencies share a type and are not equal
     * @sample pl.mbaracz.moneyer.MoneySamples.plus
     */
    public operator fun plus(other: Money<C>): Money<C> {
        requireCurrencyOf(other)
        return Money(addExact(minorUnits, other.minorUnits), currency)
    }

    /**
     * Returns the difference of two amounts of one currency.
     *
     * Subtracting another currency does not compile.
     *
     * @throws ArithmeticException if the difference does not fit
     * @throws IllegalArgumentException if the currencies share a type and are not equal
     * @sample pl.mbaracz.moneyer.MoneySamples.minus
     */
    public operator fun minus(other: Money<C>): Money<C> {
        requireCurrencyOf(other)
        return Money(subtractExact(minorUnits, other.minorUnits), currency)
    }

    /**
     * Returns the amount with the opposite sign.
     *
     * @throws ArithmeticException if the result does not fit, which happens only for
     *   [Long.MIN_VALUE] minor units
     */
    public operator fun unaryMinus(): Money<C> = Money(subtractExact(0, minorUnits), currency)

    /**
     * Returns the amount multiplied by a whole number.
     *
     * @throws ArithmeticException if the product does not fit
     * @sample pl.mbaracz.moneyer.MoneySamples.times
     */
    public operator fun times(factor: Int): Money<C> = times(factor.toLong())

    /**
     * Returns the amount multiplied by a whole number.
     *
     * @throws ArithmeticException if the product does not fit
     * @sample pl.mbaracz.moneyer.MoneySamples.times
     */
    public operator fun times(factor: Long): Money<C> =
        Money(multiplyExact(minorUnits, factor), currency)

    /**
     * Returns the amount multiplied by the fraction [numerator] / [denominator], so
     * `net.multiply(23, 100, Rounding.HalfUp)` is 23% of `net` and `multiply(1, 3, rounding)` is a
     * third.
     *
     * The result is computed exactly and rounded once, to a whole number of minor units.
     *
     * Either part of the fraction can be negative.
     *
     * @throws ArithmeticException if the rounded result does not fit, or if [rounding] is
     *   [Rounding.Unnecessary] and the result is not exact
     * @throws IllegalArgumentException if [denominator] is zero
     * @sample pl.mbaracz.moneyer.MoneySamples.multiplyByFraction
     */
    public fun multiply(numerator: Long, denominator: Long, rounding: Rounding): Money<C> =
        Money(multiplyByFraction(minorUnits, numerator, denominator, rounding), currency)

    /**
     * Returns the amount multiplied by a decimal string, so `net.multiply("0.0825", rounding)` is
     * 8.25% of `net`.
     *
     * The string is an optional minus sign, digits, and optionally a point followed by digits, of
     * any length.
     *
     * The result is computed exactly and rounded once, to a whole number of minor units.
     *
     * @throws IllegalArgumentException if [factor] is malformed
     * @throws ArithmeticException if the rounded result does not fit, or if [rounding] is
     *   [Rounding.Unnecessary] and the result is not exact
     * @sample pl.mbaracz.moneyer.MoneySamples.multiplyByDecimal
     */
    public fun multiply(factor: String, rounding: Rounding): Money<C> =
        Money(multiplyByDecimal(minorUnits, factor, rounding) { "$minorUnits * $factor" }, currency)

    /**
     * Returns the worth of the amount in the target currency of [rate], so
     * `USD(100).convert(Rate(USD, EUR, "0.9234"), rounding)` is 92.34 euros.
     *
     * Converting with a rate from another currency, or converting untyped money, does not compile.
     *
     * The result is computed exactly and rounded once, to a whole number of minor units of the
     * target.
     *
     * Converting in two steps rounds twice, and the second rate multiplies what the first rounding
     * lost, so the result can be many minor units away from that of the composed rate.
     *
     * @throws ArithmeticException if the rounded result does not fit, or if [rounding] is
     *   [Rounding.Unnecessary] and the result is not exact
     * @throws IllegalArgumentException if the currency of the amount and the source of [rate] share
     *   a type and are not equal
     * @sample pl.mbaracz.moneyer.MoneySamples.convert
     */
    public fun <T : Currency<T>> convert(rate: Rate<C, T>, rounding: Rounding): Money<T> =
        rate.convert(minorUnits, currency, rounding)

    /**
     * Splits the amount in proportion to [weights], into shares that add up to it exactly.
     *
     * Every share starts as its exact proportion rounded toward zero. The minor units that are left
     * go one each to the shares that lost the largest fraction, and on a tie the earlier share
     * wins.
     *
     * A negative amount gives the shares of the positive one with the opposite sign, and a zero
     * weight gives zero.
     *
     * | Amount  | Weights | Shares                 |
     * |---------|---------|------------------------|
     * | 100.00  | 1, 1, 1 | 33.34, 33.33, 33.33    |
     * | -100.00 | 1, 1, 1 | -33.34, -33.33, -33.33 |
     * | 0.05    | 3, 7    | 0.02, 0.03 (a tie)     |
     * | 0.10    | 1, 2    | 0.03, 0.07             |
     *
     * @return one share for each weight, in the order of [weights]
     * @throws IllegalArgumentException if [weights] is empty, has a negative weight or has only
     *   zeros
     * @throws ArithmeticException if the sum of [weights] does not fit in a [Long]
     * @sample pl.mbaracz.moneyer.MoneySamples.allocate
     */
    public fun allocate(weights: List<Long>): List<Money<C>> =
        allocateByWeights(minorUnits, weights.toLongArray()).map { Money(it, currency) }

    /**
     * Compares two amounts of one currency by their minor units.
     *
     * @throws IllegalArgumentException if the currencies are not equal
     * @sample pl.mbaracz.moneyer.MoneySamples.compare
     */
    override fun compareTo(other: Money<C>): Int {
        requireCurrencyOf(other)
        return minorUnits.compareTo(other.minorUnits)
    }

    /**
     * Returns the amount as typed money in [currency], or `null` if it is in a different currency.
     *
     * Currencies with one code and different fraction digits are different.
     *
     * @sample pl.mbaracz.moneyer.MoneySamples.asOrNull
     */
    public fun <T : Currency<T>> asOrNull(currency: T): Money<T>? =
        if (this.currency == currency) Money(minorUnits, currency) else null

    /** Returns `true` if the amount is zero. */
    public fun isZero(): Boolean = minorUnits == 0L

    /** Returns `true` if the amount is greater than zero. */
    public fun isPositive(): Boolean = minorUnits > 0

    /** Returns `true` if the amount is less than zero. */
    public fun isNegative(): Boolean = minorUnits < 0

    // Two currencies share a type when they are instances of one class, or when one of them names
    // the other as its type argument. A comparison can also mix types, as in sortedBy { it }
    private fun requireCurrencyOf(other: Money<C>) {
        require(currency == other.currency) {
            "Expected money in $currency with ${currency.fractionDigits} fraction digits, " +
                "found ${other.currency} with ${other.currency.fractionDigits} fraction digits"
        }
    }

    internal fun toDecimalString(): String {
        val digits =
            minorUnits.toString().removePrefix("-").padStart(currency.fractionDigits + 1, '0')
        val sign = if (minorUnits < 0) "-" else ""
        val major = digits.dropLast(currency.fractionDigits)
        val minor = digits.takeLast(currency.fractionDigits)

        return if (minor.isEmpty()) "$sign$major" else "$sign$major.$minor"
    }

    /** Returns `true` if [other] is money with an equal currency and equal minor units. */
    override fun equals(other: Any?): Boolean =
        other is Money<*> && minorUnits == other.minorUnits && currency == other.currency

    /** Returns a hash code consistent with [equals]. */
    override fun hashCode(): Int = 31 * minorUnits.hashCode() + currency.hashCode()

    /**
     * Returns the decimal amount with exactly the fraction digits of the currency, a space and the
     * currency code, as in `-10.00 USD`.
     */
    override fun toString(): String = "${toDecimalString()} $currency"
}

/**
 * Creates money from whole major units, so `USD(10)` is ten dollars.
 *
 * @throws ArithmeticException if the amount does not fit
 * @sample pl.mbaracz.moneyer.MoneySamples.wholeUnits
 */
public operator fun <C : Currency<C>> C.invoke(majorUnits: Int): Money<C> =
    invoke(majorUnits.toLong())

/**
 * Creates money from whole major units, so `USD(10L)` is ten dollars.
 *
 * @throws ArithmeticException if the amount does not fit
 * @sample pl.mbaracz.moneyer.MoneySamples.wholeUnits
 */
public operator fun <C : Currency<C>> C.invoke(majorUnits: Long): Money<C> =
    Money(multiplyExact(majorUnits, minorUnitsPerMajor()), this)

/**
 * Creates money from a count of minor units, so `USD.ofMinorUnits(1050)` is 10.50 dollars.
 *
 * For a currency of unknown type, such as one found in a [CurrencySet], the money is untyped.
 *
 * @sample pl.mbaracz.moneyer.MoneySamples.minorUnits
 */
// Declared on Currency<C>, because an extension on C does not apply to Currency<*>
public fun <C : Currency<C>> Currency<C>.ofMinorUnits(minorUnits: Long): Money<C> {
    // Holds for a currency that names itself as the type argument.
    // The compiler does not enforce that, and an operation with money in the named currency throws
    @Suppress("UNCHECKED_CAST")
    return Money(minorUnits, this as C)
}

/**
 * Creates money from a decimal string, so `USD.parse("10.50", Rounding.Unnecessary)` is 10.50
 * dollars.
 *
 * The string is an optional minus sign, digits, and optionally a point followed by digits. It can
 * have more or fewer digits after the point than the currency has.
 *
 * The value is rounded once, to a whole number of minor units, and [Rounding.Unnecessary] accepts
 * `10.0000` for USD and throws for `10.0050`.
 *
 * For a currency of unknown type, such as one found in a [CurrencySet], the money is untyped.
 *
 * @throws IllegalArgumentException if [amount] is malformed
 * @throws ArithmeticException if the rounded amount does not fit, or if [rounding] is
 *   [Rounding.Unnecessary] and the amount is not a whole number of minor units
 * @sample pl.mbaracz.moneyer.MoneySamples.parse
 */
public fun <C : Currency<C>> Currency<C>.parse(amount: String, rounding: Rounding): Money<C> =
    ofMinorUnits(
        multiplyByDecimal(minorUnitsPerMajor(), amount, rounding) {
            "$amount $code in minor units"
        },
    )

/**
 * Creates money from a decimal string as [parse] does, or returns `null` for every input that
 * [parse] rejects.
 *
 * @sample pl.mbaracz.moneyer.MoneySamples.parseOrNull
 */
public fun <C : Currency<C>> Currency<C>.parseOrNull(
    amount: String,
    rounding: Rounding,
): Money<C>? =
    try {
        parse(amount, rounding)
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: ArithmeticException) {
        null
    }

internal fun Currency<*>.minorUnitsPerMajor(): Long {
    var minorUnits = 1L
    repeat(fractionDigits) { minorUnits *= DECIMAL_BASE }
    return minorUnits
}

/**
 * Returns the total of the amounts, or zero in [currency] if there are none.
 *
 * Summing a mixed collection, or summing with another currency, does not compile.
 *
 * @throws ArithmeticException if a running total does not fit, even if the final total would
 * @throws IllegalArgumentException if an amount has a currency that shares a type with [currency]
 *   and is not equal to it
 * @sample pl.mbaracz.moneyer.MoneySamples.sum
 */
public fun <C : Currency<C>> Iterable<Money<C>>.sum(currency: C): Money<C> =
    fold(currency(0)) { total, money -> total + money }
