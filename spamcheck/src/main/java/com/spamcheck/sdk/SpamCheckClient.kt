package com.spamcheck.sdk

import java.io.Closeable
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicInteger

class SpamCheckClient @JvmOverloads constructor(
    private val config: SpamCheckConfig = SpamCheckConfig()
) : Closeable {

    private val transport: Transport = HttpTransport()

    private class Entry(val result: SpamResult, val expiresAt: Long)

    private val cache = ConcurrentHashMap<String, Entry>()

    private val workers: ExecutorService = Executors.newFixedThreadPool(4) { task ->
        Thread(task, "spamcheck-" + THREADS.incrementAndGet()).apply { isDaemon = true }
    }

    private val callbacks: Executor by lazy { config.callbackExecutor ?: MainThread }

    fun checkUrl(url: String): SpamResult {
        val root = LinkFinder.siteRoot(url)
            ?: return SpamResult.Error(ErrorReason.INVALID_INPUT, "Not a website address: $url")
        val key = "u:$root"
        cached(key)?.let { return it }
        return remember(key, call(Json.obj("url" to root)))
    }

    fun checkMessage(text: String): SpamResult {
        val message = text.trim()
        if (message.isEmpty()) return SpamResult.Error(ErrorReason.INVALID_INPUT, "The message is empty")
        if (!LinkFinder.containsLink(message)) return SpamResult.NoLink
        val key = "m:$message"
        cached(key)?.let { return it }
        return remember(key, call(Json.obj("message" to message)))
    }

    fun checkUrlAsync(url: String, callback: SpamCheckCallback): Future<*> = async(callback) { checkUrl(url) }

    fun checkMessageAsync(text: String, callback: SpamCheckCallback): Future<*> = async(callback) { checkMessage(text) }

    fun clearCache() = cache.clear()

    override fun close() {
        workers.shutdownNow()
    }

    private fun async(callback: SpamCheckCallback, work: () -> SpamResult): Future<*> = workers.submit {
        val result = try {
            work()
        } catch (e: InterruptedException) {
            return@submit
        } catch (e: Exception) {
            SpamResult.Error(ErrorReason.UNKNOWN, e.message ?: e.javaClass.simpleName)
        }
        callbacks.execute { callback.onResult(result) }
    }

    private fun cached(key: String): SpamResult? {
        val entry = cache[key] ?: return null
        if (entry.expiresAt > System.currentTimeMillis()) return entry.result
        cache.remove(key, entry)
        return null
    }

    private fun remember(key: String, result: SpamResult): SpamResult {
        if (result !is SpamResult.Error && config.cacheMinutes > 0) {
            cache[key] = Entry(result, System.currentTimeMillis() + config.cacheMinutes * 60_000L)
        }
        return result
    }

    private fun call(body: String): SpamResult {
        var result = requestOnce(body)
        var attempt = 0
        while (attempt < config.maxRetries && worthRetrying(result)) {
            attempt++
            Thread.sleep(RETRY_DELAY_MILLIS * attempt)
            result = requestOnce(body)
        }
        return result
    }

    private fun worthRetrying(result: SpamResult): Boolean =
        result is SpamResult.Error && (
            result.reason == ErrorReason.NETWORK ||
                result.reason == ErrorReason.TIMEOUT ||
                result.httpStatus in RETRY_STATUSES
            )

    private fun requestOnce(body: String): SpamResult {
        val headers = mapOf(
            "x-api-key" to config.apiKey,
            "Content-Type" to "application/json",
            "Accept" to "application/json"
        )
        val response = try {
            transport.post(config.apiUrl, headers, body, config.timeoutMillis)
        } catch (e: SocketTimeoutException) {
            return SpamResult.Error(ErrorReason.TIMEOUT, "The spam service didn't answer within ${config.timeoutMillis / 1000} seconds")
        } catch (e: IOException) {
            return SpamResult.Error(ErrorReason.NETWORK, "Could not reach the spam service: ${e.message ?: e.javaClass.simpleName}")
        }
        return interpret(response.code, response.body)
    }

    private companion object {
        private val THREADS = AtomicInteger()
        private val VERDICT_KEYS = listOf("spam_website", "spam_message", "is_spam", "spam")
        private val RETRY_STATUSES = setOf(502, 503, 504)
        const val RETRY_DELAY_MILLIS = 2_000L

        fun interpret(code: Int, body: String): SpamResult {
            val json = Json.parseObject(body)
            if (json != null) {
                for (key in VERDICT_KEYS) {
                    val verdict = json[key]
                    if (verdict is Boolean) {
                        val description = text(json["description"])
                        return if (verdict) SpamResult.Spam(text(json["spam_category"]), description) else SpamResult.Safe(description)
                    }
                }
            }
            val apiMessage = json?.let { text(it["message"]) ?: text(it["detail"]) ?: text(it["error"]) }
            val lower = apiMessage?.lowercase() ?: ""
            return when {
                lower.contains("does not contain any url") -> SpamResult.NoLink
                lower.contains("invalid api key") || code == 401 || code == 403 ->
                    SpamResult.Error(ErrorReason.INVALID_API_KEY, apiMessage ?: "API key not accepted", code)
                lower.contains("insufficient balance") || code == 402 ->
                    SpamResult.Error(ErrorReason.NO_BALANCE, apiMessage ?: "The API key has no balance left", code)
                code == 504 || lower.contains("timed out") ->
                    SpamResult.Error(ErrorReason.TIMEOUT, apiMessage ?: "The spam service timed out", code)
                code >= 500 ->
                    SpamResult.Error(ErrorReason.SERVER, apiMessage ?: "The spam service failed (HTTP $code)", code)
                else ->
                    SpamResult.Error(ErrorReason.UNKNOWN, apiMessage ?: "Unexpected response (HTTP $code)", code)
            }
        }

        private fun text(value: Any?): String? = (value as? String)?.trim()?.takeIf { it.isNotEmpty() }
    }
}
