package com.nusha.okuyucu.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class DictSense(val meaning: String, val kind: String?, val example: String?)
data class DictEntry(val word: String, val origin: String?, val senses: List<DictSense>)

sealed interface DictResult {
    data class Found(val query: String, val entries: List<DictEntry>, val fromCache: Boolean) : DictResult
    data class NotFound(val query: String) : DictResult
    data class Offline(val query: String) : DictResult
}

/**
 * TDK Güncel Türkçe Sözlük araması. Kelime seçildiği anda TDK'dan sorgulanır,
 * sonuç telefona kaydedilir; aynı kelime sonra internetsiz de açılır.
 */
class Dictionary(context: Context) {
    private val TR = Locale("tr", "TR")
    private val cacheDir = File(context.filesDir, "tdk").apply { mkdirs() }

    fun normalize(raw: String): String =
        raw.trim().lowercase(TR)
            .replace(Regex("^[^\\p{L}]+|[^\\p{L}]+$"), "")
            .replace(Regex("['’].*$"), "") // "Türkiye'nin" -> "türkiye"
            .split(Regex("\\s+")).firstOrNull().orEmpty()

    /** Kelimeyi ve gerekirse eklerinden arındırılmış hâllerini dener. */
    suspend fun lookup(raw: String): DictResult = withContext(Dispatchers.IO) {
        val word = normalize(raw)
        if (word.length < 2) return@withContext DictResult.NotFound(raw.trim())
        val candidates = buildList {
            add(word)
            var w = word
            while (w.length > 3 && size < 8) { w = w.dropLast(1); add(w) }
        }
        var offline = false
        for (c in candidates) {
            when (val r = fetch(c)) {
                is FetchResult.Ok -> return@withContext DictResult.Found(c, r.entries, r.cached)
                FetchResult.Missing -> continue
                FetchResult.NoNet -> { offline = true; break }
            }
        }
        if (offline) DictResult.Offline(word) else DictResult.NotFound(word)
    }

    private sealed interface FetchResult {
        data class Ok(val entries: List<DictEntry>, val cached: Boolean) : FetchResult
        data object Missing : FetchResult
        data object NoNet : FetchResult
    }

    private fun fetch(word: String): FetchResult {
        val f = File(cacheDir, word.hashCode().toUInt().toString() + "_" + word.length + ".json")
        if (f.exists()) {
            val txt = f.readText()
            return if (txt == "MISSING") FetchResult.Missing else runCatching { FetchResult.Ok(parse(txt), true) }.getOrDefault(FetchResult.Missing)
        }
        val body = try {
            val url = URL("https://sozluk.gov.tr/gts?ara=" + URLEncoder.encode(word, "UTF-8"))
            val con = url.openConnection() as HttpURLConnection
            con.connectTimeout = 7000; con.readTimeout = 9000
            con.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Nusha/1.0")
            con.setRequestProperty("Accept", "application/json")
            con.inputStream.bufferedReader().use { it.readText() }.also { con.disconnect() }
        } catch (e: Exception) {
            return FetchResult.NoNet
        }
        val trimmed = body.trim()
        if (!trimmed.startsWith("[")) { f.writeText("MISSING"); return FetchResult.Missing }
        val entries = runCatching { parse(trimmed) }.getOrDefault(emptyList())
        if (entries.isEmpty()) { f.writeText("MISSING"); return FetchResult.Missing }
        f.writeText(trimmed)
        return FetchResult.Ok(entries, false)
    }

    private fun parse(json: String): List<DictEntry> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val senses = o.optJSONArray("anlamlarListe")?.let { a ->
                (0 until a.length()).map { k ->
                    val s = a.getJSONObject(k)
                    val kind = s.optJSONArray("ozelliklerListe")?.let { oz ->
                        (0 until oz.length()).joinToString(", ") { oz.getJSONObject(it).optString("tam_adi") }
                    }?.takeIf { it.isNotBlank() }
                    val ex = s.optJSONArray("orneklerListe")?.let { ol ->
                        if (ol.length() > 0) ol.getJSONObject(0).let { e ->
                            val yazar = e.optJSONArray("yazar")?.optJSONObject(0)?.optString("tam_adi")
                            e.optString("ornek") + (if (!yazar.isNullOrBlank()) " — $yazar" else "")
                        } else null
                    }
                    DictSense(s.optString("anlam"), kind, ex)
                }
            }.orEmpty()
            val origin = o.optString("lisan").takeIf { it.isNotBlank() && it != "null" }
            DictEntry(o.optString("madde"), origin, senses)
        }.filter { it.senses.isNotEmpty() }
    }

    fun summary(e: DictEntry): String = e.senses.take(2).joinToString(" · ") { it.meaning }
}
