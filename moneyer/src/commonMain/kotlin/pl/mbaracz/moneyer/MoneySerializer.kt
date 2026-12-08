package pl.mbaracz.moneyer

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure

private const val AMOUNT = 0
private const val CURRENCY = 1

/**
 * Writes money as an amount and a currency code, as in `{"amount":"10.00","currency":"USD"}`.
 *
 * The amount is a decimal string with exactly the fraction digits of the currency. Reading throws a
 * [SerializationException] when the amount has any other number of digits after the point, does not
 * fit, or is malformed.
 *
 * Reading typed money also rejects the code of another currency. Reading untyped money takes the
 * currency from the set that [serializersModule] placed in the format, and throws a
 * [SerializationException] without one.
 *
 * A field of type `Money<USD>` or `Money<*>` needs no annotation. kotlinx-serialization finds no
 * serializer for `Money<*>` outside a serializable class, so a function such as `encodeToString`
 * fails for it. Put untyped money in a field of a serializable class.
 *
 * @param currencySerializer the [CurrencySerializer] of the currency, or the serializer of
 *   `Currency<*>` for untyped money
 * @throws IllegalArgumentException if [currencySerializer] is any other serializer
 */
public class MoneySerializer<C : Currency<C>>(currencySerializer: KSerializer<C>) :
    KSerializer<Money<C>> {
    // Null for untyped money
    private val expected: C? = (currencySerializer as? CurrencySerializer<C>)?.currency

    init {
        // Read as untyped, money declared in one currency could come back in another
        require(expected != null || currencySerializer === UntypedCurrencySerializer) {
            "The serializer of the currency has to extend CurrencySerializer, " +
                "but ${currencySerializer.descriptor.serialName} does not"
        }
    }

    /** A structure of two strings, `amount` and `currency`. */
    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor("pl.mbaracz.moneyer.Money") {
            element<String>("amount")
            element<String>("currency")
        }

    /** Writes the amount and the currency code. */
    override fun serialize(encoder: Encoder, value: Money<C>) {
        encoder.encodeStructure(descriptor) {
            encodeStringElement(descriptor, AMOUNT, value.toDecimalString())
            encodeStringElement(descriptor, CURRENCY, value.currency.code)
        }
    }

    /**
     * Reads the amount and the currency code.
     *
     * @throws SerializationException if the amount is malformed, does not fit or has another number
     *   of fraction digits than the currency, or if the currency is not the expected one
     */
    override fun deserialize(decoder: Decoder): Money<C> =
        decoder.decodeStructure(descriptor) {
            var amount: String? = null
            var code: String? = null

            while (true) {
                when (val index = decodeElementIndex(descriptor)) {
                    AMOUNT -> amount = decodeStringElement(descriptor, AMOUNT)
                    CURRENCY -> code = decodeStringElement(descriptor, CURRENCY)
                    CompositeDecoder.DECODE_DONE -> break
                    else -> throw SerializationException("Unexpected element index $index")
                }
            }

            if (amount == null) throw SerializationException("Money has no amount")
            if (code == null) throw SerializationException("Money has no currency")

            expected?.requireCode(code)

            // For untyped money C stands for the star, so any currency fits
            @Suppress("UNCHECKED_CAST")
            val currency = expected ?: serializersModule.currencyWithCode(code) as C

            Money(currency.readMinorUnits(amount), currency)
        }
}

private fun Currency<*>.readMinorUnits(amount: String): Long {
    val minorUnits = if (DECIMAL.matches(amount)) amount.replace(".", "").toLongOrNull() else null
    if (minorUnits == null) {
        throw SerializationException("The amount \"$amount\" is malformed or out of range")
    }

    val found = amount.substringAfter('.', missingDelimiterValue = "").length
    if (found != fractionDigits) {
        throw SerializationException(
            "$code has $fractionDigits fraction digits, but \"$amount\" has $found",
        )
    }

    return minorUnits
}
