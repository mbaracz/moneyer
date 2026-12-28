package pl.mbaracz.moneyer.benchmarks

import java.math.BigDecimal
import javax.money.MonetaryAmount
import kotlin.test.Test
import kotlin.test.assertEquals
import org.joda.money.Money as JodaMoney
import pl.mbaracz.moneyer.Money

class SameResultsTest {
    @Test
    fun runningTotal() =
        with(RunningTotal()) {
            assertSameAmounts(
                bareLong(),
                moneyer(),
                bigDecimal(),
                jodaMoney(),
                monetaMoney(),
                monetaFastMoney(),
            )
        }

    @Test
    fun foldOverList() =
        with(FoldOverList()) {
            assertSameAmounts(
                bareLong(),
                moneyer(),
                bigDecimal(),
                jodaMoney(),
                monetaMoney(),
                monetaFastMoney(),
            )
        }

    @Test
    fun amountsInFields() =
        with(AmountsInFields()) {
            val longs = bareLong().flatMap { listOf(it.net, it.total) }

            listOf(moneyer(), bigDecimal(), jodaMoney(), monetaMoney(), monetaFastMoney()).forEach {
                assertSameAmounts(longs, it.flatMap { line -> listOf(line.net, line.total) })
            }
        }

    @Test
    fun multiplyByFraction() =
        with(MultiplyByFraction()) {
            assertSameAmounts(
                bareLong(),
                moneyer(),
                bigDecimal(),
                jodaMoney(),
                monetaMoney(),
                monetaFastMoney(),
            )
        }

    @Test
    fun multiplyLargeAmount() =
        with(MultiplyLargeAmount()) {
            assertSameAmounts(moneyer(), bigDecimal(), jodaMoney(), monetaMoney())
        }

    @Test
    fun allocation() =
        with(Allocation()) {
            assertSameAmounts(
                bareLong().asList(),
                moneyer(),
                bigDecimal(),
                jodaMoney(),
                monetaMoney(),
                monetaFastMoney(),
            )
        }

    @Test
    fun conversion() =
        with(Conversion()) {
            assertSameAmounts(
                bareLong(),
                moneyer(),
                bigDecimal(),
                jodaMoney(),
                monetaMoney(),
                monetaFastMoney(),
            )
        }

    private fun assertSameAmounts(expected: Any, vararg others: Any) {
        for (other in others) assertEquals(minorUnits(expected), minorUnits(other), "$other")
    }

    private fun minorUnits(result: Any?): Any =
        when (result) {
            is List<*> -> result.map(::minorUnits)
            is Long -> result
            is Money<*> -> result.minorUnits
            is BigDecimal -> result.movePointRight(2).longValueExact()
            is JodaMoney -> result.amountMinorLong
            is MonetaryAmount -> minorUnits(result.number.numberValueExact(BigDecimal::class.java))
            else -> error("Unexpected result $result")
        }
}
