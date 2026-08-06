import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import pl.mbaracz.moneyer.Currency
import pl.mbaracz.moneyer.CurrencySerializer
import pl.mbaracz.moneyer.CurrencySet
import pl.mbaracz.moneyer.EUR
import pl.mbaracz.moneyer.Money
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.invoke
import pl.mbaracz.moneyer.isoCurrencies
import pl.mbaracz.moneyer.serializersModule

@Serializable(with = PointsSerializer::class) object Points : Currency<Points>("PTS", 0)

object PointsSerializer : CurrencySerializer<Points>(Points)

@Serializable data class Order(val total: Money<USD>, val shipping: Money<EUR>)

@Serializable data class Reward(val granted: Money<Points>)

@Serializable data class Basket(val lines: List<Money<*>>)

class RoundTripTest {
    private val json = Json {
        serializersModule = (isoCurrencies + CurrencySet(Points)).serializersModule()
    }

    @Test
    fun typedMoney() {
        assertRoundTrips(
            Order(USD(10), EUR(3)),
            """{"total":{"amount":"10.00","currency":"USD"},""" +
                """"shipping":{"amount":"3.00","currency":"EUR"}}""",
        )
    }

    @Test
    fun moneyInCustomCurrency() {
        assertRoundTrips(Reward(Points(7)), """{"granted":{"amount":"7","currency":"PTS"}}""")
    }

    @Test
    fun untypedMoney() {
        assertRoundTrips(
            Basket(listOf(USD(1), Points(500))),
            """{"lines":[{"amount":"1.00","currency":"USD"},{"amount":"500","currency":"PTS"}]}""",
        )
    }

    private inline fun <reified T> assertRoundTrips(value: T, expected: String) {
        val written = json.encodeToString(value)

        assertEquals(expected, written)
        assertEquals(value, json.decodeFromString<T>(written))
    }
}
