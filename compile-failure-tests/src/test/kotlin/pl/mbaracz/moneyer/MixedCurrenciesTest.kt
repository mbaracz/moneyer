package pl.mbaracz.moneyer

import kotlin.test.Test

class MixedCurrenciesTest {
    @Test
    fun addingTwoCurrenciesDoesNotCompile() {
        assertCompiles("val total = USD(10) + USD(5)")
        assertDoesNotCompile("val total = USD(10) + EUR(5)", "Money<EUR>", "Money<USD>")
    }

    // Kotlin 2.5.0 gives a library no way to reject it
    @Test
    fun equalityAcrossCurrenciesCompiles() {
        assertCompiles("val same = USD(10) == EUR(10)")
    }

    @Test
    fun subtractingTwoCurrenciesDoesNotCompile() {
        assertCompiles("val rest = USD(10) - USD(5)")
        assertDoesNotCompile("val rest = USD(10) - EUR(5)", "Money<EUR>", "Money<USD>")
    }

    @Test
    fun comparingTwoCurrenciesDoesNotCompile() {
        assertCompiles("val cheaper = USD(10) < USD(5)")
        assertDoesNotCompile("val cheaper = USD(10) < EUR(5)", "Money<EUR>", "Money<USD>")
    }

    @Test
    fun largerOrSmallerOfTwoCurrenciesDoesNotCompile() {
        assertCompiles("val larger = maxOf(USD(10), USD(5))")
        assertDoesNotCompile("val larger = maxOf(USD(10), EUR(5))", "Money<EUR>", "Money<USD>")

        assertCompiles("val smaller = minOf(USD(10), USD(5))")
        assertDoesNotCompile("val smaller = minOf(USD(10), EUR(5))", "Money<EUR>", "Money<USD>")
    }

    @Test
    fun orderingMixedListDoesNotCompile() {
        assertCompiles("val sorted = listOf(USD(10), USD(5)).sorted()")
        assertDoesNotCompile(
            "val sorted = listOf(USD(10), EUR(5)).sorted()",
            "sorted",
            "receiver type mismatch",
            "Money<out Currency<*>>",
        )

        assertCompiles("val largest = listOf(USD(10), USD(5)).max()")
        assertDoesNotCompile(
            "val largest = listOf(USD(10), EUR(5)).max()",
            "max",
            "receiver type mismatch",
            "Money<out Currency<*>>",
        )
    }

    @Test
    fun rangeAcrossCurrenciesDoesNotCompile() {
        assertCompiles("val range = USD(5)..USD(10)")
        assertDoesNotCompile("val range = USD(5)..EUR(10)", "Money<EUR>", "Money<USD>")

        assertCompiles("val inside = USD(7) in USD(5)..USD(10)")
        assertDoesNotCompile("val inside = USD(7) in EUR(5)..EUR(10)", "Money<EUR>", "Money<USD>")
    }

    @Test
    fun coercingToAnotherCurrencyDoesNotCompile() {
        assertCompiles("val raised = USD(5).coerceAtLeast(USD(10))")
        assertDoesNotCompile(
            "val raised = USD(5).coerceAtLeast(EUR(10))",
            "Money<EUR>",
            "Money<USD>",
        )

        assertCompiles("val clamped = USD(5).coerceIn(USD(7), USD(10))")
        assertDoesNotCompile(
            "val clamped = USD(5).coerceIn(EUR(7), EUR(10))",
            "Money<EUR>",
            "Money<USD>",
        )
    }

    @Test
    fun genericHelperCalledWithTwoCurrenciesDoesNotCompile() {
        val helper = "fun <C : Currency<C>> add(a: Money<C>, b: Money<C>) = a + b"

        assertCompiles("$helper\nval total = add(USD(10), USD(5))")
        assertDoesNotCompile(
            "$helper\nval total = add(USD(10), EUR(5))",
            "Money<EUR>",
            "Money<USD>",
        )
    }

    @Test
    fun moneyInAnyCurrencyDoesNotCompile() {
        assertCompiles("val price: Money<USD>? = null")
        assertDoesNotCompile(
            "val price: Money<Currency<*>>? = null",
            "not within its bounds",
            "Currency<*>",
        )
    }

    @Test
    fun addingTwoElementsOfMixedListDoesNotCompile() {
        assertCompiles("val prices = listOf(USD(10), USD(5)); val total = prices[0] + prices[1]")
        assertDoesNotCompile(
            "val prices = listOf(USD(10), EUR(5)); val total = prices[0] + prices[1]",
            "Money<CapturedType(out Currency<*>)",
            "was expected",
        )
    }

    @Test
    fun summingWithAnotherCurrencyDoesNotCompile() {
        assertCompiles("val total = listOf(USD(10)).sum(USD)")
        assertDoesNotCompile("val total = listOf(USD(10)).sum(EUR)", "'EUR'", "'USD'")

        assertCompiles("val total = emptyList<Money<USD>>().sum(USD)")
        assertDoesNotCompile("val total = emptyList<Money<USD>>().sum(EUR)", "'EUR'", "'USD'")
    }

    @Test
    fun summingMixedListDoesNotCompile() {
        assertCompiles("val total = listOf(USD(10), USD(5)).sum(USD)")
        assertDoesNotCompile(
            "val total = listOf(USD(10), EUR(5)).sum(USD)",
            "sum(currency",
            "receiver type mismatch",
            "Money<out Currency<*>>",
        )
    }

    @Test
    fun summingUntypedMoneyDoesNotCompile() {
        assertCompiles(
            "val prices: List<Money<USD>> = listOf(USD(10)); val total = prices.sum(USD)",
        )
        assertDoesNotCompile(
            "val prices: List<Money<*>> = listOf(USD(10)); val total = prices.sum(USD)",
            "sum(currency",
            "receiver type mismatch",
            "Money<*>",
        )
    }
}
