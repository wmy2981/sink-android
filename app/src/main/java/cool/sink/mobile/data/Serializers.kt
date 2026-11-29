package cool.sink.mobile.data

import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

private fun parseTolerantDouble(decoder: Decoder): Double? {
    val jsonDecoder = decoder as? JsonDecoder ?: return null
    val element = jsonDecoder.decodeJsonElement()
    if (element is JsonNull) return null
    val primitive = element as? JsonPrimitive ?: return null
    val raw = primitive.content.trim()
    if (raw.isEmpty() || raw.equals("null", ignoreCase = true) || raw.equals("nan", ignoreCase = true)) {
        return null
    }
    val value = primitive.doubleOrNull ?: raw.toDoubleOrNull() ?: return null
    return if (value.isFinite()) value else null
}

/**
 * Cloudflare Workers Analytics Engine returns numeric aggregations as numbers, numeric strings,
 * floats, `"NaN"`, or `null` when empty. Coerce any valid finite number safely to [Long].
 */
object TolerantLongSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TolerantLong", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeLong(value)

    override fun deserialize(decoder: Decoder): Long {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return 0L
        val primitive = element as? JsonPrimitive ?: return 0L
        primitive.longOrNull?.let { return it }
        val raw = primitive.content.trim()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true) || raw.equals("nan", ignoreCase = true)) {
            return 0L
        }
        raw.toLongOrNull()?.let { return it }
        val d = primitive.doubleOrNull ?: raw.toDoubleOrNull() ?: return 0L
        return if (d.isFinite()) d.roundToLong() else 0L
    }
}

object TolerantIntSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TolerantInt", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeInt(value)

    override fun deserialize(decoder: Decoder): Int {
        val value = parseTolerantDouble(decoder) ?: return 0
        return value.roundToInt()
    }
}

object TolerantDoubleSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TolerantDouble", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeDouble(value)

    override fun deserialize(decoder: Decoder): Double = parseTolerantDouble(decoder) ?: 0.0
}

object TolerantNullableDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TolerantNullableDouble", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeDouble(value)
    }

    override fun deserialize(decoder: Decoder): Double? = parseTolerantDouble(decoder)
}
