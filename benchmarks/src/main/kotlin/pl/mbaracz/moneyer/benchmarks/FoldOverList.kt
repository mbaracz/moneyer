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
import pl.mbaracz.moneyer.ofMinorUnits
import pl.mbaracz.moneyer.sum

/** Adds up a list of amounts. */
@State(Scope.Benchmark)
@OperationsPerInvocation(AMOUNTS)
class FoldOverList {
    // From 10.00 to 1009.00, above the values that Long.valueOf and BigDecimal.valueOf cache
    private val longs = List(AMOUNTS) { 1000L + it * 100 }
    private val moneyers = longs.map { USD.ofMinorUnits(it) }
    private val bigDecimals = longs.map(::bigDecimal)
    private val jodas = longs.map(::joda)
    private val monetas = longs.map(::moneta)
    private val fastMoneys = longs.map(::fastMoney)

    @Benchmark fun bareLong(): Long = longs.sum()

    @Benchmark fun moneyer(): Money<USD> = moneyers.sum(USD)

    @Benchmark fun bigDecimal(): BigDecimal = bigDecimals.fold(BigDecimal.ZERO, BigDecimal::add)

    @Benchmark fun jodaMoney(): JodaMoney = JodaMoney.total(jodas)

    @Benchmark
    fun monetaMoney(): MonetaMoney = monetas.fold(moneta(0)) { total, money -> total.add(money) }

    @Benchmark
    fun monetaFastMoney(): FastMoney =
        fastMoneys.fold(fastMoney(0)) { total, money -> total.add(money) }
}
