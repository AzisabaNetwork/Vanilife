package net.azisaba.vanilife.island.leveling.score

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import net.azisaba.vanilife.registry.data.ServerItemCategory
import java.util.Locale

/** Serializes a [ServerItemCategory] by its lower-case name, e.g. `food`. */
internal object ServerItemCategorySerializer : KSerializer<ServerItemCategory> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("net.azisaba.vanilife.ServerItemCategory", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ServerItemCategory) {
        encoder.encodeString(value.name.lowercase(Locale.ROOT))
    }

    override fun deserialize(decoder: Decoder): ServerItemCategory {
        val name = decoder.decodeString()
        return ServerItemCategory.values().firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: throw IllegalArgumentException(
                "Unknown server item category: $name (expected one of ${ServerItemCategory.values().joinToString()})",
            )
    }
}
