package net.azisaba.vanilife.island.festival

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import java.security.MessageDigest
import java.util.HexFormat
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

/** Verifies the `Stripe-Signature` header: `t=<unix seconds>,v1=<hex HMAC-SHA256 of "<t>.<payload>">`. */
internal object StripeSignature {
    fun isValid(header: String?, payload: ByteArray, secret: String, nowSeconds: Long, toleranceSeconds: Long): Boolean {
        if (header.isNullOrEmpty()) return false

        val fields = header.split(',').mapNotNull { field ->
            val separator = field.indexOf('=')
            if (separator < 0) null else field.substring(0, separator).trim() to field.substring(separator + 1).trim()
        }
        val timestamp = fields.firstOrNull { it.first == "t" }?.second?.toLongOrNull() ?: return false
        if (abs(nowSeconds - timestamp) > toleranceSeconds) return false

        val expected = sign(secret, "$timestamp.".encodeToByteArray() + payload)
        return fields.filter { it.first == "v1" }.any { (_, value) ->
            val given = try {
                HexFormat.of().parseHex(value)
            } catch (_: IllegalArgumentException) {
                return@any false
            }
            MessageDigest.isEqual(given, expected)
        }
    }

    fun sign(secret: String, payload: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.encodeToByteArray(), "HmacSHA256"))
        return mac.doFinal(payload)
    }
}

/** Reads the Stripe events that count as support. */
internal object StripeEvents {
    /** Checkout sessions paid at once, and those whose delayed payment (e.g. konbini) went through later. */
    private val COUNTED_TYPES: Set<String> = setOf("checkout.session.completed", "checkout.session.async_payment_succeeded")

    private val json: Json = Json { ignoreUnknownKeys = true }

    sealed interface Parsed {
        data class Counted(val donation: FestivalDonation) : Parsed

        /** Not support, or not countable. [warn] marks payments that were made but cannot be counted. */
        data class Ignored(val reason: String, val warn: Boolean = false) : Parsed
    }

    /**
     * Reads a webhook event. Only one-time payments are counted. The supporter's name comes only from the Checkout
     * custom field [StripeConfiguration.nameField], never from the billing details, which hold real names.
     *
     * @throws SerializationException if [body] is not JSON
     * @throws IllegalArgumentException if [body] is not a JSON object
     */
    fun parse(body: String, config: StripeConfiguration): Parsed {
        val event = json.parseToJsonElement(body) as? JsonObject ?: throw IllegalArgumentException("Event is not a JSON object")
        val type = event.string("type")
        if (type !in COUNTED_TYPES) return Parsed.Ignored("event type $type")

        val session = (event["data"] as? JsonObject)?.get("object") as? JsonObject
            ?: return Parsed.Ignored("event $type without a Checkout session")
        val id = session.string("id") ?: return Parsed.Ignored("Checkout session without an id")
        if (session.string("mode") != "payment") return Parsed.Ignored("Checkout session $id is not a one-time payment")
        if (session.string("payment_status") != "paid") return Parsed.Ignored("Checkout session $id is not paid yet")

        val currency = session.string("currency")
        if (!currency.equals(config.currency, ignoreCase = true)) {
            return Parsed.Ignored("Checkout session $id is in $currency, not ${config.currency}", warn = true)
        }
        val amount = (session["amount_total"] as? JsonPrimitive)?.longOrNull
            ?.div(config.amountDivisor.coerceAtLeast(1))
            ?: return Parsed.Ignored("Checkout session $id has no amount", warn = true)
        if (amount <= 0) return Parsed.Ignored("Checkout session $id has no amount")

        val name = config.nameField.takeIf { it.isNotEmpty() }?.let { key ->
            (session["custom_fields"] as? JsonArray)
                ?.mapNotNull { it as? JsonObject }
                ?.firstOrNull { it.string("key") == key }
                ?.let { (it["text"] as? JsonObject)?.string("value") }
        }
        return Parsed.Counted(
            FestivalDonation(
                source = FestivalDonation.SOURCE_STRIPE,
                externalId = id,
                supporterName = FestivalDonation.sanitizeName(name),
                amount = amount,
            )
        )
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
}
