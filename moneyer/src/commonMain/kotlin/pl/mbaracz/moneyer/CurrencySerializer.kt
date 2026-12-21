package pl.mbaracz.moneyer

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Writes one currency as its code, and rejects any other code with a [SerializationException].
 *
 * A custom currency is serializable, alone and as the currency of [Money], when it names an object
 * that extends this class.
 *
 * ```
 * @Serializable(with = PointsSerializer::class)
 * object Points : Currency<Points>("PTS", 0)
 *
 * object PointsSerializer : CurrencySerializer<Points>(Points)
 * ```
 *
 * Without the two declarations, a field of type `Money<Points>` does not compile. The compiler then
 * suggests `@Contextual`, which does not help.
 *
 * @sample pl.mbaracz.moneyer.CurrencySamples.serializableCurrency
 */
public abstract class CurrencySerializer<C : Currency<C>>(internal val currency: C) :
    KSerializer<C> {
    /** A string, named after the currency code. */
    final override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor(
            "pl.mbaracz.moneyer.Currency.${currency.code}",
            PrimitiveKind.STRING,
        )

    /** Writes the currency code. */
    final override fun serialize(encoder: Encoder, value: C) {
        encoder.encodeString(value.code)
    }

    /**
     * Reads the currency code.
     *
     * @throws SerializationException if the code belongs to another currency
     */
    final override fun deserialize(decoder: Decoder): C {
        currency.requireCode(decoder.decodeString())
        return currency
    }
}

internal fun Currency<*>.requireCode(found: String) {
    if (found != code) throw SerializationException("Expected currency $code, found $found")
}
