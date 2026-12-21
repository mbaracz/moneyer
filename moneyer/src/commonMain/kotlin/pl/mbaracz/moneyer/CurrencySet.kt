package pl.mbaracz.moneyer

/**
 * An immutable collection of currencies in which each code appears at most once.
 *
 * It turns a code that arrives as data into a currency.
 */
public class CurrencySet private constructor(private val byCode: Map<String, Currency<*>>) {
    /**
     * Creates a set of [currencies].
     *
     * Repeating a currency has no effect.
     *
     * @throws IllegalArgumentException if two different currencies have one code
     * @sample pl.mbaracz.moneyer.CurrencySamples.createSet
     */
    public constructor(vararg currencies: Currency<*>) : this(indexByCode(currencies.asList()))

    /**
     * Returns the currency with this exact [code], or `null` if the set has none.
     *
     * @sample pl.mbaracz.moneyer.CurrencySamples.findByCode
     */
    public operator fun get(code: String): Currency<*>? = byCode[code]

    /**
     * Returns a set with the currencies of both sets.
     *
     * @throws IllegalArgumentException if the sets have different currencies with one code
     * @sample pl.mbaracz.moneyer.CurrencySamples.combineSets
     */
    public operator fun plus(other: CurrencySet): CurrencySet =
        CurrencySet(indexByCode(byCode.values + other.byCode.values))
}

private fun indexByCode(currencies: List<Currency<*>>): Map<String, Currency<*>> = buildMap {
    for (currency in currencies) {
        val previous = put(currency.code, currency)

        require(previous == null || previous == currency) {
            "Two currencies have the code ${currency.code}, one with " +
                "${previous?.fractionDigits} fraction digits and one with ${currency.fractionDigits}"
        }
    }
}
