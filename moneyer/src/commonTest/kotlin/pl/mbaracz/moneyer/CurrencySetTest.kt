package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CurrencySetTest {
    @Test
    fun findsCurrencyByItsCode() {
        val currencies = CurrencySet(USD, EUR)

        assertEquals(EUR, currencies["EUR"])
        assertNull(currencies["PTS"])
        assertNull(currencies["eur"])
    }

    @Test
    fun combiningSetsKeepsTheCurrenciesOfBoth() {
        val currencies = CurrencySet(USD, EUR) + CurrencySet(EUR, Points)

        assertEquals(USD, currencies["USD"])
        assertEquals(EUR, currencies["EUR"])
        assertEquals(Points, currencies["PTS"])
    }

    @Test
    fun refusesTwoCurrenciesWithOneCode() {
        val error = assertFailsWith<IllegalArgumentException> { CurrencySet(USD, UnitPriceUsd) }

        assertEquals(
            "Two currencies have the code USD, one with 2 fraction digits and one with 4",
            error.message,
        )

        assertFailsWith<IllegalArgumentException> {
            CurrencySet(USD, EUR) + CurrencySet(UnitPriceUsd)
        }
    }
}
