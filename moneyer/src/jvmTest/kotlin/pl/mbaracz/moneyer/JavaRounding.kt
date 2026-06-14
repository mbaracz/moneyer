package pl.mbaracz.moneyer

import java.math.BigDecimal
import java.math.RoundingMode

val javaModes: Map<Rounding, RoundingMode> =
    Rounding.entries.associateWith { rounding ->
        RoundingMode.valueOf(rounding.name.replace(Regex("(?<=[a-z])(?=[A-Z])"), "_").uppercase())
    }

private val longRange = BigDecimal(Long.MIN_VALUE)..BigDecimal(Long.MAX_VALUE)

/** Returns a whole number as a Long, or null if it does not fit. */
fun BigDecimal.toLongOrNull(): Long? = if (this in longRange) toLong() else null
