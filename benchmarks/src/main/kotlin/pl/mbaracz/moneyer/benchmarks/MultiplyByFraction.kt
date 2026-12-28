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
import pl.mbaracz.moneyer.Rounding
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.ofMinorUnits

/** Takes 23% of 1234.56 and rounds to the minor unit. */
@State(Scope.Benchmark)
class MultiplyByFraction {
    private val minorUnits = 123_456L
    private val numerator = 23L
    private val denominator = 100L
    private val factor = BigDecimal("0.23")
    private val moneyerAmount = USD.ofMinorUnits(minorUnits)
    private val bigDecimalAmount = bigDecimal(minorUnits)
    private val jodaAmount = joda(minorUnits)
    private val monetaAmount = moneta(minorUnits)
    private val fastMoneyAmount = fastMoney(minorUnits)

    // The shortest way to write it rounds a tie up
    @Benchmark fun bareLong(): Long = (minorUnits * numerator + denominator / 2) / denominator

    @Benchmark
    fun moneyer(): Money<USD> = moneyerAmount.multiply(numerator, denominator, Rounding.HalfEven)

    @Benchmark
    fun bigDecimal(): BigDecimal = (bigDecimalAmount * factor).setScale(2, RoundingMode.HALF_EVEN)

    @Benchmark fun jodaMoney(): JodaMoney = jodaAmount.multipliedBy(factor, RoundingMode.HALF_EVEN)

    @Benchmark fun monetaMoney(): MonetaMoney = monetaAmount.multiply(factor).with(monetaRounding)

    @Benchmark
    fun monetaFastMoney(): FastMoney = fastMoneyAmount.multiply(factor).with(monetaRounding)
}
