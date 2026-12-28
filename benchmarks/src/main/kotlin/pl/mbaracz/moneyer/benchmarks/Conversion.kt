package pl.mbaracz.moneyer.benchmarks

import java.math.BigDecimal
import java.math.RoundingMode
import javax.money.MonetaryAmount
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import org.javamoney.moneta.FastMoney
import org.javamoney.moneta.Money as MonetaMoney
import org.joda.money.Money as JodaMoney
import pl.mbaracz.moneyer.EUR
import pl.mbaracz.moneyer.Money
import pl.mbaracz.moneyer.Rate
import pl.mbaracz.moneyer.Rounding
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.ofMinorUnits

/** Converts 1234.56 dollars to euros at 0.9234 and rounds to the minor unit. */
@State(Scope.Benchmark)
class Conversion {
    private val minorUnits = 123_456L
    private val numerator = 9234L
    private val denominator = 10_000L
    private val factor = BigDecimal("0.9234")
    private val rate = Rate(USD, EUR, "0.9234")
    private val moneyerAmount = USD.ofMinorUnits(minorUnits)
    private val bigDecimalAmount = bigDecimal(minorUnits)
    private val jodaAmount = joda(minorUnits)
    private val monetaAmount = moneta(minorUnits)
    private val fastMoneyAmount = fastMoney(minorUnits)

    // The shortest way to write it rounds a tie up
    @Benchmark fun bareLong(): Long = (minorUnits * numerator + denominator / 2) / denominator

    @Benchmark fun moneyer(): Money<EUR> = moneyerAmount.convert(rate, Rounding.HalfEven)

    @Benchmark
    fun bigDecimal(): BigDecimal = (bigDecimalAmount * factor).setScale(2, RoundingMode.HALF_EVEN)

    @Benchmark
    fun jodaMoney(): JodaMoney = jodaAmount.convertedTo(jodaEur, factor, RoundingMode.HALF_EVEN)

    // Conversion in Moneta is a separate module, built around a provider of rates
    @Benchmark fun monetaMoney(): MonetaMoney = MonetaMoney.of(inEuros(monetaAmount), monetaEur)

    @Benchmark fun monetaFastMoney(): FastMoney = FastMoney.of(inEuros(fastMoneyAmount), monetaEur)

    private fun inEuros(amount: MonetaryAmount): BigDecimal =
        (amount.number.numberValue(BigDecimal::class.java) * factor).setScale(
            2,
            RoundingMode.HALF_EVEN,
        )
}
