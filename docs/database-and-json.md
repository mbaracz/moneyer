# Money in a database and in JSON

In your code, the compiler knows the currency. In a table or in JSON it is text, so it has to be checked once, when it is read.

## Database

Keep the amount and the currency code in two columns, for example `NUMERIC(19, 4)` and `CHAR(3)`:

```kotlin
import java.sql.DriverManager
import java.sql.ResultSet

fun ResultSet.readMoney(): Money<*> {
    val code = getString("currency")
    val currency = isoCurrencies[code] ?: error("Unknown currency $code")

    return currency.ofBigDecimal(getBigDecimal("amount"), Rounding.Unnecessary)
}

fun main() {
    val connection = DriverManager.getConnection("jdbc:h2:mem:")
    val row = connection.createStatement().executeQuery("SELECT 10.0000 AS amount, 'USD' AS currency")
    row.next()

    val price = row.readMoney()
    println(price.asOrNull(USD)) // 10.00 USD
    println(price.asOrNull(EUR)) // null
}
```

1. `isoCurrencies` finds the currency by its code, or gives `null`. The code has to match exactly, so `usd` is not found.
2. `ofBigDecimal` creates `Money<*>`, money in a currency known only at runtime. `Rounding.Unnecessary` accepts `10.0000` and throws an `ArithmeticException` for `10.0050`, which is not a whole number of cents.
3. `asOrNull(USD)` gives `Money<USD>`, or `null` when the currency is another one.

To save an amount, write `price.toBigDecimal()` and `price.currency.code`.

## Money in any currency

`Money<*>` can be printed, multiplied by a number, split and grouped:

```kotlin
val payments: List<Money<*>> = listOf(USD(10), EUR(20), USD(5))

println(payments.first() * 3) // 30.00 USD
println(payments.groupBy { it.currency }.keys) // [USD, EUR]
println(payments.mapNotNull { it.asOrNull(USD) }.sum(USD)) // 15.00 USD
```

Adding, comparing or converting such amounts does not compile, because their currencies may differ. Call `asOrNull` first.

The compiler misses one case: `payments.sortedBy { it }` compiles, and throws an `IllegalArgumentException` when it meets two currencies.

## Prices with more digits

A unit price of 0.0125 USD is not a whole number of cents, so it does not fit in `USD`. Declare a currency with four fraction digits:

```kotlin
object UnitPriceUsd : Currency<UnitPriceUsd>("USD", 4)

fun main() {
    val total = UnitPriceUsd.parse("0.0125", Rounding.Unnecessary) * 200
    println(total) // 2.5000 USD

    val toUsd = Rate(UnitPriceUsd, USD, 1, 1)
    println(total.convert(toUsd, Rounding.HalfEven)) // 2.50 USD
}
```

It has the same code as `USD`, so one set cannot hold both. When you read such a column, find the currency in `CurrencySet(UnitPriceUsd)`, and use `isoCurrencies` for the other columns.

## JSON

The serializers for kotlinx-serialization come with the library. Your project needs the compiler plugin of kotlinx-serialization and a format, such as kotlinx-serialization-json.

```kotlin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable class Order(val total: Money<USD>)

fun main() {
    val json = Json.encodeToString(Order(USD(10)))
    println(json) // {"total":{"amount":"10.00","currency":"USD"}}
    println(Json.decodeFromString<Order>(json).total) // 10.00 USD
}
```

Reading throws a `SerializationException` when the currency is another one, and when the amount has more or fewer digits after the point than the currency. For JSON in any other form, read the amount as a string and call `parse`.

### Any currency

A field of type `Money<*>` is written in the same way. To read it, the format needs the currencies that it may meet:

```kotlin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable class Payment(val paid: Money<*>)

fun main() {
    val format = Json { serializersModule = isoCurrencies.serializersModule() }
    val payment = format.decodeFromString<Payment>("""{"paid":{"amount":"3.00","currency":"EUR"}}""")

    println(payment.paid.asOrNull(EUR)) // 3.00 EUR
}
```

### Your own currency

A custom currency needs a serializer. It takes one annotation and one object:

```kotlin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable(with = PointsSerializer::class) object Points : Currency<Points>("PTS", 0)

object PointsSerializer : CurrencySerializer<Points>(Points)

@Serializable class Reward(val granted: Money<Points>)

fun main() {
    println(Json.encodeToString(Reward(Points(500)))) // {"granted":{"amount":"500","currency":"PTS"}}
}
```

Without them, a field of type `Money<Points>` does not compile. The compiler suggests `@Contextual`, but a program with that annotation fails when it runs.

To read `Money<*>` in this currency too, use `(isoCurrencies + CurrencySet(Points)).serializersModule()`.
