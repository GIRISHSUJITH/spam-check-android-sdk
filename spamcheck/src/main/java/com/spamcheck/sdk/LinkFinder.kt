package com.spamcheck.sdk

import java.net.URI

object LinkFinder {

    private val LINK = Regex(
        """(https?://|www\.)\S+|\b[a-z0-9][a-z0-9-]*(\.[a-z0-9-]+)*\.[a-z]{2,}(/\S*)?""",
        RegexOption.IGNORE_CASE
    )

    private val SCHEME = Regex("^[a-z][a-z0-9+.-]*://", RegexOption.IGNORE_CASE)

    @JvmStatic
    fun containsLink(text: String): Boolean = LINK.containsMatchIn(text)

    @JvmStatic
    fun siteRoot(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val withScheme = if (SCHEME.containsMatchIn(trimmed)) trimmed else "https://$trimmed"
        val uri = try {
            URI(withScheme)
        } catch (e: Exception) {
            return null
        }
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return null
        if (!host.contains('.') && host != "localhost") return null
        val port = if (uri.port == -1) "" else ":${uri.port}"
        return "$scheme://$host$port/"
    }
}
