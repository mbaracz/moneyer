package pl.mbaracz.moneyer

import kotlin.test.Test

class RateTest {
    private val rates =
        """
        val usdToEur = Rate(USD, EUR, "0.9234")
        val eurToJpy = Rate(EUR, JPY, "162.5")
        """

    @Test
    fun composingInTheWrongOrderDoesNotCompile() {
        assertCompiles("$rates\nval usdToJpy = usdToEur * eurToJpy")
        assertDoesNotCompile(
            "$rates\nval usdToJpy = eurToJpy * usdToEur",
            "Rate<USD, EUR>",
            "Rate<JPY,",
        )
    }

    @Test
    fun assigningComposedRateToTheWrongTypeDoesNotCompile() {
        assertCompiles("$rates\nval usdToJpy: Rate<USD, JPY> = usdToEur * eurToJpy")
        assertDoesNotCompile(
            "$rates\nval jpyToUsd: Rate<JPY, USD> = usdToEur * eurToJpy",
            "Rate<USD, ",
            "Rate<JPY, USD>",
        )
    }

    @Test
    fun creatingRateFromDoubleDoesNotCompile() {
        assertCompiles("val rate = Rate(USD, EUR, \"0.9234\")")
        assertDoesNotCompile("val rate = Rate(USD, EUR, 0.9234)", "Double")

        assertCompiles("val rate = Rate(USD, EUR, 9234, 10_000)")
        assertDoesNotCompile("val rate = Rate(USD, EUR, 0.9234, 1.0)", "Double")
    }

    @Test
    fun convertingWithRateFromAnotherCurrencyDoesNotCompile() {
        assertCompiles("$rates\nval price = USD(10).convert(usdToEur, Rounding.HalfUp)")
        assertDoesNotCompile(
            "$rates\nval price = USD(10).convert(eurToJpy, Rounding.HalfUp)",
            "Rate<EUR, JPY>",
            "Rate<USD, ",
        )
    }

    @Test
    fun convertingWithoutRoundingModeDoesNotCompile() {
        assertCompiles("$rates\nval price = USD(10).convert(usdToEur, Rounding.HalfUp)")
        assertDoesNotCompile("$rates\nval price = USD(10).convert(usdToEur)", "rounding")
    }

    @Test
    fun convertingUntypedMoneyDoesNotCompile() {
        val body = "= money.convert(rate, Rounding.HalfUp)"

        assertCompiles("fun convert(money: Money<USD>, rate: Rate<USD, EUR>) $body")
        assertDoesNotCompile(
            "fun convert(money: Money<*>, rate: Rate<USD, EUR>) $body",
            "Rate<USD, EUR>",
            "Rate<CapturedType(*)",
        )
        assertDoesNotCompile(
            "fun convert(money: Money<*>, rate: Rate<*, EUR>) $body",
            "Rate<CapturedType(*)",
            "was expected",
        )
    }
}
