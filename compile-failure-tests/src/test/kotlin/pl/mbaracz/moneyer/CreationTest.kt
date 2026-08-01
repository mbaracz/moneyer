package pl.mbaracz.moneyer

import kotlin.test.Test

class CreationTest {
    @Test
    fun callingTheMoneyConstructorDoesNotCompile() {
        assertCompiles("val price = USD.ofMinorUnits(1000)")
        assertDoesNotCompile("val price = Money(1000, USD)", "constructor", "internal")
    }

    @Test
    fun creatingMoneyFromDoubleDoesNotCompile() {
        assertCompiles("val price = USD(10)")
        assertDoesNotCompile("val price = USD(10.0)", "Double")
        assertDoesNotCompile("val price = USD.ofMinorUnits(1000.0)", "Double")
    }
}
