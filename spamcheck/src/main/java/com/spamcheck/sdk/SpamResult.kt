package com.spamcheck.sdk

sealed class SpamResult {

    data class Spam(val category: String?, val description: String?) : SpamResult()

    data class Safe(val description: String?) : SpamResult()

    object NoLink : SpamResult() {
        override fun toString() = "NoLink"
    }

    data class Error(val reason: ErrorReason, val message: String, val httpStatus: Int? = null) : SpamResult()

    val isSpam: Boolean get() = this is Spam

    val isSafe: Boolean get() = this is Safe

    val isError: Boolean get() = this is Error
}

enum class ErrorReason {
    INVALID_API_KEY,
    NO_BALANCE,
    TIMEOUT,
    NETWORK,
    SERVER,
    INVALID_INPUT,
    UNKNOWN
}

fun interface SpamCheckCallback {
    fun onResult(result: SpamResult)
}
