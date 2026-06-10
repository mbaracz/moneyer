package pl.mbaracz.moneyer

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ArithmeticLawsTest {
    private fun Random.nextMoney(limit: Long) = USD.ofMinorUnits(nextWideLong(limit))

    @Test
    fun additionIsCommutative() {
        assertLaw({ List(2) { nextMoney(Long.MAX_VALUE / 2) } }) { (a, b) ->
            assertEquals(a + b, b + a)
        }
    }

    @Test
    fun additionIsAssociative() {
        assertLaw({ List(3) { nextMoney(Long.MAX_VALUE / 3) } }) { (a, b, c) ->
            assertEquals((a + b) + c, a + (b + c))
        }
    }

    @Test
    fun zeroIsTheIdentityOfAddition() {
        assertLaw({ USD.ofMinorUnits(nextWideLong()) }) { a ->
            assertEquals(a, a + USD(0))
            assertEquals(a, USD(0) + a)
        }
    }

    @Test
    fun amountMinusItselfIsZero() {
        assertLaw({ USD.ofMinorUnits(nextWideLong()) }) { a -> assertEquals(USD(0), a - a) }
    }

    @Test
    fun negationIsItsOwnInverse() {
        assertLaw({ nextMoney(Long.MAX_VALUE) }) { a ->
            assertEquals(a, -(-a))
            assertEquals(USD(0), a + -a)
        }
    }

    @Test
    fun multiplicationDistributesOverAddition() {
        // The largest result is 2 * 10^12 * 10^6, which fits in a Long
        val amounts = 1_000_000_000_000
        val factors = 1_000_000L
        assertLaw({ Triple(nextMoney(amounts), nextMoney(amounts), nextWideLong(factors)) }) {
            (a, b, n) ->
            assertEquals(a * n + b * n, (a + b) * n)
        }
    }

    @Test
    fun additionAndSubtractionAreExactOrThrow() {
        assertLaw({ List(2) { nextWideLong() } }) { (a, b) ->
            val addable = if (b >= 0) a <= Long.MAX_VALUE - b else a >= Long.MIN_VALUE - b
            assertExactOrThrows(addable, a + b) { USD.ofMinorUnits(a) + USD.ofMinorUnits(b) }

            val subtractable = if (b >= 0) a >= Long.MIN_VALUE + b else a <= Long.MAX_VALUE + b
            assertExactOrThrows(subtractable, a - b) { USD.ofMinorUnits(a) - USD.ofMinorUnits(b) }
        }
    }

    @Test
    fun multiplicationIsExactOrThrows() {
        assertLaw({ List(2) { nextWideLong() } }) { (a, n) ->
            val multipliable =
                when {
                    n == 0L -> true
                    // Long.MIN_VALUE / -1 does not fit in a Long
                    n == -1L -> a != Long.MIN_VALUE
                    n > 0 -> a in Long.MIN_VALUE / n..Long.MAX_VALUE / n
                    else -> a in Long.MAX_VALUE / n..Long.MIN_VALUE / n
                }
            assertExactOrThrows(multipliable, a * n) { USD.ofMinorUnits(a) * n }
        }
    }

    private fun assertExactOrThrows(fits: Boolean, minorUnits: Long, operation: () -> Money<USD>) {
        if (fits) {
            assertEquals(USD.ofMinorUnits(minorUnits), operation())
        } else {
            assertFailsWith<ArithmeticException> { operation() }
        }
    }
}
