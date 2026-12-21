package pl.mbaracz.moneyer

import kotlinx.serialization.Serializable

// The largest power of ten that fits in a Long is 10^18
private const val MAX_FRACTION_DIGITS = 18

/**
 * A unit of account, identified by its [code] and [fractionDigits] together.
 *
 * Declare a currency as an `object` that names itself as the type argument.
 *
 * ```
 * object Points : Currency<Points>("PTS", 0)
 * ```
 *
 * Two instances of one currency class would share a type, and the compiler could not tell their
 * amounts apart.
 *
 * @property code the currency code, such as `USD`, without whitespace
 * @property fractionDigits how many decimal places separate the major unit from the minor unit,
 *   from 0 to 18
 * @throws IllegalArgumentException if [code] is empty or contains whitespace, or if
 *   [fractionDigits] is outside 0 to 18
 * @sample pl.mbaracz.moneyer.CurrencySamples.customCurrency
 */
@Serializable(with = UntypedCurrencySerializer::class)
public abstract class Currency<Self : Currency<Self>>(
    public val code: String,
    public val fractionDigits: Int,
) {
    init {
        require(code.isNotEmpty() && code.none { it.isWhitespace() }) {
            "A currency code has to be non-empty and without whitespace, found \"$code\""
        }
        require(fractionDigits in 0..MAX_FRACTION_DIGITS) {
            "$code has $fractionDigits fraction digits, outside 0 to $MAX_FRACTION_DIGITS"
        }
    }

    /** Returns `true` if [other] is a currency with an equal [code] and equal [fractionDigits]. */
    final override fun equals(other: Any?): Boolean =
        other is Currency<*> && code == other.code && fractionDigits == other.fractionDigits

    /** Returns a hash code consistent with [equals]. */
    final override fun hashCode(): Int = 31 * code.hashCode() + fractionDigits

    /** Returns the [code]. */
    final override fun toString(): String = code
}
