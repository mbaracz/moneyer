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

/** Creates invoice lines that keep two amounts each, so that every amount is in memory. */
@State(Scope.Benchmark)
@OperationsPerInvocation(AMOUNTS)
class AmountsInFields {
    private val price = 1999L
    private val shipping = 499L
    private val moneyerPrice = USD.ofMinorUnits(price)
    private val moneyerShipping = USD.ofMinorUnits(shipping)
    private val bigDecimalPrice = bigDecimal(price)
    private val bigDecimalShipping = bigDecimal(shipping)
    private val jodaPrice = joda(price)
    private val jodaShipping = joda(shipping)
    private val monetaPrice = moneta(price)
    private val monetaShipping = moneta(shipping)
    private val fastMoneyPrice = fastMoney(price)
    private val fastMoneyShipping = fastMoney(shipping)

    @Benchmark
    fun bareLong(): Array<LongLine> =
        Array(AMOUNTS) {
            val net = price * (it % 7L)

            LongLine(net, net + shipping)
        }

    @Benchmark
    fun moneyer(): Array<Line<Money<USD>>> =
        Array(AMOUNTS) {
            val net = moneyerPrice * (it % 7L)

            Line(net, net + moneyerShipping)
        }

    @Benchmark
    fun bigDecimal(): Array<Line<BigDecimal>> =
        Array(AMOUNTS) {
            val net = bigDecimalPrice * BigDecimal.valueOf(it % 7L)

            Line(net, net + bigDecimalShipping)
        }

    @Benchmark
    fun jodaMoney(): Array<Line<JodaMoney>> =
        Array(AMOUNTS) {
            val net = jodaPrice.multipliedBy(it % 7L)

            Line(net, net.plus(jodaShipping))
        }

    @Benchmark
    fun monetaMoney(): Array<Line<MonetaMoney>> =
        Array(AMOUNTS) {
            val net = monetaPrice.multiply(it % 7L)

            Line(net, net.add(monetaShipping))
        }

    @Benchmark
    fun monetaFastMoney(): Array<Line<FastMoney>> =
        Array(AMOUNTS) {
            val net = fastMoneyPrice.multiply(it % 7L)

            Line(net, net.add(fastMoneyShipping))
        }
}

class Line<T>(val net: T, val total: T)

// A Line<Long> would box its amounts
class LongLine(val net: Long, val total: Long)
