package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OrderingTest {
    private class Item(val price: Money<USD>)

    @Test
    fun operatorsCompareAmountsOfOneCurrency() {
        assertTrue(USD(5) < USD(10))
        assertTrue(USD(10) > USD(-10))
        assertFalse(USD(10) < USD(10))
        assertTrue(USD(10) <= USD(10))
        assertTrue(USD(7) in USD(5)..USD(10))
        assertFalse(USD(11) in USD(5)..USD(10))
    }

    @Test
    fun standardLibraryOrdersAmountsOfOneCurrency() {
        val prices = listOf(USD(10), USD(-3), USD(5))

        assertEquals(listOf(USD(-3), USD(5), USD(10)), prices.sorted())
        assertEquals(
            listOf(USD(-3), USD(5), USD(10)),
            prices.map(::Item).sortedBy { it.price }.map { it.price },
        )
        assertEquals(USD(10), prices.max())
        assertEquals(USD(10), maxOf(USD(5), USD(10)))
        assertEquals(USD(5), minOf(USD(5), USD(10)))
        assertEquals(USD(10), USD(5).coerceAtLeast(USD(10)))
        assertEquals(USD(10), USD(12).coerceIn(USD(5), USD(10)))
        assertEquals(USD(5), USD(1).coerceIn(USD(5)..USD(10)))
    }

    @Test
    fun orderingAgreesWithMinorUnits() {
        assertLaw({ List(2) { nextWideLong() } }) { (a, b) ->
            assertEquals(a < b, USD.ofMinorUnits(a) < USD.ofMinorUnits(b))
            assertEquals(a > b, USD.ofMinorUnits(a) > USD.ofMinorUnits(b))
            assertEquals(a == b, USD.ofMinorUnits(a).compareTo(USD.ofMinorUnits(b)) == 0)
        }
    }

    // A lambda or an unconstrained type parameter hides the currencies from the compiler
    @Test
    fun comparisonsOfMixedCurrenciesThatCompileThrow() {
        val mixed = listOf(USD(10), EUR(5))

        assertMixThrows { mixed.sortedBy { it } }
        assertMixThrows { mixed.maxOf { it } }
        assertMixThrows { mixed.sortedWith(compareBy { it }) }
        assertMixThrows { compareValues(USD(10), EUR(5)) }
    }

    private fun assertMixThrows(comparison: () -> Any) {
        val message = assertFailsWith<IllegalArgumentException> { comparison() }.message.orEmpty()
        assertTrue("USD" in message && "EUR" in message, message)
    }
}
