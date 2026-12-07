package com.nusha.okuyucu.eco

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Exam
import com.nusha.okuyucu.data.LibraryState
import com.nusha.okuyucu.data.SavedWord
import com.nusha.okuyucu.data.Study
import org.json.JSONArray
import org.json.JSONObject

/**
 * Nüsha'nın ekosistem bağları (internet kullanmaz, yalnızca ekosistem imzalı uygulamalar):
 *  - Rota: hazırlık planı görev olarak (addTasks), Pomodoro odak oturumları (focus).
 *  - Rota içe aktarma: content://com.nusha.okuyucu.eco · call("plan") → json.
 *  - Ortak Kelimelerim: content://com.nusha.okuyucu.words (Kadraj ve Çevir Bak ile).
 *  - Çevir Bak: seçili metni çevir (ACTION_PROCESS_TEXT).
 */
object Eco {
    const val ROTA = "com.rota.app"
    const val CEVIR = "com.hamza.cevirbak2"
    private val rotaUri = Uri.parse("content://$ROTA.eco")

    fun installed(ctx: Context, p: String) = runCatching { ctx.packageManager.getPackageInfo(p, 0); true }.getOrDefault(false)
    fun rotaReady(ctx: Context) = ctx.packageManager.resolveContentProvider("$ROTA.eco", 0) != null

    /** Hazırlık planının görev JSON'u (Rota'nın addTasks biçimi). */
    fun planJson(s: LibraryState, exams: List<Exam> = s.exams.filter { it.day >= Study.today() }): JSONArray {
        val arr = JSONArray()
        exams.forEach { e ->
            val course = Study.folderName(s, e.folderId)
            Study.plan(s, e).forEach { it ->
                val title = when (it.kind) {
                    "okuma" -> "$course: ${it.title} s. ${it.from}–${it.to}"
                    "tekrar" -> "$course: aralıklı tekrar"
                    else -> "$course: ${it.title}"
                }
                arr.put(JSONObject().put("title", title).put("date", it.day).put("time", -1).put("estMin", it.minutes)
                    .put("tags", JSONArray(listOf("ders", "nüsha"))).put("source", "nusha:${e.id}:${it.day}:${it.docId}:${it.from}:${it.kind}")
                    .put("course", course).put("exam", "${e.kind} · ${Study.dayLabel(e.day)}")
                    .put("desc", "Nüsha hazırlık planı · ${e.title}")
                    .put("link", if (it.docId.isNotBlank()) "nusha://open?doc=${it.docId}&page=${it.from - 1}" else "nusha://review"))
            }
        }
        return arr
    }

    /** Planı Rota'ya görev olarak gönder; eklenen görev sayısını döndürür (-1: Rota yok). */
    fun sendPlan(ctx: Context, exam: Exam): Int {
        if (!rotaReady(ctx)) return -1
        val b = runCatching { ctx.contentResolver.call(rotaUri, "addTasks", null, Bundle().apply { putString("json", planJson(App.store.state.value, listOf(exam)).toString()) }) }.getOrNull()
        return b?.getInt("count", 0) ?: 0
    }

    /** Pomodoro çalışma turu bitince Rota'nın odak geçmişine yaz. */
    fun logFocus(ctx: Context, minutes: Int, title: String) {
        if (minutes <= 0 || !App.settings.value.pomoToRota || !rotaReady(ctx)) return
        Thread { runCatching { ctx.contentResolver.call(rotaUri, "focus", null, Bundle().apply { putInt("minutes", minutes); putString("title", title) }) } }.start()
    }

    /** Seçili metni Çevir Bak ile çevir. Yüklü değilse false. */
    fun translate(ctx: Context, text: String): Boolean {
        val i = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, text).putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
            .setPackage(CEVIR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (i.resolveActivity(ctx.packageManager) == null) return false
        return runCatching { ctx.startActivity(i); true }.getOrDefault(false)
    }
}

/** content://com.nusha.okuyucu.eco — Rota'nın "Nüsha sınav planını içe aktar" kapısı. */
class EcoProvider : ContentProvider() {
    override fun onCreate() = true
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (callingPackage != ctx.packageName && !kasa.sdk.KasaSdk.trusted(ctx, callingPackage)) throw SecurityException("Ekosistem dışı uygulama")
        val s = App.store.state.value
        return when (method) {
            "plan" -> Bundle().apply { putString("json", Eco.planJson(s).toString()) }
            "exams" -> Bundle().apply {
                val arr = org.json.JSONArray()
                s.exams.filter { it.day >= Study.today() }.sortedBy { it.day }.forEach { e ->
                    arr.put(org.json.JSONObject().put("name", "${Study.folderName(s, e.folderId)} ${e.kind}".trim()).put("day", e.day).put("title", e.title))
                }
                putString("json", arr.toString())
            }
            // [{start, minutes, course, title}]: Açık Defter çalışma bloğunu "yapıldı" saymak için
            "focusLog" -> Bundle().apply {
                val (a, b) = arg?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.let { (it.getOrNull(0) ?: 0L) to (it.getOrNull(1) ?: Long.MAX_VALUE) } ?: (0L to Long.MAX_VALUE)
                putString("json", ReadLog.json(ctx, a, b))
            }
            "today" -> Bundle().apply {
                val due = Study.dueCards(s).size
                putInt("due", due); putInt("wrongs", Study.dueWrongs(s).size)
                putInt("minutes", ((s.days[com.nusha.okuyucu.data.Store.today()]?.seconds ?: 0) / 60).toInt())
                Study.nextExam(s)?.let { e -> putString("exam", "${Study.folderName(s, e.folderId)} · ${e.kind}"); putLong("examDay", e.day); putInt("prep", Study.prep(s, e.folderId).percent) }
            }
            else -> null
        }
    }
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

