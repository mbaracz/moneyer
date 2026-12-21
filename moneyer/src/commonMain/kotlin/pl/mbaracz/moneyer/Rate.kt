package pl.mbaracz.moneyer

/**
 * An immutable rate, the exact worth of one major unit of a source currency [A] in major units of a
 * target currency [B].
 *
 * `Rate(USD, JPY, "150.25")` says that one dollar is worth 150.25 yen. Minor units play no part in
 * it, so the different fraction digits of USD and JPY do not change the number.
 *
 * A rate is a positive fraction of two [Long] values in lowest terms. Two rates are equal when
 * their fractions and their currencies are equal, however they were created.
 */
public class Rate<A : Currency<A>, B : Currency<B>>
/**
 * Creates a rate from a fraction, so `Rate(USD, EUR, 4617, 5000)` says that one dollar is worth
 * 4617/5000 of a euro.
 *
 * @throws IllegalArgumentException if [numerator] or [denominator] is zero or negative
 * @sample pl.mbaracz.moneyer.RateSamples.fromFraction
 */
public constructor(
    private val source: A,
    private val target: B,
    numerator: Long,
    denominator: Long,
) {
    private val numerator: Long
    private val denominator: Long

    init {
        require(numerator > 0 && denominator > 0) {
            "A rate has to be positive, found $numerator/$denominator"
        }

        val divisor = greatestCommonDivisor(numerator, denominator)

        this.numerator = numerator / divisor
        this.denominator = denominator / divisor
    }

    /**
     * Creates a rate from a decimal string, so `Rate(USD, EUR, "0.9234")` says that one dollar is
     * worth 0.9234 euros.
     *
     * The string is digits, and optionally a point followed by digits. Zeros at the end of the
     * digits after the point do not count toward the limits below.
     *
     * @throws IllegalArgumentException if [decimal] is malformed, zero or negative
     * @throws ArithmeticException if [decimal] has more than 18 digits after the point, or if all
     *   its digits, read as one whole number, do not fit in a [Long]
     * @sample pl.mbaracz.moneyer.RateSamples.fromDecimal
     */
    public constructor(
        source: A,
        target: B,
        decimal: String,
    ) : this(source, target, numeratorOf(decimal), denominatorOf(decimal))

    /**
     * Returns the rate from [A] to [C] that has the exact effect of this rate followed by [next].
     *
     * Composing in the wrong order does not compile.
     *
     * Precise rates overflow when composed. This is the share of compositions that threw, measured
     * on 100,000 random rates between 0.1 and 10 for each row. Larger rates overflow with fewer
     * digits.
     *
     * | Digits after the point | Two rates | Three rates |
     * |------------------------|-----------|-------------|
     * | up to 5                | 0%        | 0%          |
     * | 6                      | 0%        | 32.0%       |
     * | 7                      | 0%        | 95.7%       |
     * | 8                      | 0%        | 100%        |
     * | 9                      | 23.8%     | 100%        |
     * | 10                     | 89.4%     | 100%        |
     *
     * @throws ArithmeticException if the numerator or the denominator of the result, in lowest
     *   terms, does not fit in a [Long]
     * @throws IllegalArgumentException if the target of this rate and the source of [next] share a
     *   type and are not equal
     * @sample pl.mbaracz.moneyer.RateSamples.compose
     */
    public operator fun <C : Currency<C>> times(next: Rate<B, C>): Rate<A, C> {
        next.requireSource(target)

        // Reduced before multiplying, so that only a result that does not fit overflows
        val leftDivisor = greatestCommonDivisor(numerator, next.denominator)
        val rightDivisor = greatestCommonDivisor(next.numerator, denominator)

        return Rate(
            source,
            next.target,
            multiplyExact(numerator / leftDivisor, next.numerator / rightDivisor),
            multiplyExact(denominator / rightDivisor, next.denominator / leftDivisor),
        )
    }

    internal fun convert(minorUnits: Long, currency: A, rounding: Rounding): Money<B> {
        requireSource(currency)

        val converted =
            multiplyByRate(
                minorUnits,
                numerator,
                denominator,
                sourceUnits = source.minorUnitsPerMajor(),
                targetUnits = target.minorUnitsPerMajor(),
                rounding,
            ) {
                "${Money(minorUnits, source)} at $this in minor units"
            }

        return Money(converted, target)
    }

    private fun requireSource(currency: Currency<*>) {
        require(currency == source) {
            "Expected a rate from $currency with ${currency.fractionDigits} fraction digits, " +
                "found one from $source with ${source.fractionDigits} fraction digits"
        }
    }

    /**
     * Returns the exact rate in the opposite direction.
     *
     * @sample pl.mbaracz.moneyer.RateSamples.inverse
     */
    public fun inverse(): Rate<B, A> = Rate(target, source, denominator, numerator)

    /** Returns `true` if [other] is a rate with an equal fraction and equal currencies. */
    override fun equals(other: Any?): Boolean =
        other is Rate<*, *> &&
            numerator == other.numerator &&
            denominator == other.denominator &&
            source == other.source &&
            target == other.target

    /** Returns a hash code consistent with [equals]. */
    override fun hashCode(): Int {
        var result = numerator.hashCode()
        result = 31 * result + denominator.hashCode()
        result = 31 * result + source.hashCode()

        return 31 * result + target.hashCode()
    }

    /**
     * Returns the worth of one major unit of the source as a fraction in lowest terms, as in `1 USD
     * = 4617/5000 EUR`, or as a whole number, as in `1 USD = 150 JPY`.
     */
    override fun toString(): String {
        val worth = if (denominator == 1L) "$numerator" else "$numerator/$denominator"

        return "1 $source = $worth $target"
    }
}

