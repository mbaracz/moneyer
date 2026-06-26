package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals

class IsoCurrenciesTest {
    @Test
    fun activeCurrenciesHaveTheFractionDigitsOfTheIsoList() {
        assertShips(SZL, "SZL", 2)
        assertShips(USD, "USD", 2)
        assertShips(JPY, "JPY", 0)
        assertShips(BHD, "BHD", 3)
        assertShips(CLF, "CLF", 4)
    }

    @Test
    fun withdrawnCurrenciesStayReadable() {
        assertShips(HRK, "HRK", 2)
        assertShips(BGN, "BGN", 2)
        assertShips(BYR, "BYR", 0)
        assertEquals("12.50 HRK", HRK.parse("12.5000", Rounding.Unnecessary).toString())
    }

    private fun assertShips(currency: Currency<*>, code: String, fractionDigits: Int) {
        assertEquals(code, currency.code)
        assertEquals(fractionDigits, currency.fractionDigits, code)
    }
}
