package pl.mbaracz.moneyer

import kotlin.test.Test

/** Examples for the API documentation. */
class RateSamples {
    @Test
    fun fromFraction() {
        val usdToEur = Rate(USD, EUR, 4617, 5000)

        check(usdToEur == Rate(USD, EUR, "0.9234"))
    }

    @Test
    fun fromDecimal() {
        val usdToEur = Rate(USD, EUR, "0.9234")

        check(usdToEur.toString() == "1 USD = 4617/5000 EUR")
        check(USD(100).convert(usdToEur, Rounding.Unnecessary) == EUR.ofMinorUnits(9234))
    }

    @Test
    fun compose() {
        val usdToEur = Rate(USD, EUR, "0.5")
        val eurToJpy = Rate(EUR, JPY, "160")

        val usdToJpy: Rate<USD, JPY> = usdToEur * eurToJpy

        check(usdToJpy == Rate(USD, JPY, "80"))
    }

    @Test
    fun inverse() {
        val usdToJpy = Rate(USD, JPY, "150")

        val jpyToUsd: Rate<JPY, USD> = usdToJpy.inverse()

        check(jpyToUsd.toString() == "1 JPY = 1/150 USD")
        check(jpyToUsd.inverse() == usdToJpy)
    }
}
