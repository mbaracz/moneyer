@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package pl.mbaracz.moneyer

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule

/**
 * Returns a module that lets a format read untyped money.
 *
 * A code is looked up in this set. Reading a code that the set does not have throws a
 * [SerializationException].
 *
 * Typed money, and writing of any money, need no module.
 */
public fun CurrencySet.serializersModule(): SerializersModule = SerializersModule {
    contextual(Currency::class, CurrencySetSerializer(this@serializersModule))
}

/**
 * Stands for the currency of untyped money, and writes a currency of unknown type as its code.
 *
 * Reading is refused. The plugin uses this object for a field of type `Currency<USD>` too and does
 * not pass the type argument, so the field could receive another currency.
 */
internal object UntypedCurrencySerializer : KSerializer<Currency<*>> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("pl.mbaracz.moneyer.Currency", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Currency<*>) {
        encoder.encodeString(value.code)
    }

    override fun deserialize(decoder: Decoder): Currency<*> =
        throw SerializationException(
            "A currency of unknown type cannot be read. " +
                "Read its code as a String and look it up in a CurrencySet"
        )
}

/** Carries [currencies] in a serializers module, which can hold only serializers. */
private class CurrencySetSerializer(val currencies: CurrencySet) :
    KSerializer<Currency<*>> by UntypedCurrencySerializer

internal fun SerializersModule.currencyWithCode(code: String): Currency<*> {
    val serializer = getContextual(Currency::class) as? CurrencySetSerializer
    val currencies =
        serializer?.currencies
            ?: throw SerializationException(
                "Reading untyped money needs a currency set in the format, " +
                    "as in Json { serializersModule = currencies.serializersModule() }"
            )

    return currencies[code]
        ?: throw SerializationException("The currency set has no currency with the code $code")
}
