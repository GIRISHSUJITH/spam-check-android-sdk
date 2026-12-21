package com.spamcheck.sdk

import java.util.concurrent.Executor

class SpamCheckConfig @JvmOverloads constructor(
    val apiKey: String = DEFAULT_API_KEY,
    val apiUrl: String = DEFAULT_API_URL,
    val timeoutMillis: Int = 60_000,
    val cacheMinutes: Int = 60,
    val maxRetries: Int = 3,
    val callbackExecutor: Executor? = null
) {
    init {
        require(apiKey.isNotBlank()) { "apiKey is required" }
        require(apiUrl.startsWith("https://") || apiUrl.startsWith("http://")) { "apiUrl must be an http(s) address" }
        require(timeoutMillis in 1_000..300_000) { "timeoutMillis must be between 1000 and 300000" }
        require(cacheMinutes >= 0) { "cacheMinutes cannot be negative" }
        require(maxRetries in 0..5) { "maxRetries must be between 0 and 5" }
    }

    companion object {
        const val DEFAULT_API_KEY = "JUhn1aoIH0p7TAzypwqUIsWBbX7ntkUXTaPm"
        const val DEFAULT_API_URL = "https://website-mule-check.mfilterit.net/api/v1/spam_check"
    }
}
