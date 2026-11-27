package com.nusha.okuyucu.data

import com.artifex.mupdf.fitz.Document
import com.artifex.mupdf.fitz.PDFDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Birden fazla PDF'i tek PDF'te birleştirir; notlar, işaretler ve vurgular da taşınır. */
class Merger(private val store: Store, private val importer: Importer) {

    suspend fun merge(docIds: List<String>, title: String, category: Category, folderId: String?): String? = withContext(Dispatchers.IO) {
        val tmp = File(store.docsDir, "merge-${System.nanoTime()}.pdf")
        val offsets = mutableListOf<Pair<String, Int>>()
        try {
            val dst = PDFDocument()
            var offset = 0
            for (id in docIds) {
                val src = Document.openDocument(store.fileFor(id).absolutePath)
                val pdf = src.asPDF()
                if (pdf == null) { src.destroy(); continue }
                val n = pdf.countPages()
                for (i in 0 until n) dst.graftPage(-1, pdf, i)
                offsets += id to offset
                offset += n
                src.destroy()
            }
            if (offset == 0) { dst.destroy(); return@withContext null }
            dst.save(tmp.absolutePath, "garbage,compress")
            dst.destroy()
            val newId = importer.importFile(tmp, title, category, folderId) ?: return@withContext null
            // Notları ve işaretleri yeni belgeye taşı
            val s = store.state.value
            var merged = s.dataOf(newId)
            for ((id, off) in offsets) {
                val d = s.dataOf(id)
                val pages = s.docs[id]?.pageCount ?: 0
                merged = merged.copy(
                    bookmarks = merged.bookmarks + d.bookmarks.map { it + off },
                    pageTags = merged.pageTags + d.pageTags.mapKeys { it.key + off },
                    notes = merged.notes + d.notes.map { it.copy(id = Store.newId(), page = it.page + off) },
                    highlights = merged.highlights + d.highlights.map { it.copy(id = Store.newId(), page = it.page + off) },
                    ink = merged.ink + d.ink.map { it.copy(id = Store.newId(), page = it.page + off) },
                    masks = merged.masks + d.masks.map { it.copy(id = Store.newId(), page = it.page + off) },
                    rotations = merged.rotations + (0 until pages).mapNotNull { p ->
                        val r = d.rotationOf(p); if (r != 0) (p + off) to r else null
                    }.toMap(),
                )
            }
            store.update { it.copy(data = it.data + (newId to merged)) }
            newId
        } catch (e: Exception) {
            null
        } finally {
            tmp.delete()
        }
    }
}
