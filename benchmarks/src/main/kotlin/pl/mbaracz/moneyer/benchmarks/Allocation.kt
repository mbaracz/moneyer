package pl.mbaracz.moneyer.benchmarks

import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import org.javamoney.moneta.FastMoney
import org.javamoney.moneta.Money as MonetaMoney
import org.joda.money.Money as JodaMoney
import pl.mbaracz.moneyer.Money
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.ofMinorUnits

/**
 * Splits 100.00 into three equal shares that add up to it.
 *
 * Only moneyer has an operation for this. The other versions are written by hand, and give the
 * minor units that are left to the first shares.
 */
@State(Scope.Benchmark)
class Allocation {
    private val minorUnits = 10_000L
    private val weights = listOf(1L, 1L, 1L)
    private val count = weights.size
    private val divisor = BigDecimal.valueOf(count.toLong())
    private val moneyerAmount = USD.ofMinorUnits(minorUnits)
    private val bigDecimalAmount = bigDecimal(minorUnits)
    private val jodaAmount = joda(minorUnits)
    private val monetaAmount = moneta(minorUnits)
    private val fastMoneyAmount = fastMoney(minorUnits)

    @Benchmark
    fun bareLong(): LongArray {
        val share = minorUnits / count
        val leftover = minorUnits % count

        return LongArray(count) { if (it < leftover) share + 1 else share }
    }

    @Benchmark fun moneyer(): List<Money<USD>> = moneyerAmount.allocate(weights)

    @Benchmark fun bigDecimal(): List<BigDecimal> = equalShares(bigDecimalAmount)

    @Benchmark
    fun jodaMoney(): List<JodaMoney> {
        val share = jodaAmount.dividedBy(count.toLong(), RoundingMode.DOWN)
        val leftover = jodaAmount.minus(share.multipliedBy(count.toLong())).amountMinorInt

        return List(count) { if (it < leftover) share.plusMinor(1) else share }
    }

    @Benchmark
    fun monetaMoney(): List<MonetaMoney> =
        equalShares(monetaAmount.numberStripped).map { MonetaMoney.of(it, monetaUsd) }

    @Benchmark
    fun monetaFastMoney(): List<FastMoney> =
        equalShares(fastMoneyAmount.number.numberValue(BigDecimal::class.java)).map {
            FastMoney.of(it, monetaUsd)
        }

    private fun equalShares(amount: BigDecimal): List<BigDecimal> {
        val share = amount.divide(divisor, 2, RoundingMode.DOWN)
        val leftover = (amount - share * divisor).movePointRight(2).intValueExact()

        return List(count) { if (it < leftover) share + MINOR_UNIT else share }
    }
}

private val MINOR_UNIT = BigDecimal("0.01")