// Computes a * numerator / denominator * targetUnits / sourceUnits exactly and rounds it once.
// The units are the minor units in one major unit of each currency, so they are powers of ten
private fun multiplyByRate(
    a: Long,
    numerator: Long,
    denominator: Long,
    sourceUnits: Long,
    targetUnits: Long,
    rounding: Rounding,
    operation: () -> String,
): Long {
    val x = magnitude(a)
    val y = magnitude(numerator)
    val divisor = magnitude(denominator)
    val high = multiplyHigh(x, y)
    val low = x * y
    val wholeHigh = high / divisor
    val whole = divide(high % divisor, low, divisor)
    val rest = low - whole * divisor

    if (targetUnits >= sourceUnits) {
        val scale = magnitude(targetUnits / sourceUnits)
        val scaledRest = rest * scale
        val fraction = divide(multiplyHigh(rest, scale), scaledRest, divisor)

        // The fraction is less than the scale, so the subtraction does not wrap
        if (wholeHigh != 0uL || whole > (magnitude(Long.MIN_VALUE) - fraction) / scale) {
            throwOverflow(operation())
        }

        val remainder = scaledRest - fraction * divisor

        return roundToLong(
            a < 0,
            whole * scale + fraction,
            remainder,
            divisor,
            rounding,
            operation,
        )
    }

    val scale = magnitude(sourceUnits / targetUnits)
    if (wholeHigh >= scale) throwOverflow(operation())

    val quotient = divide(wholeHigh, whole, scale)

    // The remainder counts halves, and an odd one stands for the rest of the first division.
    // The scale is even, so comparing the remainder to a half of it is still exact
    val remainder = (whole - quotient * scale) * 2uL + if (rest == 0uL) 0uL else 1uL

    return roundToLong(a < 0, quotient, remainder, scale * 2uL, rounding, operation)
}

private fun numeratorOf(decimal: String): Long {
    require(DECIMAL.matches(decimal) && !decimal.startsWith('-')) {
        "Expected a positive decimal number such as 0.9234, found \"$decimal\""
    }

    return (decimal.substringBefore('.') + digitsAfterPoint(decimal)).toLongOrNull()
        ?: throwOverflow("The rate $decimal")
}

private fun denominatorOf(decimal: String): Long =
    "1".padEnd(digitsAfterPoint(decimal).length + 1, '0').toLongOrNull()
        ?: throwOverflow("The rate $decimal")

private fun digitsAfterPoint(decimal: String): String =
    decimal.substringAfter('.', missingDelimiterValue = "").trimEnd('0')

private tailrec fun greatestCommonDivisor(a: Long, b: Long): Long =
    if (b == 0L) a else greatestCommonDivisor(b, a % b)
