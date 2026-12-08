package pl.mbaracz.moneyer

import kotlin.test.Test

class UntypedMoneyTest {
    @Test
    fun combiningTwoUntypedAmountsDoesNotCompile() {
        for (operation in listOf("a + b", "a - b", "a < b", "a.compareTo(b)", "maxOf(a, b)")) {
            assertCompiles("fun combine(a: Money<USD>, b: Money<USD>) = $operation")
            assertDoesNotCompile("fun combine(a: Money<*>, b: Money<*>) = $operation", *MISMATCH)
        }
    }

    @Test
    fun combiningUntypedAmountWithItselfDoesNotCompile() {
        for (operation in listOf("a + a", "a - a", "a < a")) {
            assertCompiles("fun combine(a: Money<USD>) = $operation")
            assertDoesNotCompile("fun combine(a: Money<*>) = $operation", *MISMATCH)
        }
    }

    @Test
    fun combiningUntypedMoneyWithTypedMoneyDoesNotCompile() {
        for (operation in listOf("a + USD(1)", "USD(1) + a")) {
            assertCompiles("fun combine(a: Money<USD>) = $operation")
            assertDoesNotCompile("fun combine(a: Money<*>) = $operation", *MISMATCH)
        }
    }

    @Test
    fun narrowedMoneyIsNullableAndTyped() {
        assertCompiles("fun total(a: Money<*>) = a.asOrNull(USD)!! + USD(1)")
        assertDoesNotCompile("fun total(a: Money<*>) = a.asOrNull(USD) + USD(1)", "nullable")
        assertDoesNotCompile(
            "fun total(a: Money<*>) = a.asOrNull(EUR)!! + USD(1)",
            "Money<EUR>",
            "Money<USD>",
        )
    }

    @Test
    fun majorUnitsOfCurrencyOfUnknownTypeDoNotCompile() {
        assertCompiles("fun price(currency: USD) = currency(10)")
        assertCompiles("fun price(currency: Currency<*>) = currency.ofMinorUnits(1000)")
        assertDoesNotCompile("fun price(currency: Currency<*>) = currency(10)", "invoke")

        assertCompiles("val price = isoCurrencies[\"USD\"]!!.ofMinorUnits(1000)")
        assertDoesNotCompile("val price = isoCurrencies[\"USD\"]!!(10)", "invoke")
    }

    @Test
    fun groupingUntypedMoneyByCurrencyCompiles() {
        assertCompiles(
            "fun group(rows: List<Money<*>>): Map<Currency<*>, List<Money<*>>> = " +
                "rows.groupBy { it.currency }",
        )
    }

    private companion object {
        val MISMATCH = arrayOf("Money<CapturedType(*)", "was expected")
    }
}
