package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SumTest {
    @Test
    fun totalsCollection() {
        assertEquals(USD(12), listOf(USD(10), USD(-3), USD(5)).sum(USD))
        assertEquals(USD(15), setOf(USD(10), USD(5)).sum(USD))
    }

    @Test
    fun emptyCollectionTotalsZero() {
        assertEquals(USD(0), emptyList<Money<USD>>().sum(USD))
    }

    @Test
    fun totalOutOfRangeThrows() {
        val largest = USD.ofMinorUnits(Long.MAX_VALUE)
        val cent = USD.ofMinorUnits(1)

        assertFailsWith<ArithmeticException> { listOf(largest, cent).sum(USD) }
        assertFailsWith<ArithmeticException> { listOf(largest, cent, -cent).sum(USD) }
    }

    @Test
    fun currencyIsComparedAtRuntime() {
        val otherUsd: Currency<USD> = object : Currency<USD>("USD", 4) {}

        assertFailsWith<IllegalArgumentException> { listOf(otherUsd.ofMinorUnits(1)).sum(USD) }
    }
}
