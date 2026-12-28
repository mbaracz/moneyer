package pl.mbaracz.moneyer.benchmarks

import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import org.javamoney.moneta.Money as MonetaMoney
import org.joda.money.Money as JodaMoney
import pl.mbaracz.moneyer.Money
import pl.mbaracz.moneyer.Rounding
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.ofMinorUnits

/**
 * Multiplies 12 billion by 0.123456789 and rounds to the minor unit.
 *
 * The count of minor units times the numerator does not fit in a Long, so there is no bare Long
 * here. FastMoney rejects a factor with more than five fraction digits.
 */
@State(Scope.Benchmark)
class MultiplyLargeAmount {
    private val minorUnits = 1_234_567_890_123L
    private val numerator = 123_456_789L
    private val denominator = 1_000_000_000L
    private val factor = BigDecimal("0.123456789")
    private val moneyerAmount = USD.ofMinorUnits(minorUnits)
    private val bigDecimalAmount = bigDecimal(minorUnits)
    private val jodaAmount = joda(minorUnits)
    private val monetaAmount = moneta(minorUnits)

    @Benchmark
    fun moneyer(): Money<USD> = moneyerAmount.multiply(numerator, denominator, Rounding.HalfEven)

    @Benchmark
    fun bigDecimal(): BigDecimal = (bigDecimalAmount * factor).setScale(2, RoundingMode.HALF_EVEN)

    @Benchmark fun jodaMoney(): JodaMoney = jodaAmount.multipliedBy(factor, RoundingMode.HALF_EVEN)

    @Benchmark fun monetaMoney(): MonetaMoney = monetaAmount.multiply(factor).with(monetaRounding)
}
