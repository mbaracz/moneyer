package pl.mbaracz.moneyer

internal fun addExact(a: Long, b: Long): Long {
    val sum = a + b
    // The sum wrapped if both operands have the sign that the sum does not have
    if ((a xor sum) and (b xor sum) < 0) throwOverflow("$a + $b")
    return sum
}

internal fun subtractExact(a: Long, b: Long): Long {
    val difference = a - b
    // The difference wrapped if the operands have different signs and it lost the sign of `a`
    if ((a xor b) and (a xor difference) < 0) throwOverflow("$a - $b")
    return difference
}

internal fun multiplyExact(a: Long, b: Long): Long {
    val product = a * b
    if (productWrapped(a, b, product)) throwOverflow("$a * $b")
    return product
}

/** Returns [a] * [numerator] / [denominator], rounded once from the exact value. */
internal fun multiplyByFraction(
    a: Long,
    numerator: Long,
    denominator: Long,
    rounding: Rounding,
): Long {
    require(denominator != 0L) { "The denominator of a fraction cannot be zero" }

    val x = magnitude(a)
    val y = magnitude(numerator)
    val divisor = magnitude(denominator)
    val low = x * y

    val quotient =
        if (productWrapped(a, numerator, a * numerator)) {
            val high = multiplyHigh(x, y)
            if (high >= divisor) throwOverflow("$a * $numerator / $denominator")
            divide(high, low, divisor)
        } else {
            low / divisor
        }

    // The remainder is less than the divisor, so the low 64 bits give it in full
    val remainder = low - quotient * divisor
    val negative = (a < 0) xor (numerator < 0) xor (denominator < 0)

    return roundToLong(negative, quotient, remainder, divisor, rounding) {
        "$a * $numerator / $denominator"
    }
}

/**
 * Rounds the number of the given sign whose magnitude is [quotient] + [remainder] / [divisor].
 *
 * The remainder must be less than the divisor, and the divisor at most 2^63.
 */
internal inline fun roundToLong(
    negative: Boolean,
    quotient: ULong,
    remainder: ULong,
    divisor: ULong,
    rounding: Rounding,
    operation: () -> String,
): Long {
    if (rounding == Rounding.Unnecessary && remainder != 0uL) {
        throw ArithmeticException("${operation()} is not a whole number")
    }

    val increment =
        if (roundsAwayFromZero(rounding, negative, quotient, remainder, divisor)) 1uL else 0uL
    val limit = magnitude(if (negative) Long.MIN_VALUE else Long.MAX_VALUE)
    if (quotient > limit - increment) throwOverflow(operation())

    val result = (quotient + increment).toLong()
    return if (negative) -result else result
}

private fun roundsAwayFromZero(
    rounding: Rounding,
    negative: Boolean,
    quotient: ULong,
    remainder: ULong,
    divisor: ULong,
): Boolean {
    if (remainder == 0uL) return false

    // The divisor is at most 2^63, so doubling a smaller remainder does not wrap
    val comparedToHalf = (remainder * 2uL).compareTo(divisor)

    return when (rounding) {
        Rounding.Up -> true
        Rounding.Down,
        Rounding.Unnecessary -> false
        Rounding.Ceiling -> !negative
        Rounding.Floor -> negative
        Rounding.HalfUp -> comparedToHalf >= 0
        Rounding.HalfDown -> comparedToHalf > 0
        Rounding.HalfEven -> comparedToHalf > 0 || (comparedToHalf == 0 && quotient % 2uL == 1uL)
    }
}

private fun productWrapped(a: Long, b: Long, product: Long): Boolean =
    // Long.MIN_VALUE / -1 wraps, so the division does not detect that pair
    (a == -1L && b == Long.MIN_VALUE) || (a != 0L && product / a != b)

internal fun magnitude(value: Long): ULong =
    if (value < 0) 0uL - value.toULong() else value.toULong()

/** Returns the high 64 bits of the 128-bit product. */
internal fun multiplyHigh(x: ULong, y: ULong): ULong {
    val xLow = x and UInt.MAX_VALUE.toULong()
    val xHigh = x shr UInt.SIZE_BITS
    val yLow = y and UInt.MAX_VALUE.toULong()
    val yHigh = y shr UInt.SIZE_BITS
    val upper = xHigh * yLow + (xLow * yLow shr UInt.SIZE_BITS)
    val lower = xLow * yHigh + (upper and UInt.MAX_VALUE.toULong())
    return xHigh * yHigh + (upper shr UInt.SIZE_BITS) + (lower shr UInt.SIZE_BITS)
}

/**
 * Divides the 128-bit number made of [high] and [low].
 *
 * The divisor must be greater than [high] and at most 2^63.
 */
// One bit at a time is enough, because only a product too large for a Long gets here
internal fun divide(high: ULong, low: ULong, divisor: ULong): ULong {
    if (high == 0uL) return low / divisor

    var remainder = high
    var quotient = 0uL

    for (bit in ULong.SIZE_BITS - 1 downTo 0) {
        remainder = (remainder shl 1) or (low shr bit and 1uL)
        quotient = quotient shl 1

        if (remainder >= divisor) {
            remainder -= divisor
            quotient++
        }
    }

    return quotient
}

internal fun throwOverflow(operation: String): Nothing =
    throw ArithmeticException("$operation does not fit in a Long")
