package pl.mbaracz.moneyer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Runs in this module because its classpath has no kotlinx-serialization. */
class WithoutSerializationTest {
    @Test
    fun libraryWorksWithoutKotlinxSerialization() {
        assertFailsWith<ClassNotFoundException> {
            Class.forName("kotlinx.serialization.KSerializer")
        }

        assertEquals(USD(15), USD(10) + USD(5))
        assertEquals(EUR(15), EUR(10) + EUR(5))
        assertEquals(EUR, isoCurrencies["EUR"])
    }
}
