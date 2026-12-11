package com.offlinebible.app.data.esv

import com.offlinebible.app.data.remote.Http
import com.offlinebible.app.data.remote.HttpException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

class EsvException(message: String) : Exception(message)

/**
 * Calls Crossway's ESV API (https://api.esv.org). Each user supplies their own key: the API
 * terms forbid sharing or publishing a key, so none is built into the app.
 */
class EsvClient {
    suspend fun passageText(apiKey: String, query: String, forCompare: Boolean = false): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) throw EsvException("Add your ESV API key in Translations to read the ESV.")
        val params = linkedMapOf(
            "q" to query,
            "include-passage-references" to "false",
            "include-verse-numbers" to (!forCompare).toString(),
            "include-first-verse-numbers" to (!forCompare).toString(),
            "include-footnotes" to "false",
            "include-headings" to (!forCompare).toString(),
            "include-short-copyright" to "true",
            "include-selahs" to "true",
            "indent-using" to "space",
            "indent-paragraphs" to "2",
            "indent-poetry" to "true",
            "indent-poetry-lines" to "4",
            "line-length" to "0",
        )
        val url = "https://api.esv.org/v3/passage/text/?" +
            params.entries.joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8") }
        val body = try {
            Http.getText(url, mapOf("Authorization" to "Token ${apiKey.trim()}"))
        } catch (e: HttpException) {
            throw EsvException(
                when (e.code) {
                    401, 403 -> "The ESV API rejected your key. Check it in Translations."
                    429 -> "The ESV API limit was reached (60 a minute, 1,000 an hour, 5,000 a day). Try again later."
                    else -> "The ESV API returned an error (${e.code})."
                }
            )
        }
        val passages = JSONObject(body).optJSONArray("passages")
        if (passages == null || passages.length() == 0) throw EsvException("The ESV API returned no text for $query.")
        (0 until passages.length()).joinToString("\n\n") { passages.getString(it) }
    }
}
