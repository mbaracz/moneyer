# Contributing

Bug reports and pull requests are welcome. For a new feature or a change to the public API, open an issue first.

## Building

The project is built with JDK 17. The first build downloads the Kotlin/Native compiler, so it takes much longer than the next ones.

```shell
./gradlew check
```

This runs everything that a change has to pass. On Linux, the Apple and Windows targets are compiled, but their tests do not run.

To run a single test class:

```shell
./gradlew :moneyer:jvmTest --tests '*AllocationTest'
```

## Where tests go

| Directory | What it tests |
|---|---|
| `moneyer/src/commonTest` | behaviour on every platform |
| `moneyer/src/jvmTest` | code that needs the JDK, such as a comparison with `BigDecimal` |
| `compile-failure-tests` | code that must not compile, and the examples in the documentation |
| `consumer` | the published library, used from a separate build |

An example in `README.md` or `docs` is compiled and run, and each `println` has to print what the comment next to it says.

## When `check` fails

| What changed | Command that updates it |
|---|---|
| Formatting | `./gradlew spotlessApply` |
| The public API, recorded in `moneyer/api` | `./gradlew updateKotlinAbi` |

Read the diff in `moneyer/api` before you commit it, because it shows what changes for users of the library.

`IsoCurrencies.kt` and `docs/iso-currencies.md` are generated. To update them, follow [the steps for the ISO data](iso-currency-generator/data/README.md#updating).
