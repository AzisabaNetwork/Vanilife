package net.azisaba.vanilife.island.festival

import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StripeEventsTest {
    private val config = StripeConfiguration()

    private fun event(
        type: String = "checkout.session.completed",
        mode: String = "payment",
        paymentStatus: String = "paid",
        currency: String = "jpy",
        amount: Long = 500,
        customFields: String = """[{"key":"name","type":"text","text":{"value":"Alex"}}]""",
    ): String = """
        {
          "id": "evt_1",
          "type": "$type",
          "data": {
            "object": {
              "id": "cs_test_1",
              "object": "checkout.session",
              "mode": "$mode",
              "payment_status": "$paymentStatus",
              "currency": "$currency",
              "amount_total": $amount,
              "customer_details": {"name": "Real Name", "email": "someone@example.com"},
              "custom_fields": $customFields
            }
          }
        }
    """.trimIndent()

    @Test
    fun paidCheckoutSessionIsCountedWithTheChosenName() {
        val parsed = assertIs<StripeEvents.Parsed.Counted>(StripeEvents.parse(event(), config))
        assertEquals(
            FestivalDonation(source = FestivalDonation.SOURCE_STRIPE, externalId = "cs_test_1", supporterName = "Alex", amount = 500),
            parsed.donation,
        )
    }

    @Test
    fun billingNameIsNeverUsed() {
        val parsed = assertIs<StripeEvents.Parsed.Counted>(StripeEvents.parse(event(customFields = "[]"), config))
        assertNull(parsed.donation.supporterName)
    }

    @Test
    fun delayedPaymentIsCountedWhenItSucceeds() {
        assertIs<StripeEvents.Parsed.Ignored>(StripeEvents.parse(event(paymentStatus = "unpaid"), config))
        assertIs<StripeEvents.Parsed.Counted>(
            StripeEvents.parse(event(type = "checkout.session.async_payment_succeeded"), config)
        )
    }

    @Test
    fun otherEventsAndSubscriptionsAreIgnored() {
        assertIs<StripeEvents.Parsed.Ignored>(StripeEvents.parse(event(type = "payment_intent.succeeded"), config))
        assertIs<StripeEvents.Parsed.Ignored>(StripeEvents.parse(event(mode = "subscription"), config))
    }

    @Test
    fun otherCurrenciesAreIgnoredWithAWarning() {
        val ignored = assertIs<StripeEvents.Parsed.Ignored>(StripeEvents.parse(event(currency = "usd"), config))
        assertTrue(ignored.warn)
    }

    @Test
    fun amountsAreDividedIntoTheGaugeUnit() {
        val usd = StripeConfiguration(currency = "usd", amountDivisor = 100)
        val parsed = assertIs<StripeEvents.Parsed.Counted>(StripeEvents.parse(event(currency = "usd", amount = 1250), usd))
        assertEquals(12, parsed.donation.amount)
    }

    @Test
    fun notAnObjectIsRejected() {
        assertFailsWith<IllegalArgumentException> { StripeEvents.parse("[]", config) }
    }
}

class StripeSignatureTest {
    private val secret = "whsec_test"
    private val payload = """{"id":"evt_1"}""".encodeToByteArray()
    private val now = 1_700_000_000L

    private fun header(timestamp: Long, secret: String = this.secret): String {
        val signature = StripeSignature.sign(secret, "$timestamp.".encodeToByteArray() + payload)
        return "t=$timestamp,v1=${HexFormat.of().formatHex(signature)}"
    }

    @Test
    fun validSignatureIsAccepted() {
        assertTrue(StripeSignature.isValid(header(now), payload, secret, now, 300))
    }

    @Test
    fun anyOfSeveralSignaturesMayMatch() {
        val header = "t=$now,v1=00ff,v0=abc," + header(now).substringAfter(',')
        assertTrue(StripeSignature.isValid(header, payload, secret, now, 300))
    }

    @Test
    fun wrongSecretOrPayloadIsRejected() {
        assertFalse(StripeSignature.isValid(header(now, "whsec_other"), payload, secret, now, 300))
        assertFalse(StripeSignature.isValid(header(now), "{}".encodeToByteArray(), secret, now, 300))
    }

    @Test
    fun oldSignatureIsRejected() {
        assertFalse(StripeSignature.isValid(header(now - 301), payload, secret, now, 300))
    }

    @Test
    fun malformedHeaderIsRejected() {
        assertFalse(StripeSignature.isValid(null, payload, secret, now, 300))
        assertFalse(StripeSignature.isValid("garbage", payload, secret, now, 300))
        assertFalse(StripeSignature.isValid("t=$now,v1=zz", payload, secret, now, 300))
    }
}
