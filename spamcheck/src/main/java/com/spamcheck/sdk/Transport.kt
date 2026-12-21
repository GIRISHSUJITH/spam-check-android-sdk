package com.spamcheck.sdk

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

internal class HttpResponse(val code: Int, val body: String)

internal fun interface Transport {
    @Throws(IOException::class)
    fun post(url: String, headers: Map<String, String>, body: String, timeoutMillis: Int): HttpResponse
}

internal class HttpTransport : Transport {

    override fun post(url: String, headers: Map<String, String>, body: String, timeoutMillis: Int): HttpResponse {
        val connection = URI.create(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = minOf(timeoutMillis, 15_000)
            connection.readTimeout = timeoutMillis
            connection.doOutput = true
            connection.useCaches = false
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            val bytes = body.toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return HttpResponse(code, text)
        } finally {
            connection.disconnect()
        }
    }
}
