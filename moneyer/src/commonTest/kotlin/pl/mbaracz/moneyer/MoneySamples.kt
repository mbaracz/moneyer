package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertFailsWith

/** Examples for the API documentation. */
class MoneySamples {
    @Test
    fun wholeUnits() {
        check(USD(10).toString() == "10.00 USD")
        check(JPY(10).toString() == "10 JPY")
    }

    @Test
    fun minorUnits() {
        val price = USD.ofMinorUnits(1050)

        check(price.toString() == "10.50 USD")
        check(price.minorUnits == 1050L)
    }

    @Test
    fun parse() {
        check(USD.parse("10.50", Rounding.Unnecessary) == USD.ofMinorUnits(1050))
        check(USD.parse("10.0000", Rounding.Unnecessary) == USD(10))
        check(USD.parse("0.125", Rounding.HalfEven) == USD.ofMinorUnits(12))

        assertFailsWith<ArithmeticException> { USD.parse("0.125", Rounding.Unnecessary) }
        assertFailsWith<IllegalArgumentException> { USD.parse("10,50", Rounding.HalfEven) }
    }

    @Test
    fun parseOrNull() {
        check(USD.parseOrNull("10.50", Rounding.Unnecessary) == USD.ofMinorUnits(1050))
        check(USD.parseOrNull("0.125", Rounding.Unnecessary) == null)
        check(USD.parseOrNull("ten", Rounding.Unnecessary) == null)
    }

    @Test
    fun plus() {
        val price = USD(10)
        val shipping = USD(5)

        check(price + shipping == USD(15))
    }

    @Test
    fun minus() {
        val paid = USD(20)
        val price = USD(15)

        check(paid - price == USD(5))
        check(price - paid == USD(-5))
    }

    @Test
    fun times() {
        val price = USD.ofMinorUnits(250)

        check(price * 3 == USD.ofMinorUnits(750))
    }

    @Test
    fun multiplyByFraction() {
        val net = USD.ofMinorUnits(3099)

        // 23% of 30.99 is 7.1277
        check(net.multiply(23, 100, Rounding.HalfUp) == USD.ofMinorUnits(713))
        check(net.multiply(23, 100, Rounding.Down) == USD.ofMinorUnits(712))
    }

    @Test
    fun multiplyByDecimal() {
        val net = USD(20)

        check(net.multiply("0.0825", Rounding.Unnecessary) == USD.ofMinorUnits(165))
    }

    @Test
    fun convert() {
        val usdToJpy = Rate(USD, JPY, "150.25")

        val inYen: Money<JPY> = USD(10).convert(usdToJpy, Rounding.HalfEven)

        // The exact worth is 1502.5 yen, and the tie goes to the even number
        check(inYen == JPY(1502))
    }

    @Test
    fun allocate() {
        val shares = USD(100).allocate(listOf(1, 1, 1))

        check(shares.joinToString() == "33.34 USD, 33.33 USD, 33.33 USD")
        check(shares.sum(USD) == USD(100))
    }

    @Test
    fun compare() {
        check(USD(5) < USD(10))
        check(maxOf(USD(5), USD(10)) == USD(10))
        check(listOf(USD(3), USD(1), USD(2)).sorted() == listOf(USD(1), USD(2), USD(3)))
    }

    @Test
    fun asOrNull() {
        val price: Money<*> = USD(10)

        val dollars: Money<USD>? = price.asOrNull(USD)

        check(dollars == USD(10))
        check(price.asOrNull(EUR) == null)
    }

    @Test
    fun sum() {
        check(listOf(USD(10), USD(5)).sum(USD) == USD(15))
        check(emptyList<Money<USD>>().sum(USD) == USD(0))
    }
}
