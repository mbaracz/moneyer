package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class SerializationTest {
    @Serializable private class Order(val total: Money<USD>)

    @Serializable private class Reward(val granted: Money<Points>)

    @Serializable private class UnitPrice(val price: Money<UnitPriceUsd>)

    @Serializable private class Row(val amount: Money<*>)

    @Serializable private class Basket(val lines: List<Money<*>>)

    @Serializable private class Account(val currency: Currency<*>)

    @Serializable private class DollarAccount(val currency: Currency<USD>)

    private val withSet = Json {
        serializersModule = CurrencySet(USD, EUR, Points).serializersModule()
    }

    @Test
    fun typedMoneyRoundTrips() {
        val json = Json.encodeToString(Order(USD(10)))

        assertEquals("""{"total":{"amount":"10.00","currency":"USD"}}""", json)
        assertEquals(USD(10), Json.decodeFromString<Order>(json).total)
    }

    @Test
    fun typedMoneyRoundTripsAtTheTopLevel() {
        val json = Json.encodeToString(USD(10))

        assertEquals("""{"amount":"10.00","currency":"USD"}""", json)
        assertEquals(USD(10), Json.decodeFromString<Money<USD>>(json))
    }

    @Test
    fun customCurrencyRoundTrips() {
        val json = Json.encodeToString(Reward(Points(7)))

        assertEquals("""{"granted":{"amount":"7","currency":"PTS"}}""", json)
        assertEquals(Points(7), Json.decodeFromString<Reward>(json).granted)
    }

    @Test
    fun amountsAreWrittenWithExactlyTheFractionDigitsOfTheCurrency() {
        for (amount in listOf("0.00", "0.05", "-0.05", "-12.30", "92233720368547758.07")) {
            assertUsdRoundTrips(amount)
        }

        // The smallest Long has no positive counterpart
        assertUsdRoundTrips("-92233720368547758.08")
    }

    private fun assertUsdRoundTrips(amount: String) {
        val json = """{"amount":"$amount","currency":"USD"}"""

        assertEquals(json, Json.encodeToString(Json.decodeFromString<Money<USD>>(json)))
    }

    @Test
    fun fieldsAreReadInAnyOrder() {
        val json = """{"currency":"USD","amount":"10.00"}"""

        assertEquals(USD(10), Json.decodeFromString<Money<USD>>(json))
    }

    @Test
    fun typedMoneyRejectsAnotherCurrency() {
        val error =
            assertFailsWith<SerializationException> {
                Json.decodeFromString<Order>("""{"total":{"amount":"10.00","currency":"EUR"}}""")
            }

        assertEquals("Expected currency USD, found EUR", error.message)
    }

    @Test
    fun malformedAmountsAreRejected() {
        val malformed =
            listOf("", "-", "10", "10.0", "10.000", "10.", ".50", "+1.00", " 1.00", "1.00 ") +
                listOf("1,00", "1.0.0", "1.-5", "1e2", "NaN", "١.٠٠", "92233720368547758.08")

        for (amount in malformed) {
            assertFailsWith<SerializationException>("\"$amount\"") {
                Json.decodeFromString<Money<USD>>("""{"amount":"$amount","currency":"USD"}""")
            }
        }
    }

    @Test
    fun moneyWithoutAmountOrCurrencyIsRejected() {
        for (json in listOf("""{"amount":"10.00"}""", """{"currency":"USD"}""")) {
            assertFailsWith<SerializationException>(json) {
                Json.decodeFromString<Money<USD>>(json)
            }
        }
    }

    @Test
    fun oneCodeWithOtherFractionDigitsIsAnotherCurrency() {
        val twoDigits = """{"amount":"10.00","currency":"USD"}"""
        val fourDigits = """{"amount":"10.0000","currency":"USD"}"""

        assertFailsWith<SerializationException> {
            Json.decodeFromString<Order>("""{"total":$fourDigits}""")
        }
        assertFailsWith<SerializationException> {
            Json.decodeFromString<UnitPrice>("""{"price":$twoDigits}""")
        }
        assertEquals(
            UnitPriceUsd(10),
            Json.decodeFromString<UnitPrice>("""{"price":$fourDigits}""").price,
        )
    }

    @Test
    fun setOfItsOwnReadsColumnWithOtherFractionDigits() {
        val json = """{"amount":{"amount":"10.0000","currency":"USD"}}"""
        val unitPrices = Json { serializersModule = CurrencySet(UnitPriceUsd).serializersModule() }

        assertEquals(UnitPriceUsd(10), unitPrices.decodeFromString<Row>(json).amount)
        assertFailsWith<SerializationException> { withSet.decodeFromString<Row>(json) }
    }

    @Test
    fun untypedMoneyIsWrittenWithoutCurrencySetAndReadWithOne() {
        val json = Json.encodeToString(Row(EUR(3)))

        assertEquals("""{"amount":{"amount":"3.00","currency":"EUR"}}""", json)
        assertEquals(EUR(3), withSet.decodeFromString<Row>(json).amount)

        val error = assertFailsWith<SerializationException> { Json.decodeFromString<Row>(json) }
        assertEquals(
            "Reading untyped money needs a currency set in the format, " +
                "as in Json { serializersModule = currencies.serializersModule() }",
            error.message,
        )
    }

    @Test
    fun untypedMoneyRejectsCodeOutsideTheSet() {
        val error =
            assertFailsWith<SerializationException> {
                withSet.decodeFromString<Row>("""{"amount":{"amount":"3.00","currency":"XXX"}}""")
            }

        assertEquals("The currency set has no currency with the code XXX", error.message)
    }

    @Test
    fun mixedListRoundTrips() {
        val json = Json.encodeToString(Basket(listOf(USD(1), Points(500))))

        assertEquals(
            """{"lines":[{"amount":"1.00","currency":"USD"},{"amount":"500","currency":"PTS"}]}""",
            json,
        )
        assertEquals(
            listOf(USD(1), Points(500)),
            withSet.decodeFromString<Basket>(json).lines,
        )
    }

    @Test
    fun currencyOnItsOwnSerializesAsItsCode() {
        assertEquals("\"USD\"", Json.encodeToString(USD))
        assertEquals(USD, Json.decodeFromString<USD>("\"USD\""))
        assertEquals(EUR, Json.decodeFromString<EUR>("\"EUR\""))
        assertFailsWith<SerializationException> { Json.decodeFromString<USD>("\"EUR\"") }
    }

    @Test
    fun currencyOfUnknownTypeIsWrittenAsItsCodeAndNeverRead() {
        assertEquals("""{"currency":"PTS"}""", Json.encodeToString(Account(Points)))

        val euros = """{"currency":"EUR"}"""
        assertFailsWith<SerializationException> { withSet.decodeFromString<Account>(euros) }
        assertFailsWith<SerializationException> { withSet.decodeFromString<DollarAccount>(euros) }
    }

    @Test
    fun currencySerializerOfAnotherKindIsRefused() {
        val foreign = object : KSerializer<USD> by USD.serializer() {}

        assertFailsWith<IllegalArgumentException> { MoneySerializer(foreign) }
    }
}
