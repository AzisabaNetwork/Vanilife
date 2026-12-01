package net.azisaba.vanilife.island.festival

import com.github.shynixn.mccoroutine.folia.launch
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.SerializationException
import net.azisaba.vanilife.ConfigurationHolder
import org.bukkit.plugin.Plugin
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.logging.Level

/**
 * Receives Stripe webhook events and turns paid Checkout sessions (e.g. from a Payment Link) into donations.
 *
 * Every request must carry a valid `Stripe-Signature` for the endpoint's signing secret ([StripeSignature]).
 * A donation that could not be recorded is answered with 500, so Stripe sends it again later; a resent event is
 * only counted once because its Checkout session id is recorded ([IslandFestival.donate]).
 */
internal class StripeWebhook private constructor(
    private val server: HttpServer,
    private val executor: ExecutorService,
) : AutoCloseable {
    override fun close() {
        server.stop(0)
        executor.shutdownNow()
    }

    private class Handler(
        private val plugin: Plugin,
        private val festival: IslandFestival,
        private val config: ConfigurationHolder<StripeConfiguration>,
        private val secret: String,
    ) {
        fun handle(exchange: HttpExchange) {
            try {
                exchange.sendResponseHeaders(respond(exchange), -1)
            } catch (e: IOException) {
                plugin.logger.log(Level.WARNING, "Failed to answer a Stripe webhook request", e)
            } finally {
                exchange.close()
            }
        }

        private fun respond(exchange: HttpExchange): Int {
            if (exchange.requestMethod != "POST") return 405

            val body = exchange.requestBody.readNBytes(MAX_BODY_BYTES + 1)
            if (body.size > MAX_BODY_BYTES) return 413

            val settings = config.value()
            val signature = exchange.requestHeaders.getFirst("Stripe-Signature")
            val now = System.currentTimeMillis() / 1000
            if (!StripeSignature.isValid(signature, body, secret, now, settings.toleranceSeconds)) {
                plugin.logger.warning("Rejected a Stripe webhook request with a missing or invalid signature")
                return 400
            }

            val event = try {
                StripeEvents.parse(body.decodeToString(), settings)
            } catch (e: SerializationException) {
                plugin.logger.log(Level.WARNING, "Rejected a Stripe webhook request that is not valid JSON", e)
                return 400
            } catch (e: IllegalArgumentException) {
                plugin.logger.log(Level.WARNING, "Rejected a Stripe webhook request that is not valid JSON", e)
                return 400
            }

            return when (event) {
                is StripeEvents.Parsed.Ignored -> {
                    if (event.warn) plugin.logger.warning("Ignored a Stripe payment: ${event.reason}")
                    200
                }
                is StripeEvents.Parsed.Counted -> record(event.donation)
            }
        }

        private fun record(donation: FestivalDonation): Int {
            val result = CompletableFuture<Boolean>()
            plugin.launch {
                try {
                    result.complete(festival.donate(donation))
                } catch (e: Exception) {
                    result.completeExceptionally(e)
                }
            }
            return try {
                if (!result.get(RECORD_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    plugin.logger.info("Stripe resent ${donation.externalId}, which was already counted")
                }
                200
            } catch (e: ExecutionException) {
                plugin.logger.log(Level.SEVERE, "Failed to record Stripe donation ${donation.externalId}", e.cause ?: e)
                500
            } catch (e: TimeoutException) {
                plugin.logger.log(Level.SEVERE, "Timed out recording Stripe donation ${donation.externalId}", e)
                500
            }
        }
    }

    companion object {
        private const val MAX_BODY_BYTES: Int = 512 * 1024
        private const val RECORD_TIMEOUT_SECONDS: Long = 30

        /** Starts the webhook server, or returns null when no signing secret is set. */
        fun start(
            plugin: Plugin,
            festival: IslandFestival,
            config: ConfigurationHolder<StripeConfiguration>,
        ): StripeWebhook? {
            val settings = config.value()
            val secret = System.getenv(settings.secretEnv)?.trim()?.takeIf { it.isNotEmpty() }
            if (secret == null) {
                plugin.logger.info("Stripe webhook is off; set ${settings.secretEnv} to receive Stripe payments")
                return null
            }

            val handler = Handler(plugin, festival, config, secret)
            val server = try {
                HttpServer.create(InetSocketAddress(settings.port), 0)
            } catch (e: IOException) {
                plugin.logger.log(Level.SEVERE, "Failed to start the Stripe webhook on port ${settings.port}", e)
                return null
            }
            val executor = Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "Vanilife-StripeWebhook").apply { isDaemon = true }
            }
            server.executor = executor
            server.createContext(settings.path, handler::handle)
            server.start()
            plugin.logger.info("Stripe webhook is listening on port ${settings.port}${settings.path}")
            return StripeWebhook(server, executor)
        }
    }
}
