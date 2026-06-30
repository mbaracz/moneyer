package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class UntypedMoneyTest {
    // Equal to USD, with a type of its own
    private object OtherUsd : Currency<OtherUsd>("USD", 2)

    private val currencies = CurrencySet(USD, EUR, Points)

    private fun untyped(code: String, amount: String): Money<*> =
        currencies[code]!!.parse(amount, Rounding.Unnecessary)

    @Test
    fun narrowingGivesTypedMoneyInTheExpectedCurrency() {
        val price: Money<USD>? = untyped("USD", "10.50").asOrNull(USD)

        assertEquals(USD.ofMinorUnits(1050), price)
    }

    @Test
    fun narrowingToAnotherCurrencyGivesNull() {
        assertNull(untyped("EUR", "10.50").asOrNull(USD))
        assertNull(untyped("EUR", "0").asOrNull(USD))
    }

    @Test
    fun narrowingComparesFractionDigitsAsWellAsTheCode() {
        val twoDigits: Money<*> = USD(10)
        val fourDigits: Money<*> = UnitPriceUsd(10)

        assertNotEquals(twoDigits.currency, fourDigits.currency)
        assertNull(twoDigits.asOrNull(UnitPriceUsd))
        assertNull(fourDigits.asOrNull(USD))
        assertEquals(UnitPriceUsd(10), fourDigits.asOrNull(UnitPriceUsd))
    }

    @Test
    fun narrowingTakesEqualCurrencyOfAnotherType() {
        val price: Money<*> = OtherUsd(10)

        assertEquals(USD(15), price.asOrNull(USD)!! + USD(5))
    }

    @Test
    fun setOfItsOwnReadsTheFourDigitColumnOfIsoApplication() {
        val unitPrices = CurrencySet(UnitPriceUsd)

        assertFailsWith<IllegalArgumentException> { isoCurrencies + unitPrices }

        val total = isoCurrencies["USD"]!!.parse("10.50", Rounding.Unnecessary)
        val unitPrice = unitPrices["USD"]!!.parse("0.0125", Rounding.Unnecessary)

        assertEquals(USD.ofMinorUnits(1050), total.asOrNull(USD))
        assertEquals(UnitPriceUsd.ofMinorUnits(125), unitPrice.asOrNull(UnitPriceUsd))
        assertNull(unitPrice.asOrNull(USD))
    }

    @Test
    fun operationsOnOneAmountKeepItsCurrency() {
        val price = untyped("EUR", "-10.00")

        assertEquals(EUR(-20), price * 2)
        assertEquals(EUR(-20), price * 2L)
        assertEquals(EUR.ofMinorUnits(-230), price.multiply(23, 100, Rounding.HalfUp))
        assertEquals(EUR.ofMinorUnits(-83), price.multiply("0.0825", Rounding.HalfUp))
        assertEquals(EUR(10), -price)
        assertEquals(EUR(10), price.absoluteValue)
        assertEquals(
            listOf(EUR.ofMinorUnits(-334), EUR.ofMinorUnits(-333), EUR.ofMinorUnits(-333)),
            price.allocate(listOf(1, 1, 1)),
        )
    }

    @Test
    fun countOfMinorUnitsRoundTripsThroughTheCurrency() {
        val price = untyped("EUR", "-10.50")

        assertEquals(-1050L, price.minorUnits)
        assertEquals(price, price.currency.ofMinorUnits(price.minorUnits))
    }

    @Test
    fun exactlyOneSignCheckHolds() {
        fun signs(money: Money<*>) = listOf(money.isNegative(), money.isZero(), money.isPositive())

        assertEquals(listOf(true, false, false), signs(untyped("PTS", "-1")))
        assertEquals(listOf(false, true, false), signs(untyped("PTS", "0")))
        assertEquals(listOf(false, false, true), signs(untyped("PTS", "1")))
    }

    @Test
    fun genericFunctionAcceptsUntypedMoney() {
        fun <C : Currency<C>> withFee(money: Money<C>): Money<C> =
            money + money.multiply(1, 10, Rounding.HalfUp)

        assertEquals(EUR(11), withFee(untyped("EUR", "10.00")))
        assertEquals(USD(11), withFee(USD(10)))
    }

    @Test
    fun printsLikeTypedMoney() {
        assertEquals("-10.50 USD", untyped("USD", "-10.50").toString())
        assertEquals("7 PTS", untyped("PTS", "7").toString())
    }

    @Test
    fun equalsTypedMoneyWithTheSameCurrencyAndAmount() {
        val price = untyped("USD", "10.00")

        assertEquals(USD(10), price)
        assertEquals(USD(10).hashCode(), price.hashCode())
        assertNotEquals(EUR(10), price)
        assertNotEquals(UnitPriceUsd.ofMinorUnits(1000), price)
    }

    @Test
    fun groupsByCurrency() {
        val rows = listOf(untyped("USD", "1.00"), untyped("EUR", "2.00"), untyped("USD", "3.00"))
        val byCurrency = rows.groupBy { it.currency }

        assertEquals(2, byCurrency.size)
        assertEquals(listOf(USD(1), USD(3)), byCurrency[USD])
        assertEquals(listOf(EUR(2)), byCurrency[EUR])
    }
}
