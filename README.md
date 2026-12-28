# moneyer

A Kotlin Multiplatform money library with the currency in the type. Adding euros to dollars does not compile:

```kotlin
val total = USD(10) + EUR(5)
//                    ^^^^^^ actual type is 'Money<EUR>', but 'Money<USD>' was expected
```

## Installation

```kotlin
dependencies {
    implementation("pl.mbaracz:moneyer:1.0.0")
}
```

In a multiplatform project, the dependency goes into `commonMain`. In Maven, use `moneyer-jvm`.

## Usage

The examples import `pl.mbaracz.moneyer.*`.

```kotlin
val net = USD(10) * 3 + USD.parse("0.99", Rounding.Unnecessary)
println(net) // 30.99 USD

val tax = net.multiply(23, 100, Rounding.HalfUp)
println(tax) // 7.13 USD

val usdToEur = Rate(USD, EUR, "0.9234")
println(net.convert(usdToEur, Rounding.HalfEven)) // 28.62 EUR

println(USD(100).allocate(listOf(1, 1, 1))) // [33.34 USD, 33.33 USD, 33.33 USD]
```

- An amount is a whole number of minor units, such as cents, in a `Long`. An operation throws an `ArithmeticException` when its result does not fit.
- Every operation that can round takes a rounding mode.
- A `Rate<USD, EUR>` converts dollars to euros. Using it for another currency does not compile.
- The shares of an allocation always add up to the original amount.

The [ISO currencies](docs/iso-currencies.md) are included. A custom one takes a single line, where 0 is the number of fraction digits: `object Points : Currency<Points>("PTS", 0)`.

## Currencies known at runtime

In a database or in JSON, the currency is text. Find it by its code, read the amount, and ask for the type you expect:

```kotlin
val currency = isoCurrencies["USD"] ?: error("Unknown currency")
val price: Money<*> = currency.parse("10.00", Rounding.Unnecessary)

val dollars: Money<USD>? = price.asOrNull(USD)
println(dollars) // 10.00 USD
println(price.asOrNull(EUR)) // null
```

`Money<*>` is money in a currency that the compiler does not know. It can be printed, stored or multiplied by a number. Adding two such amounts does not compile, because their currencies may differ.

### BigDecimal

On the JVM, `USD.ofBigDecimal(amount, rounding)` creates money and `toBigDecimal()` converts it back.

### JSON

With kotlinx-serialization, a field of type `Money<USD>` needs no annotation and is written as `{"amount":"10.00","currency":"USD"}`. Reading `Money<*>` needs a list of currencies: `Json { serializersModule = isoCurrencies.serializersModule() }`. A custom currency needs [a serializer](docs/database-and-json.md#your-own-currency).

## Guides

- [Money in a database and in JSON](docs/database-and-json.md)
- [Rounding and splitting](docs/rounding.md)
- [Exchange rates](docs/rates.md)
- [Benchmarks](docs/benchmarks.md)

## When not to use it

- Your amounts are huge or very precise. The limit is 9,223,372,036,854,775,807 minor units. That is 92 quadrillion dollars, but only 9.22 units of a token with 18 fraction digits.
- You need prices below one cent. `USD` has two fraction digits, so a unit price of 0.0125 USD needs a custom currency with four.
- Users of your program define the currencies. Such a currency has no type, so the compiler cannot check it.
- You count on `==` to catch mixed currencies. `USD(10) == EUR(10)` compiles and is `false`, because Kotlin gives a library no way to reject it.
- You want amounts formatted for people. `toString()` gives `10.00 USD` in every locale.
- You need current exchange rates. The library does not fetch them.
- You write in Java. The API is made for Kotlin and is awkward to call from Java.

## Platforms

JVM 8 and newer, JS, Wasm, Linux, Windows, macOS, iOS, tvOS and watchOS. The tests run on the JVM, Linux x64, Windows, macOS, the iOS, tvOS and watchOS simulators, and on Node.js for JS and Wasm. Linux ARM64, the iOS simulator for Intel Macs and physical Apple devices are only compiled.

The library is built with Kotlin 2.5.0, and older compilers are not tested. On the JVM it depends only on the Kotlin standard library.
