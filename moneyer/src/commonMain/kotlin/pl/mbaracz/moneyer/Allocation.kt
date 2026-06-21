package pl.mbaracz.moneyer

import kotlin.math.abs
import kotlin.math.sign

/** Splits [minorUnits] in proportion to [weights] by the largest-remainder method. */
internal fun allocateByWeights(minorUnits: Long, weights: LongArray): LongArray {
    require(weights.all { it >= 0 }) {
        "A weight cannot be negative, found ${weights.contentToString()}"
    }

    val total = weights.fold(0L, ::addExact)
    require(total > 0) {
        "At least one weight has to be positive, found ${weights.contentToString()}"
    }

    val shares =
        LongArray(weights.size) {
            multiplyByFraction(minorUnits, weights[it], total, Rounding.Down)
        }

    val leftover = minorUnits - shares.sum()
    if (leftover == 0L) return shares

    // Both products can wrap.
    // Their difference is smaller than the total, so its low 64 bits give it in full
    val lost = LongArray(weights.size) { abs(minorUnits * weights[it] - shares[it] * total) }
    val leftoverUnits = abs(leftover).toInt()

    // Sorting the numbers instead of the indices avoids boxing
    val smallestWinner = lost.sortedArray()[lost.size - leftoverUnits]
    var unitsForTies = leftoverUnits - lost.count { it > smallestWinner }

    for (index in shares.indices) {
        // The earlier share wins a tie for the last units
        val wins =
            lost[index] > smallestWinner || (lost[index] == smallestWinner && unitsForTies-- > 0)
        if (wins) shares[index] += leftover.sign
    }

    return shares
}
