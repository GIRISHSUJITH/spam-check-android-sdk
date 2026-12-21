package com.spamcheck.app

import com.spamcheck.sdk.SpamResult

internal class Message(val sender: String, val body: String, val time: Long, val isWebsite: Boolean = false) {
    var result: SpamResult? = null
}
