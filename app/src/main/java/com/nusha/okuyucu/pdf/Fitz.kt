package com.nusha.okuyucu.pdf

import com.artifex.mupdf.fitz.Document
import com.artifex.mupdf.fitz.FileStream
import java.io.File
import java.util.zip.ZipFile

/**
 * Tüm belge türlerini MuPDF ile açar. Dosyalar uygulamada "<id>.pdf" adıyla durduğu için
 * tür, uzantıdan değil içerikten anlaşılır: PDF, Word, Excel, PowerPoint, OpenDocument,
 * EPUB, FB2, MOBI, XPS, CBZ ve düz metin. Akışkan (reflowable) belgeler telefona uygun
 * sayfa boyutunda dizilir.
 */
object Fitz {
    /** MuPDF'e verilecek tür adı (uzantı biçiminde). */
    fun magicOf(file: File): String {
        val head = ByteArray(80)
        val n = runCatching { file.inputStream().use { it.read(head) } }.getOrDefault(0)
        if (n <= 0) return "pdf"
        val s = String(head, 0, n, Charsets.ISO_8859_1)
        if (s.startsWith("%PDF")) return "pdf"
        if (s.startsWith("PK")) return zipKind(file)
        if (n >= 68 && s.substring(60, 68) == "BOOKMOBI") return "mobi"
        if (s.contains("<FictionBook") || (s.startsWith("<?xml") && runCatching { file.bufferedReader().use { r -> CharArray(1024).let { b -> String(b, 0, r.read(b)) } } }.getOrDefault("").contains("FictionBook"))) return "fb2"
        val lower = s.trimStart().lowercase()
        if (lower.startsWith("<!doctype html") || lower.startsWith("<html")) return "html"
        if (looksText(file)) return "txt"
        return "pdf"
    }

    private fun zipKind(file: File): String = runCatching {
        ZipFile(file).use { z ->
            when {
                z.getEntry("word/document.xml") != null -> "docx"
                z.getEntry("xl/workbook.xml") != null -> "xlsx"
                z.getEntry("ppt/presentation.xml") != null -> "pptx"
                z.getEntry("Contents/content.hpf") != null -> "hwpx"
                z.getEntry("[Content_Types].xml") != null && z.getEntry("Documents/1/FixedDocument.fdoc") != null -> "xps"
                z.getEntry("mimetype") != null -> {
                    val m = z.getInputStream(z.getEntry("mimetype")).bufferedReader().readText().trim()
                    when {
                        m == "application/epub+zip" -> "epub"
                        m.endsWith("opendocument.text") -> "odt"
                        m.endsWith("opendocument.spreadsheet") -> "ods"
                        m.endsWith("opendocument.presentation") -> "odp"
                        else -> "epub"
                    }
                }
                z.getEntry("META-INF/container.xml") != null -> "epub"
                else -> "cbz"
            }
        }
    }.getOrDefault("cbz")

    private fun looksText(f: File): Boolean {
        val b = ByteArray(4096); val n = f.inputStream().use { it.read(b) }
        return n > 0 && (0 until n).none { b[it] == 0.toByte() }
    }

    fun open(file: File): Document {
        val magic = magicOf(file)
        val doc = if (magic == "pdf") Document.openDocument(file.absolutePath)
        else Document.openDocument(FileStream(file.absolutePath, "r"), magic)
        if (doc.isReflowable) runCatching {
            // Ofis belgeleri asıllarına yakın görünsün diye A4'te dizilir; e-kitap/metin telefona göre.
            if (magic in OFFICE) doc.layout(595f, 842f, 11f) else doc.layout(LAYOUT_W, LAYOUT_H, LAYOUT_EM)
        }
        return doc
    }

    private val OFFICE = setOf("docx", "xlsx", "pptx", "odt", "ods", "odp", "hwpx")

    /** Akışkan belgeler için sayfa: telefona göre dar, yazı okunaklı. */
    private const val LAYOUT_W = 400f
    private const val LAYOUT_H = 640f
    private const val LAYOUT_EM = 11f

}
