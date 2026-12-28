# Benchmarks

The cost of common operations in moneyer, `BigDecimal`, Joda-Money, Moneta and a bare `Long`.

- **moneyer is the fastest of the money libraries** at running totals, sums of lists, amounts in fields and ordinary fractions. It is 2 to 4 times faster than Joda-Money there, and up to 1.9 times faster than `BigDecimal`.
- **It is slower than `BigDecimal` and Joda-Money** at three things. Allocation takes 3.5 times as long as a `BigDecimal` split written by hand, conversion 2.5 times as long, and a large amount times a fraction 1.2 times.
- **Moneta is 2 to 65 times slower than moneyer**, depending on the scenario.
- **A bare `Long` is faster everywhere.** It checks neither overflow nor the currency.

## Time

Nanoseconds per operation, lower is better. The 99.9% confidence intervals are within 4% of each number, and within 9% for Moneta at the large amount.

| Scenario | moneyer | `BigDecimal` | Joda-Money | Moneta `Money` | Moneta `FastMoney` | bare `Long` |
|---|--:|--:|--:|--:|--:|--:|
| Running total | 2.04 | 3.94 | 8.25 | 75.0 | 39.2 | 0.03 |
| Sum of a list | 2.30 | 2.64 | 6.18 | 45.8 | 49.0 | 0.20 |
| Amounts in fields | 5.53 | 6.77 | 10.8 | 71.7 | 43.5 | 1.75 |
| Fraction | 3.71 | 4.03 | 8.66 | 242 | 128 | 1.26 |
| Fraction, large amount | 28.8 | 24.3 | 25.6 | 673 | – | – |
| Allocation | 33.6 | 9.53 | 18.8 | 93.3 | 70.0 | 3.05 |
| Conversion | 9.74 | 3.88 | 7.89 | 35.3 | 24.9 | 1.26 |

## Memory

Bytes allocated per operation, lower is better.

| Scenario | moneyer | `BigDecimal` | Joda-Money | Moneta `Money` | Moneta `FastMoney` | bare `Long` |
|---|--:|--:|--:|--:|--:|--:|
| Running total | 24 | 74 | 131 | 498 | 315 | 0 |
| Sum of a list | 24 | 40 | 80 | 389 | 306 | 0 |
| Amounts in fields | 76 | 102 | 171 | 526 | 313 | 36 |
| Fraction | 24 | 40 | 80 | 1,720 | 984 | 0 |
| Fraction, large amount | 24 | 304 | 264 | 3,236 | – | – |
| Allocation | 288 | 136 | 216 | 896 | 784 | 40 |
| Conversion | 48 | 40 | 80 | 248 | 224 | 0 |

## Scenarios

The sources are in [benchmarks/src/main](../benchmarks/src/main/kotlin/pl/mbaracz/moneyer/benchmarks). A test compares the results of all versions of a scenario, so they compute the same amounts.

| Scenario | One operation |
|---|---|
| Running total | Multiplies a price by a quantity from 0 to 6 and adds it to a total in a local variable |
| Sum of a list | Adds one element of a list of 1000 amounts to the total |
| Amounts in fields | Creates an object with two amounts, a price times a quantity and that plus shipping, and stores it in an array |
| Fraction | Takes 23% of 1234.56 and rounds it |
| Fraction, large amount | Multiplies 12,345,678,901.23 by 0.123456789 and rounds it |
| Allocation | Splits 100.00 into three equal shares that add up to it |
| Conversion | Converts 1234.56 USD to EUR at 0.9234 and rounds it |

The versions are not equal in what they do:

- `BigDecimal` and a bare `Long` carry no currency.
- Only moneyer has an operation for allocation, and it takes any weights. The other versions are written by hand and handle equal shares only.
- Moneta converts in a separate module built around a provider of rates. Here the number is multiplied as `BigDecimal` and becomes a new amount.
- A bare `Long` rounds a tie up, and the others round it to the even neighbour. In the list, it is a boxed `Long`.
- The large amount overflows a bare `Long`, and `FastMoney` rejects a factor with more than five fraction digits.

## Measurement

| | |
|---|---|
| Date | 2026-12-28 |
| Machine | AMD Ryzen 7 9700X, 8 cores and 16 threads, 62 GiB of memory, otherwise idle |
| System | Ubuntu 24.10, Linux 6.11.0 |
| JDK | OpenJDK 21.0.7, 64-bit Server VM with default options |
| Libraries | moneyer 1.0.0, Joda-Money 1.0.7, Moneta 1.4.5 |

Joda-Money 2 needs Java 21 and was not measured.

Each benchmark ran in 2 JVMs, with 5 warm-up and 5 measured iterations of 1 second. To repeat it, which takes 14 minutes:

```shell
./gradlew :benchmarks:mainBenchmarkJar
java -jar benchmarks/build/benchmarks/main/jars/benchmarks-main-jmh-JMH.jar \
    -f 2 -wi 5 -i 5 -w 1 -r 1 -bm avgt -tu ns -prof gc
```
