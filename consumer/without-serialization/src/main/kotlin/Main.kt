import java.math.BigDecimal
import pl.mbaracz.moneyer.Currency
import pl.mbaracz.moneyer.CurrencySet
import pl.mbaracz.moneyer.EUR
import pl.mbaracz.moneyer.Money
import pl.mbaracz.moneyer.Rate
import pl.mbaracz.moneyer.Rounding
import pl.mbaracz.moneyer.USD
import pl.mbaracz.moneyer.invoke
import pl.mbaracz.moneyer.isoCurrencies
import pl.mbaracz.moneyer.ofBigDecimal
import pl.mbaracz.moneyer.ofMinorUnits
import pl.mbaracz.moneyer.parse
import pl.mbaracz.moneyer.sum

object Points : Currency<Points>("PTS", 0)

fun main() {
    val serializer = runCatching { Class.forName("kotlinx.serialization.KSerializer") }
    check(serializer.exceptionOrNull() is ClassNotFoundException) {
        "The library brought kotlinx-serialization to the classpath"
    }

    check(USD(10) + USD(5) * 2 - USD(1) == USD(19))
    check(USD.parse("10.50", Rounding.Unnecessary).toString() == "10.50 USD")
    check(USD.ofBigDecimal(BigDecimal("10.0000"), Rounding.Unnecessary) == USD(10))

    check(USD(10).multiply(23, 100, Rounding.HalfUp).toString() == "2.30 USD")
    check(USD(100).allocate(listOf(1, 1, 1)).sum(USD) == USD(100))
    check(USD(10).convert(Rate(USD, EUR, "0.5"), Rounding.HalfEven) == EUR(5))

    val stored: Long = USD.parse("10.50", Rounding.Unnecessary).minorUnits

    check(stored == 1050L)
    check(USD.ofMinorUnits(stored).toString() == "10.50 USD")

    val currencies = isoCurrencies + CurrencySet(Points)

    check(currencies["PTS"] == Points)
    check(currencies["???"] == null)

    val price: Money<*> = checkNotNull(currencies["USD"]).parse("10.0000", Rounding.Unnecessary)

    check(price.asOrNull(USD) == USD(10))
    check(price.asOrNull(EUR) == null)
}
