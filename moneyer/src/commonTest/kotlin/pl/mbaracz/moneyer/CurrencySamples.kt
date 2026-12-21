package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Examples for the API documentation. */
class CurrencySamples {
    @Test
    fun customCurrency() {
        val balance: Money<Points> = Points(500) + Points(20)

        check(balance.toString() == "520 PTS")
    }

    @Test
    fun serializableCurrency() {
        @Serializable class Reward(val granted: Money<Points>)

        val json = Json.encodeToString(Reward(Points(500)))

        check(json == """{"granted":{"amount":"500","currency":"PTS"}}""")
    }

    @Test
    fun createSet() {
        val currencies = CurrencySet(USD, EUR)

        check(currencies["EUR"] == EUR)
        check(currencies["JPY"] == null)
    }

    @Test
    fun findByCode() {
        val currency: Currency<*> = isoCurrencies["USD"] ?: error("Unknown currency")

        val price: Money<*> = currency.parse("10.50", Rounding.Unnecessary)

        check(price.toString() == "10.50 USD")
        check(isoCurrencies["usd"] == null)
    }

    @Test
    fun combineSets() {
        val currencies = isoCurrencies + CurrencySet(Points)

        check(currencies["USD"] == USD)
        check(currencies["PTS"] == Points)

        // UnitPriceUsd has the code USD and four fraction digits
        assertFailsWith<IllegalArgumentException> { isoCurrencies + CurrencySet(UnitPriceUsd) }
    }

    @Test
    fun serializersModule() {
        @Serializable class Payment(val amount: Money<*>)

        val json = Json { serializersModule = isoCurrencies.serializersModule() }

        val payment =
            json.decodeFromString<Payment>("""{"amount":{"amount":"10.00","currency":"USD"}}""")

        check(payment.amount == USD(10))
    }
}
