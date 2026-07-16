package pl.mbaracz.moneyer

import kotlin.math.abs
import kotlin.random.Random

private const val SEED = 20_261_227
private const val CASES = 2_000
private const val EDGE_CASE_RATE = 4
private const val MAX_WEIGHTS = 6

private val edgeCases =
    listOf(0, 1, -1, 2, -2, Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE - 1, Long.MIN_VALUE + 1)

/**
 * Checks [law] on [cases] random inputs, the same in every run for one [seed], and reports the
 * input that broke it.
 */
fun <T> assertLaw(input: Random.() -> T, cases: Int = CASES, seed: Int = SEED, law: (T) -> Unit) {
    val random = Random(seed)

    repeat(cases) {
        val case = random.input()

        try {
            law(case)
        } catch (failure: Throwable) {
            throw AssertionError("The law does not hold for $case. ${failure.message}", failure)
        }
    }
}

/** Returns a number of random magnitude from the whole range of Long, often an edge case. */
fun Random.nextWideLong(): Long =
    if (nextInt(EDGE_CASE_RATE) == 0) edgeCases.random(this)
    else nextLong() shr nextInt(Long.SIZE_BITS)

/** Returns a number of random magnitude between -[limit] and [limit]. */
// For Long.MAX_VALUE the divisor wraps to Long.MIN_VALUE, and the remainder is still in range
fun Random.nextWideLong(limit: Long): Long = nextWideLong() % (limit + 1)

/** Returns a number of random magnitude between 1 and [limit]. */
fun Random.nextPositive(limit: Long = Long.MAX_VALUE): Long =
    abs(nextWideLong(limit)).coerceAtLeast(1)

/** Returns 1 to 6 weights of random magnitude, whose sum is positive and at most [maxSum]. */
fun Random.nextWeights(maxSum: Long = Long.MAX_VALUE): List<Long> {
    var left = maxSum
    val weights =
        List(nextInt(MAX_WEIGHTS) + 1) {
            val weight = abs(nextWideLong(left))
            left -= weight
            weight
        }

    // Without the shuffle, the first weight would be the largest in most cases
    return if (left == maxSum) weights.map { 1 } else weights.shuffled(this)
}
