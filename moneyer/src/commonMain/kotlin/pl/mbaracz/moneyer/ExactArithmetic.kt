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

private fun productWrapped(a: Long, b: Long, product: Long): Boolean =
    // Long.MIN_VALUE / -1 wraps, so the division does not detect that pair
    (a == -1L && b == Long.MIN_VALUE) || (a != 0L && product / a != b)

internal fun throwOverflow(operation: String): Nothing =
    throw ArithmeticException("$operation does not fit in a Long")
