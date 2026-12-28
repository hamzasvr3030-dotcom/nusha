package com.nusha.okuyucu.eco

import android.content.Context
import com.nusha.okuyucu.App
import kopru.sync.Table
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

/**
 * Nüsha → Köprü (yalnızca gönderim; Claude okur):
 *  - nusha/notes: kütüphanedeki belgelerin notları ve vurguları (belge adı, ders klasörü, sayfa, metin)
 *  - nusha/reading: okuma oturumları (gün, belge, ders, başlangıç, dakika)
 * PDF dosyaları, çizimler, ses kayıtları ve kartlar gönderilmez.
 */
private fun sigPrefs(ctx: Context) = ctx.getSharedPreferences("kopru_nusha", Context.MODE_PRIVATE)

/** Notların düzenlenme zamanı tutulmadığı için içerik değişince "updated" şimdi olur (imza karşılaştırması). */
private fun stamp(ctx: Context, id: String, sig: Int, created: Long): Long {
    val sp = sigPrefs(ctx)
    val old = sp.getString(id, null)?.split('|')
    if (old != null && old[0].toIntOrNull() == sig) return old[1].toLong()
    val t = if (old == null) maxOf(created, 1L) else System.currentTimeMillis()
    sp.edit().putString(id, "$sig|$t").apply()
    return t
}

class KopruNushaNotes(private val ctx: Context) : Table {
    override val path = "nusha/notes"
    override val pushOnly = true

    override suspend fun local(): List<JSONObject> {
        val s = App.store.state.value
        val folders = s.folders.associate { it.id to it.name }
        val out = ArrayList<JSONObject>()
        val seen = HashSet<String>()
        for ((docId, doc) in s.docs) {
            if (!doc.inLibrary) continue
            val d = s.data[docId] ?: continue
            val folder = doc.folderId?.let(folders::get).orEmpty()
            fun row(kind: String, id: String, page: Int, text: String, note: String, created: Long) {
                val rid = "$kind:$docId:$id".take(80)
                seen += rid
                val up = stamp(ctx, rid, (doc.title + folder + page + text + note).hashCode(), created)
                out += JSONObject().put("id", rid).put("created", created).put("updated", up).put("doc", doc.title).put("folder", folder)
                    .put("page", page + 1).put("kind", if (kind == "n") "not" else "vurgu").put("text", text.take(20_000)).put("note", note.take(20_000)).put("source", "nusha")
            }
            d.notes.forEach { row("n", it.id, it.page, "", it.text, it.createdAt) }
            d.highlights.forEach { row("h", it.id, it.page, it.text, "", it.createdAt) }
        }
        // silinen notların imzalarını temizle
        sigPrefs(ctx).let { sp -> val e = sp.edit(); sp.all.keys.filter { (it.startsWith("n:") || it.startsWith("h:")) && it !in seen }.forEach { e.remove(it) }; e.apply() }
        return out
    }

    override suspend fun apply(rows: List<JSONObject>) {}
}

class KopruNushaReading(private val ctx: Context) : Table {
    override val path = "nusha/reading"
    override val pushOnly = true
    override val sendDeletes = false   // telefonda en fazla 600 oturum tutulur; eskiler sunucuda kalır

    override suspend fun local(): List<JSONObject> {
        val arr = runCatching { JSONArray(ctx.getSharedPreferences("eco_readlog", Context.MODE_PRIVATE).getString("log", "[]")) }.getOrDefault(JSONArray())
        val zone = ZoneId.systemDefault()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.optLong("secs") >= 60 }.map { o ->
            val start = o.optLong("start"); val end = o.optLong("end", start)
            JSONObject().put("id", "r:$start").put("created", start).put("updated", maxOf(end, start, 1L))
                .put("day", Instant.ofEpochMilli(start).atZone(zone).toLocalDate().toString())
                .put("doc", o.optString("title")).put("folder", o.optString("course")).put("start", start).put("minutes", o.optLong("secs") / 60).put("source", "nusha")
        }
    }

    override suspend fun apply(rows: List<JSONObject>) {}
}

/**
 * Formül kartları → Köprü (yalnızca gönderim): soru = ön yüz, cevap = PDF'te kesilen alanın metni
 * (MuPDF ile bir kez çıkarılır ve önbelleğe alınır), belge, ders klasörü, sayfa, sonraki tekrar günü.
 */
class KopruNushaCards(private val ctx: Context) : Table {
    override val path = "nusha/cards"
    override val pushOnly = true

    private val ans = ctx.getSharedPreferences("kopru_nusha_ans", Context.MODE_PRIVATE)

    suspend fun answer(c: com.nusha.okuyucu.data.FlashCard): String {
        if (c.back.isNotBlank()) return c.back
        ans.getString(c.id, null)?.let { return it }
        val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val f = App.store.fileFor(c.docId)
                if (!f.exists() || c.rect.size < 4) return@runCatching ""
                val pdf = com.nusha.okuyucu.pdf.PdfDoc.open(f, java.io.File(App.store.metaDir, "${c.docId}.meta"))
                try { pdf.selection(c.page, c.rect[0], c.rect[1], c.rect[2], c.rect[3])?.text.orEmpty() } finally { pdf.close() }
            }.getOrDefault("")
        }.replace(Regex("\\s+"), " ").trim().take(20_000)
        ans.edit().putString(c.id, text).apply()
        return text
    }

    override suspend fun local(): List<JSONObject> {
        val s = App.store.state.value
        val folders = s.folders.associate { it.id to it.name }
        val zone = ZoneId.systemDefault()
        return s.cards.map { c ->
            val doc = s.docs[c.docId]
            val due = if (c.due > 0) Instant.ofEpochMilli(c.due).atZone(zone).toLocalDate().toString() else null
            val a = answer(c)
            val up = stamp(ctx, "k:${c.id}".take(80), (c.title + a + due + c.state).hashCode(), c.createdAt)
            JSONObject().put("id", "k:${c.id}".take(80)).put("created", maxOf(c.createdAt, 1L)).put("updated", up)
                .put("doc", doc?.title.orEmpty()).put("folder", doc?.folderId?.let(folders::get).orEmpty()).put("page", c.page + 1)
                .put("question", c.title.take(1000)).put("answer", a).put("due", due ?: JSONObject.NULL).put("state", c.state).put("source", "nusha")
        }
    }

    override suspend fun apply(rows: List<JSONObject>) {}
}
