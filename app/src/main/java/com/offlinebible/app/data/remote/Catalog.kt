package com.offlinebible.app.data.remote

import org.json.JSONObject

/** A translation that can be downloaded from the Free Use Bible API (bible.helloao.org). */
data class CatalogTranslation(
    val id: String,
    val name: String,
    val englishName: String,
    val shortName: String,
    val language: String,
    val languageName: String,
    val licenseUrl: String?,
    val licenseSummary: String,
    val numberOfBooks: Int,
    val verseCount: Int,
    val completeUrl: String,
)

object Catalog {
    const val BASE = "https://bible.helloao.org"

    fun fetch(): List<CatalogTranslation> {
        val root = JSONObject(Http.getText("$BASE/api/available_translations.json"))
        val arr = root.getJSONArray("translations")
        return (0 until arr.length()).map { i ->
            val t = arr.getJSONObject(i)
            val lic = t.optJSONObject("license")
            CatalogTranslation(
                id = t.getString("id"),
                name = t.optString("name"),
                englishName = t.optString("englishName", t.optString("name")),
                shortName = t.optString("shortName", t.getString("id")),
                language = t.optString("language"),
                languageName = t.optString("languageEnglishName", t.optString("languageName", t.optString("language"))),
                licenseUrl = t.optString("licenseUrl").takeIf { it.isNotBlank() && it != "null" },
                licenseSummary = summarize(lic),
                numberOfBooks = t.optInt("numberOfBooks"),
                verseCount = t.optInt("totalNumberOfVerses"),
                completeUrl = BASE + t.getString("completeTranslationApiLink"),
            )
        }
    }

    private fun summarize(lic: JSONObject?): String {
        if (lic == null) return "See license"
        if (lic.optBoolean("publicDomain")) return "Public domain"
        val parts = mutableListOf<String>()
        if (lic.optString("attribution") == "required") parts += "attribution required"
        if (lic.optString("commercialUse") == "not-allowed") parts += "non-commercial"
        if (lic.optString("derivatives") == "not-allowed") parts += "no derivatives"
        return if (parts.isEmpty()) "Free to use" else "Free to use: " + parts.joinToString(", ")
    }
}
