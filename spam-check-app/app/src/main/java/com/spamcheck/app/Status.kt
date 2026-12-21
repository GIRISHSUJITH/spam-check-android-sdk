package com.spamcheck.app

import com.spamcheck.sdk.ErrorReason
import com.spamcheck.sdk.SpamResult

internal data class StatusLook(
    val label: String,
    val icon: String,
    val textColor: Int,
    val pillColor: Int,
    val iconColor: Int,
    val iconBackground: Int,
    val highlight: Boolean
)

internal fun lookFor(result: SpamResult?): StatusLook = when (result) {
    null -> StatusLook("Checking…", "…", Palette.MUTED, Palette.NEUTRAL_BG, Palette.MUTED, Palette.NEUTRAL_BG, false)
    is SpamResult.Spam -> StatusLook(
        "Spam" + (result.category?.let { " · $it" } ?: ""), "!",
        Palette.WHITE, Palette.SPAM, Palette.SPAM, Palette.SPAM_BG, true
    )
    is SpamResult.Safe -> StatusLook("Not spam", "✓", Palette.SAFE, Palette.SAFE_BG, Palette.SAFE, Palette.SAFE_BG, false)
    is SpamResult.NoLink -> StatusLook("No link · not checked", "–", Palette.MUTED, Palette.NEUTRAL_BG, Palette.MUTED, Palette.NEUTRAL_BG, false)
    is SpamResult.Error -> StatusLook(
        errorText(result.reason) + " · tap to retry", "?",
        Palette.CAUTION, Palette.CAUTION_BG, Palette.CAUTION, Palette.CAUTION_BG, false
    )
}

internal fun errorText(reason: ErrorReason): String = when (reason) {
    ErrorReason.INVALID_API_KEY -> "API key not accepted"
    ErrorReason.NO_BALANCE -> "No API balance left"
    ErrorReason.TIMEOUT -> "Timed out"
    ErrorReason.NETWORK -> "No internet"
    ErrorReason.SERVER -> "Service error"
    ErrorReason.INVALID_INPUT -> "Not valid"
    ErrorReason.UNKNOWN -> "Couldn't check"
}
