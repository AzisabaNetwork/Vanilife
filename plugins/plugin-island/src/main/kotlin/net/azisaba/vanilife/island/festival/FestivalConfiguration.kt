package net.azisaba.vanilife.island.festival

import kotlinx.serialization.Serializable

/** Settings of the support gauge and the island festival; see [IslandFestival]. */
@Serializable
internal data class FestivalConfiguration(
    /** Amount of support (in the donations' unit, e.g. yen) that fills the gauge once. */
    val goal: Long = 3000,
    /** How long one filled gauge keeps the festival going. Further fills while it is on extend it. */
    val durationHours: Long = 24,
    /** Multiplier on all island score earned during the festival. */
    val scoreMultiplier: Double = 1.5,
    /** Multiplier on the time between wracks during the festival (0.5 = wracks drift in twice as often). */
    val wrackIntervalMultiplier: Double = 0.5,
    /** Fireworks over the islands at night during the festival. */
    val fireworks: Boolean = true,
    /** Page where players can support the server, linked from `/festival`. Left empty, no link is shown. */
    val supportUrl: String = "",
    /** How many recent supporters `/festival` lists. */
    val recentSupporters: Int = 10,
    val stripe: StripeConfiguration = StripeConfiguration(),
)

/** Receiving Stripe payments through a webhook; see [StripeWebhook]. */
@Serializable
internal data class StripeConfiguration(
    /** Port of the webhook server. It only starts when the signing secret is set in [secretEnv]. */
    val port: Int = 8086,
    val path: String = "/stripe",
    /** Environment variable holding the endpoint's signing secret (`whsec_...`). */
    val secretEnv: String = "STRIPE_WEBHOOK_SECRET",
    /** Only payments in this currency are counted. */
    val currency: String = "jpy",
    /** Stripe amounts are in the currency's smallest unit; divide by this to get the gauge's unit (1 for JPY). */
    val amountDivisor: Long = 1,
    /** Key of the Checkout custom text field where supporters may enter a name to show. Left empty, they are anonymous. */
    val nameField: String = "name",
    /** Signatures older than this are rejected, against replayed requests. */
    val toleranceSeconds: Long = 300,
)
