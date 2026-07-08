package pl.mbaracz.moneyer

internal val DECIMAL = Regex("-?[0-9]+(\\.[0-9]+)?")

private const val DECIMAL_BASE = 10uL

/**
 * Returns [a] * [decimal], rounded once from the exact value.
 *
 * The string can have any number of digits.
 *
 * @param operation names the calculation in the message of an [ArithmeticException]
 * @throws IllegalArgumentException if [decimal] is malformed
 * @throws ArithmeticException if the rounded result does not fit, or if it is not exact under
 *   [Rounding.Unnecessary]
 */
internal fun multiplyByDecimal(
    a: Long,
    decimal: String,
    rounding: Rounding,
    operation: () -> String,
): Long {
    require(DECIMAL.matches(decimal)) {
        "Expected a decimal number such as -10.50, found \"$decimal\""
    }

    if (a == 0L) return 0

    val x = magnitude(a)

    // Multiplies by the digits after the point, the last one first, and divides by ten each time.
    // The quotient stays below x.
    // The remainder counts twentieths, and an odd one stands for a part below the last digit,
    // so comparing it to a half is still exact
    var quotient = 0uL
    var remainder = 0uL

    for (char in decimal.substringAfter('.', missingDelimiterValue = "").reversed()) {
        val digit = char.digitToInt().toULong()

        // x * digit can exceed 64 bits, so the tens of x are multiplied apart
        val units = x % DECIMAL_BASE * digit + quotient
        quotient = x / DECIMAL_BASE * digit + units / DECIMAL_BASE
        remainder = units % DECIMAL_BASE * 2uL + if (remainder == 0uL) 0uL else 1uL
    }

    val whole = decimal.substringBefore('.').removePrefix("-").toULongOrNull()
    if (whole == null || whole > magnitude(Long.MIN_VALUE) / x) throwOverflow(operation())

    val negative = (a < 0) xor decimal.startsWith('-')

    return roundToLong(
        negative,
        whole * x + quotient,
        remainder,
        divisor = DECIMAL_BASE * 2uL,
        rounding,
        operation,
    )
}
