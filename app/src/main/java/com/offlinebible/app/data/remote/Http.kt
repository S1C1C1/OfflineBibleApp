package com.offlinebible.app.data.remote

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int, message: String) : IOException(message)

object Http {
    private const val USER_AGENT = "OfflineBible-Android/0.1"

    /** Opens a GET request; the caller must close the stream. */
    fun open(url: String, headers: Map<String, String> = emptyMap()): Pair<InputStream, Long> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.setRequestProperty("Accept", "application/json")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        val code = conn.responseCode
        if (code !in 200..299) {
            val body = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
            conn.disconnect()
            throw HttpException(code, "HTTP $code ${body.take(200)}")
        }
        return conn.inputStream to conn.contentLengthLong
    }

    fun getText(url: String, headers: Map<String, String> = emptyMap()): String =
        open(url, headers).first.use { it.bufferedReader().readText() }
}