/**
 * Ortak Kelimelerim: content://com.nusha.okuyucu.words
 *  query → word, meaning, source, createdAt · insert(word, meaning, source) · delete(selection = kelime)
 * Nüsha sahibidir; Kadraj ve Çevir Bak aynı listeyi okur ve yazar.
 */
class WordsProvider : ContentProvider() {
    override fun onCreate() = true
    private fun guard() { val c = context!!; if (callingPackage != c.packageName && !kasa.sdk.KasaSdk.trusted(c, callingPackage)) throw SecurityException("Ekosistem dışı uygulama") }
    private fun src(w: SavedWord) = w.docId?.takeIf { it.startsWith("src:") }?.removePrefix("src:") ?: "nusha"

    override fun query(uri: Uri, p: Array<out String>?, sel: String?, a: Array<out String>?, o: String?): Cursor {
        guard()
        val c = MatrixCursor(arrayOf("word", "meaning", "source", "createdAt"))
        App.store.state.value.words.sortedByDescending { it.createdAt }.forEach { c.addRow(arrayOf<Any>(it.word, it.meaning, src(it), it.createdAt)) }
        return c
    }
    override fun insert(uri: Uri, v: ContentValues?): Uri? {
        guard()
        val word = v?.getAsString("word")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val meaning = v.getAsString("meaning") ?: ""
        val source = v.getAsString("source") ?: callingPackage ?: "eco"
        App.store.update { s ->
            if (s.words.any { it.word.equals(word, true) }) s.copy(words = s.words.map { if (it.word.equals(word, true) && it.meaning.isBlank()) it.copy(meaning = meaning) else it })
            else s.copy(words = s.words + SavedWord(word, meaning, "src:$source", System.currentTimeMillis()))
        }
        App.store.saveNow()
        return Uri.withAppendedPath(uri, Uri.encode(word))
    }
    override fun delete(uri: Uri, sel: String?, a: Array<out String>?): Int {
        guard()
        val w = sel ?: uri.lastPathSegment ?: return 0
        var n = 0
        App.store.update { s -> val k = s.words.filterNot { it.word.equals(w, true) }; n = s.words.size - k.size; s.copy(words = k) }
        App.store.saveNow(); return n
    }
    override fun getType(uri: Uri) = "vnd.android.cursor.dir/vnd.nusha.word"
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}


/** Okuma oturumları (başlangıç, süre, ders klasörü): ara verilmeden okunan süreler tek oturumda birleşir. */
object ReadLog {
    private const val PREF = "eco_readlog"
    @Synchronized fun add(ctx: android.content.Context, docId: String, course: String, title: String, seconds: Long) {
        val sp = ctx.getSharedPreferences(PREF, android.content.Context.MODE_PRIVATE)
        val arr = runCatching { org.json.JSONArray(sp.getString("log", "[]")) }.getOrDefault(org.json.JSONArray())
        val now = System.currentTimeMillis()
        val last = if (arr.length() > 0) arr.getJSONObject(arr.length() - 1) else null
        if (last != null && last.optString("doc") == docId && now - last.optLong("end") < 5 * 60_000L) {
            last.put("end", now).put("secs", last.optLong("secs") + seconds)
        } else {
            arr.put(org.json.JSONObject().put("doc", docId).put("course", course).put("title", title).put("start", now - seconds * 1000).put("end", now).put("secs", seconds))
        }
        val keep = org.json.JSONArray(); val from = (arr.length() - 600).coerceAtLeast(0)
        for (i in from until arr.length()) keep.put(arr.get(i))
        sp.edit().putString("log", keep.toString()).apply()
    }
    fun json(ctx: android.content.Context, a: Long, b: Long): String {
        val arr = runCatching { org.json.JSONArray(ctx.getSharedPreferences(PREF, android.content.Context.MODE_PRIVATE).getString("log", "[]")) }.getOrDefault(org.json.JSONArray())
        val out = org.json.JSONArray()
        for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); val st = o.optLong("start")
            if (st in a..b && o.optLong("secs") >= 60) out.put(org.json.JSONObject().put("start", st).put("minutes", o.optLong("secs") / 60).put("course", o.optString("course")).put("title", o.optString("title"))) }
        return out.toString()
    }
}
