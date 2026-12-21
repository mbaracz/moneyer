package pl.mbaracz.moneyer

import java.math.BigDecimal
import kotlin.test.Test

/** Examples for the API documentation. */
class BigDecimalSamples {
    @Test
    fun ofBigDecimal() {
        val stored = BigDecimal("10.5000")

        check(USD.ofBigDecimal(stored, Rounding.Unnecessary) == USD.ofMinorUnits(1050))
        check(JPY.ofBigDecimal(stored, Rounding.HalfUp) == JPY(11))
    }

    @Test
    fun toBigDecimal() {
        check(USD(10).toBigDecimal() == BigDecimal("10.00"))
        check(JPY(10).toBigDecimal() == BigDecimal("10"))
    }
}
