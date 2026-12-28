package com.nusha.okuyucu.data

import com.nusha.okuyucu.App
import com.nusha.okuyucu.pdf.Fitz
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Tüm kitaplıkta metin arama. Her belgenin sayfa metinleri bir kez çıkarılıp
 * files/fts/<id>.txt dosyasına yazılır (sayfalar \u000C ile ayrılır); sonraki aramalar anında olur.
 */
object FullText {
    data class Hit(val docId: String, val title: String, val page: Int, val snippet: String, val count: Int)

    private val TRL = Locale("tr")
    private val lock = Mutex()
    private val mem = HashMap<String, List<String>>()

    private fun dir() = File(App.store.docsDir.parentFile, "fts").apply { mkdirs() }
    private fun file(id: String) = File(dir(), "$id.txt")

    private fun norm(s: String) = s.lowercase(TRL).replace('­', ' ').replace(Regex("-\\s*\\n\\s*"), "").replace(Regex("\\s+"), " ")

    /** Belgenin sayfa metinleri (gerekirse çıkarılır). Taranmış (metinsiz) sayfalar boş kalır. */
    private fun pages(id: String): List<String> {
        mem[id]?.let { return it }
        val src = App.store.fileFor(id)
        val f = file(id)
        if (f.exists() && f.lastModified() >= src.lastModified()) return f.readText().split('\u000C').also { mem[id] = it }
        val out = ArrayList<String>()
        runCatching {
            val doc = Fitz.open(src)
            try {
                for (i in 0 until doc.countPages()) {
                    val p = doc.loadPage(i)
                    out += runCatching { p.toStructuredText().asText() ?: "" }.getOrDefault("")
                    p.destroy()
                }
            } finally { doc.destroy() }
        }
        f.writeText(out.joinToString("\u000C"))
        mem[id] = out
        return out
    }

    fun sayfalar(id: String): List<String> = pages(id)

    /** İndekslenmemiş belge sayısı (ilk aramanın ne kadar süreceğini göstermek için). */
    fun pending(ids: List<String>) = ids.count { id -> mem[id] == null && !file(id).exists() }

    suspend fun search(docs: List<Pair<String, String>>, query: String, onProgress: (Int, Int) -> Unit = { _, _ -> }): List<Hit> = withContext(Dispatchers.IO) {
        val q = norm(query.trim()); if (q.length < 2) return@withContext emptyList()
        lock.withLock {
            val hits = ArrayList<Hit>()
            docs.forEachIndexed { n, (id, title) ->
                onProgress(n, docs.size)
                pages(id).forEachIndexed { pi, raw ->
                    val t = norm(raw.ifBlank { com.nusha.okuyucu.ui.reader.Ocr.pageText(id, pi) })
                    var at = t.indexOf(q); if (at < 0) return@forEachIndexed
                    var c = 0; var k = at; while (k >= 0) { c++; k = t.indexOf(q, k + q.length) }
                    val a = (at - 60).coerceAtLeast(0); val b = (at + q.length + 80).coerceAtMost(t.length)
                    hits += Hit(id, title, pi, (if (a > 0) "…" else "") + t.substring(a, b).trim() + (if (b < t.length) "…" else ""), c)
                }
            }
            onProgress(docs.size, docs.size)
            hits
        }
    }

    fun forget(id: String) { mem.remove(id); file(id).delete() }
}
