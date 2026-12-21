package com.spamcheck.app

import android.content.Context
import com.spamcheck.sdk.SpamResult
import java.security.MessageDigest

internal class ResultStore(context: Context) {

    private val prefs = context.getSharedPreferences("spamcheck-results", Context.MODE_PRIVATE)

    fun get(body: String, isWebsite: Boolean = false): SpamResult? {
        val saved = prefs.getString(keyFor(body, isWebsite), null) ?: return null
        val parts = saved.split(SEPARATOR, limit = 2)
        return when (parts[0]) {
            SPAM -> SpamResult.Spam(parts.getOrNull(1)?.takeIf { it.isNotEmpty() }, null)
            SAFE -> SpamResult.Safe(null)
            NO_LINK -> SpamResult.NoLink
            else -> null
        }
    }

    fun put(body: String, result: SpamResult, isWebsite: Boolean = false) {
        val value = when (result) {
            is SpamResult.Spam -> SPAM + SEPARATOR + result.category.orEmpty()
            is SpamResult.Safe -> SAFE
            is SpamResult.NoLink -> NO_LINK
            is SpamResult.Error -> return
        }
        prefs.edit().putString(keyFor(body, isWebsite), value).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun keyFor(body: String, isWebsite: Boolean): String =
        MessageDigest.getInstance("SHA-256").digest(((if (isWebsite) "url:" else "msg:") + body).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private companion object {
        const val SEPARATOR = "|"
        const val SPAM = "spam"
        const val SAFE = "safe"
        const val NO_LINK = "nolink"
    }
}
