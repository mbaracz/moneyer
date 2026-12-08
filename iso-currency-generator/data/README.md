# ISO 4217 data

Unmodified copies of the lists published by SIX, the ISO 4217 maintenance agency. The generator reads these files, so the build needs no network.

| File | Contents | Published | Retrieved | Source |
|---|---|---|---|---|
| `list-one.xml` | active currencies | 2026-09-17 | 2026-12-08 | <https://www.six-group.com/dam/download/financial-information/data-center/iso-currrency/lists/list-one.xml> |
| `list-three.xml` | withdrawn currencies | 2026-01-01 | 2026-06-26 | <https://www.six-group.com/dam/download/financial-information/data-center/iso-currrency/lists/list-three.xml> |
| `list-one-2022-10-07.xml` | currencies active in October 2022 | 2022-09-23 | 2026-06-26 | <https://web.archive.org/web/20221007084802id_/https://www.six-group.com/dam/download/financial-information/data-center/iso-currrency/lists/list-one.xml> |

"iso-currrency" is how SIX spells the address.

## Updating

1. Replace `list-one.xml` and `list-three.xml`, and correct the dates in the table.
2. Run `./gradlew :iso-currency-generator:run`. It rewrites `IsoCurrencies.kt` in the library and `docs/iso-currencies.md`.
3. Run `./gradlew updateKotlinAbi` and read the diff of the files in `moneyer/api`. A currency is never removed, so that old records stay readable.
4. When a currency was withdrawn, add it to the list in `GeneratorTest`.
