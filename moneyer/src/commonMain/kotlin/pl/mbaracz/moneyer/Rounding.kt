package pl.mbaracz.moneyer

/**
 * The rule that picks a whole number of minor units when an exact result falls between two.
 *
 * The modes are those of `java.math.RoundingMode`. An exact result is the same in every mode.
 */
public enum class Rounding {
    /** Rounds away from zero, so 1.1 becomes 2 and -1.1 becomes -2. */
    Up,

    /** Rounds toward zero, so 1.9 becomes 1 and -1.9 becomes -1. */
    Down,

    /** Rounds toward positive infinity, so 1.1 becomes 2 and -1.9 becomes -1. */
    Ceiling,

    /** Rounds toward negative infinity, so 1.9 becomes 1 and -1.1 becomes -2. */
    Floor,

    /** Rounds to the nearest whole number and a tie away from zero, so 2.5 becomes 3. */
    HalfUp,

    /** Rounds to the nearest whole number and a tie toward zero, so 2.5 becomes 2. */
    HalfDown,

    /**
     * Rounds to the nearest whole number and a tie to the even one, so 2.5 becomes 2 and 3.5
     * becomes 4.
     */
    HalfEven,

    /** Demands an exact result. The operation throws an [ArithmeticException] for any other. */
    Unnecessary,
}
