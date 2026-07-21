package pl.mbaracz.moneyer

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BigDecimalTest {
    @Test
    fun scaleIsTheFractionDigitsOfTheCurrency() {
        // BigDecimal.equals compares the scale too
        assertEquals(BigDecimal("10.00"), USD(10).toBigDecimal())
        assertEquals(BigDecimal("-0.05"), USD.ofMinorUnits(-5).toBigDecimal())
        assertEquals(BigDecimal("0.00"), USD(0).toBigDecimal())
        assertEquals(BigDecimal("10"), JPY(10).toBigDecimal())
        assertEquals(BigDecimal("10.000"), BHD(10).toBigDecimal())
        assertEquals(BigDecimal("1.000000000000000000"), Wei(1).toBigDecimal())
        assertEquals(
            BigDecimal("-92233720368547758.08"),
            USD.ofMinorUnits(Long.MIN_VALUE).toBigDecimal(),
        )
    }

    @Test
    fun untypedMoneyBecomesBigDecimal() {
        val price: Money<*> = USD(10)

        assertEquals(BigDecimal("10.00"), price.toBigDecimal())
    }

    @Test
    fun typedCurrencyGivesTypedMoney() {
        val price: Money<USD> = USD.ofBigDecimal(BigDecimal("10.005"), Rounding.HalfUp)

        assertEquals(USD.ofMinorUnits(1001), price)
    }

    @Test
    fun currencyFromSetGivesUntypedMoney() {
        val currency: Currency<*> = checkNotNull(isoCurrencies["USD"])
        val price: Money<*> = currency.ofBigDecimal(BigDecimal("10.005"), Rounding.Down)

        assertEquals(USD(10), price.asOrNull(USD))
    }

    @Test
    fun unnecessaryDemandsWholeNumberOfMinorUnits() {
        assertEquals(USD(10), USD.ofBigDecimal(BigDecimal("10.0000"), Rounding.Unnecessary))
        assertFailsWith<ArithmeticException> {
            USD.ofBigDecimal(BigDecimal("10.0050"), Rounding.Unnecessary)
        }
    }

    @Test
    fun negativeScaleIsAccepted() {
        assertEquals(USD(1000), USD.ofBigDecimal(BigDecimal("1E+3"), Rounding.Unnecessary))
    }

    @Test
    fun everyAmountSurvivesTheRoundTrip() {
        val currencies = listOf(Points, USD, UnitPriceUsd, Bitcoin, Wei)

        assertLaw({ currencies.random(this).ofMinorUnits(nextWideLong()) }) { money ->
            val decimal = money.toBigDecimal()

            assertEquals(
                money,
                money.currency.ofBigDecimal(decimal, Rounding.Unnecessary),
            )
        }
    }

    @Test
    fun amountThatDoesNotFitThrows() {
        for (amount in listOf("92233720368547758.08", "1E+19", "-1E+20", "1E+2147483647")) {
            assertFailsWith<ArithmeticException>(amount) {
                USD.ofBigDecimal(BigDecimal(amount), Rounding.Down)
            }
        }
    }

    @Test
    fun extremeExponentIsRoundedLikeAnyOther() {
        // Written out in full, it has two billion digits
        val tiny = BigDecimal("1E-2147483647")

        for (currency in listOf(Points, Wei)) {
            fun rounded(amount: BigDecimal, rounding: Rounding) =
                currency.ofBigDecimal(amount, rounding)

            assertEquals(currency.ofMinorUnits(1), rounded(tiny, Rounding.Up))
            assertEquals(currency.ofMinorUnits(-1), rounded(-tiny, Rounding.Floor))
            assertEquals(currency.ofMinorUnits(0), rounded(tiny, Rounding.HalfUp))
            assertFailsWith<ArithmeticException> { rounded(tiny, Rounding.Unnecessary) }
        }

        for (zero in listOf("0E+2147483647", "0E-2147483647")) {
            assertEquals(USD(0), USD.ofBigDecimal(BigDecimal(zero), Rounding.Unnecessary))
        }
    }
}
