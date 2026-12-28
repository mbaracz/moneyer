package pl.mbaracz.moneyer.benchmarks

import java.math.BigDecimal
import javax.money.CurrencyUnit
import javax.money.Monetary
import javax.money.MonetaryOperator
import org.javamoney.moneta.FastMoney
import org.javamoney.moneta.Money as MonetaMoney
import org.joda.money.CurrencyUnit as JodaCurrency
import org.joda.money.Money as JodaMoney

internal const val AMOUNTS = 1000

internal val jodaUsd: JodaCurrency = JodaCurrency.USD
internal val jodaEur: JodaCurrency = JodaCurrency.EUR
internal val monetaUsd: CurrencyUnit = Monetary.getCurrency("USD")
internal val monetaEur: CurrencyUnit = Monetary.getCurrency("EUR")

// Rounds to the minor unit, a tie to the even neighbour
internal val monetaRounding: MonetaryOperator = Monetary.getRounding(monetaUsd)

internal fun bigDecimal(minorUnits: Long): BigDecimal = BigDecimal.valueOf(minorUnits, 2)

internal fun joda(minorUnits: Long): JodaMoney = JodaMoney.ofMinor(jodaUsd, minorUnits)

internal fun moneta(minorUnits: Long): MonetaMoney =
    MonetaMoney.of(bigDecimal(minorUnits), monetaUsd)

internal fun fastMoney(minorUnits: Long): FastMoney =
    FastMoney.of(bigDecimal(minorUnits), monetaUsd)
