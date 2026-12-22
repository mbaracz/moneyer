# Exchange rates

`Rate(USD, EUR, "0.9234")` says that one dollar is worth 0.9234 euros. The library keeps it as an exact fraction. A rate has no date and no source, so store them next to it if you need them.

## Inverting and combining

```kotlin
val usdToEur = Rate(USD, EUR, "0.9234")
val eurToJpy = Rate(EUR, JPY, "162.5")

println(usdToEur.inverse()) // 1 EUR = 5000/4617 USD
println(USD(10).convert(usdToEur * eurToJpy, Rounding.HalfUp)) // 1501 JPY
```

`eurToJpy * usdToEur` does not compile, because the first rate ends in yen and the second one starts from dollars.

`inverse()` is plain arithmetic. If a bank has different rates for buying and selling, create both from its table.

## Limits

A rate can have up to 18 digits after the point. All its digits, read as one whole number, have to fit in a `Long`.

Multiplying rates adds up their digits, and throws an `ArithmeticException` when the result does not fit. Rates below 10 are safe in these cases:

- two rates with up to 8 digits after the point
- three rates with up to 5 digits after the point

Larger rates, such as those to the yen, leave room for fewer digits. When the rates do not fit, convert in two steps and accept [the second rounding](rounding.md#round-once).

## Storing a rate

Store the decimal number, and create the rate again when you read it:

```kotlin
import java.math.BigDecimal

fun main() {
    val stored = BigDecimal("0.0000001")

    println(stored) // 1E-7
    println(Rate(USD, EUR, stored.toPlainString())) // 1 USD = 1/10000000 EUR
}
```

A rate does not accept an exponent such as `1E-7`, so use `toPlainString()`.

`Rate` has no serializer, and its `toString()` is meant for logs. For an inverted or combined rate, store the rates that it was made from.
