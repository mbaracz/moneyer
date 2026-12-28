package pl.mbaracz.moneyer.benchmarks

import java.math.BigDecimal
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import org.javamoney.moneta.FastMoney
import org.javamoney.moneta.Money as MonetaMoney
import org.joda.money.Money as JodaMoney
import org.openjdk.jmh.annotations.OperationsPerInvocation
import pl.mbaracz.moneyer.Money
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.invoke
import pl.mbaracz.moneyer.ofMinorUnits

/** Adds a price times a quantity to a total in a local variable. */
@State(Scope.Benchmark)
@OperationsPerInvocation(AMOUNTS)
class RunningTotal {
    private val price = 1999L
    private val moneyerPrice = USD.ofMinorUnits(price)
    private val bigDecimalPrice = bigDecimal(price)
    private val jodaPrice = joda(price)
    private val monetaPrice = moneta(price)
    private val fastMoneyPrice = fastMoney(price)
    private val quantities = LongArray(AMOUNTS) { it % 7L }

    @Benchmark
    fun bareLong(): Long {
        var total = 0L

        for (quantity in quantities) total += price * quantity

        return total
    }

    @Benchmark
    fun moneyer(): Money<USD> {
        var total = USD(0)

        for (quantity in quantities) total += moneyerPrice * quantity

        return total
    }

    @Benchmark
    fun bigDecimal(): BigDecimal {
        var total = BigDecimal.ZERO

        for (quantity in quantities) total += bigDecimalPrice * BigDecimal.valueOf(quantity)

        return total
    }

    @Benchmark
    fun jodaMoney(): JodaMoney {
        var total = JodaMoney.zero(jodaUsd)

        for (quantity in quantities) total = total.plus(jodaPrice.multipliedBy(quantity))

        return total
    }

    @Benchmark
    fun monetaMoney(): MonetaMoney {
        var total = moneta(0)

        for (quantity in quantities) total = total.add(monetaPrice.multiply(quantity))

        return total
    }

    @Benchmark
    fun monetaFastMoney(): FastMoney {
        var total = fastMoney(0)

        for (quantity in quantities) total = total.add(fastMoneyPrice.multiply(quantity))

        return total
    }
}
