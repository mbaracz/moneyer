package pl.mbaracz.moneyer

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class IsoCurrencySetTest {
    // Read from the compiled classes, so that a currency missing from the set is noticed
    private val shipped: List<Currency<*>> =
        File(USD::class.java.getResource("USD.class")!!.toURI())
            .parentFile
            .listFiles()!!
            .filter { it.extension == "class" }
            .map { Class.forName("pl.mbaracz.moneyer.${it.nameWithoutExtension}") }
            .filter { it.superclass == Currency::class.java }
            .map { it.getField("INSTANCE").get(null) as Currency<*> }

    @Test
    fun setHasEveryCurrencyThatTheLibraryShips() {
        assertTrue(USD in shipped)

        for (currency in shipped) assertSame(currency, isoCurrencies[currency.code])
    }

    @Test
    fun noTwoCurrenciesShareCode() {
        assertEquals(emptyMap(), shipped.groupBy { it.code }.filterValues { it.size > 1 })
    }
}
