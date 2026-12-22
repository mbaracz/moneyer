# Rounding and splitting

Adding, subtracting and multiplying by a whole number are exact. Every operation that can end between two minor units takes a rounding mode: `multiply`, `convert`, `parse`, `parseOrNull` and `ofBigDecimal`. There is no default mode.

## Modes

They work like the modes of `java.math.RoundingMode`. The columns on the right show how each one rounds a number of cents:

| Mode | Rounds | 1.1 | 1.9 | 2.5 | 3.5 | -1.1 | -2.5 |
|---|---|---|---|---|---|---|---|
| `Up` | away from zero | 2 | 2 | 3 | 4 | -2 | -3 |
| `Down` | toward zero | 1 | 1 | 2 | 3 | -1 | -2 |
| `Ceiling` | up | 2 | 2 | 3 | 4 | -1 | -2 |
| `Floor` | down | 1 | 1 | 2 | 3 | -2 | -3 |
| `HalfUp` | to the nearest, a half away from zero | 1 | 2 | 3 | 4 | -1 | -3 |
| `HalfDown` | to the nearest, a half toward zero | 1 | 2 | 2 | 3 | -1 | -2 |
| `HalfEven` | to the nearest, a half to the even number | 1 | 2 | 2 | 4 | -1 | -2 |

`Unnecessary` never rounds. It throws an `ArithmeticException` when the result is not exact.

```kotlin
val price = USD.parse("2.50", Rounding.Unnecessary)

// 1% is 2.5 cents
println(price.multiply(1, 100, Rounding.HalfUp)) // 0.03 USD
println(price.multiply(1, 100, Rounding.HalfEven)) // 0.02 USD
```

## Round once

Each operation computes its result exactly and rounds it once. Two operations round twice, and the second one starts from a rounded number:

```kotlin
val usdToEur = Rate(USD, EUR, "0.9234")
val eurToJpy = Rate(EUR, JPY, "162.5")

// 9.234 euros become 9.23, and then 1499.875 yen become 1500
val inEuros = USD(10).convert(usdToEur, Rounding.HalfUp)
println(inEuros.convert(eurToJpy, Rounding.HalfUp)) // 1500 JPY

// 1500.525 yen become 1501
println(USD(10).convert(usdToEur * eurToJpy, Rounding.HalfUp)) // 1501 JPY
```

When the euros are only a step in the calculation, multiply the rates. When the euros are really paid, convert twice, because the yen have to follow from the paid amount.

## Splitting

Parts that are rounded one by one may not add up to the whole. The shares of `allocate` always do:

```kotlin
println(USD(100).allocate(listOf(1, 1, 1))) // [33.34 USD, 33.33 USD, 33.33 USD]
println(USD(-100).allocate(listOf(1, 1, 1))) // [-33.34 USD, -33.33 USD, -33.33 USD]
println(USD.ofMinorUnits(10).allocate(listOf(1, 2))) // [0.03 USD, 0.07 USD]
```

1. Each share is its exact proportion, rounded toward zero.
2. The cents that are left go one by one to the shares that lost the most.
3. When two shares lost the same, the earlier one goes first.

In the last line, the exact shares are 3.33 and 6.67 cents. The second one lost more, so it gets the missing cent.

Weights are whole numbers. For 12.5% and 87.5%, use 125 and 875. Keep their order stable, because it decides who gets the last cent: a query without `ORDER BY` can return the rows in another order next time.

An empty list, a negative weight and weights that are all zero throw an `IllegalArgumentException`.
