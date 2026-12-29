package com.nusha.okuyucu.ui.reader

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Recording
import com.nusha.okuyucu.data.Store
import java.io.File

/**
 * Ses kaydıyla senkron not: ders kaydı sürerken yazılan not ve çizimler kaydın o anını saklar;
 * nota dokununca kayıt o saniyeden çalar.
 */
object AudioNotes {
    var recId by mutableStateOf<String?>(null)
        private set
    var recDoc by mutableStateOf<String?>(null)
        private set
    var startedAt = 0L; private set
    private var ad = ""
    var elapsed by mutableLongStateOf(0L)
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    var playing by mutableStateOf<String?>(null)
        private set

    fun dir(c: Context) = File(c.filesDir, "rec").apply { mkdirs() }
    fun file(c: Context, id: String) = File(dir(c), "$id.m4a")

    /** Kayıt sürüyorsa (kayıt kimliği, kaydın o anı). */
    fun current(docId: String): Pair<String, Long>? = recId?.takeIf { recDoc == docId }?.let { it to (System.currentTimeMillis() - startedAt) }

    fun start(c: Context, docId: String, baslik: String = ""): Boolean {
        if (recId != null) return false
        val id = Store.newId()
        return runCatching {
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64_000); r.setAudioSamplingRate(32_000)
            r.setOutputFile(file(c, id).absolutePath)
            r.prepare(); r.start()
            recorder = r; recId = id; recDoc = docId; startedAt = System.currentTimeMillis(); elapsed = 0; ad = baslik
            KayitServisi.basla(c)
            true
        }.getOrElse { recorder?.release(); recorder = null; false }
    }

    fun stop(c: Context) {
        val id = recId ?: return
        val doc = recDoc ?: return
        runCatching { recorder?.stop() }
        recorder?.release(); recorder = null; KayitServisi.bitir(c)
        val dur = System.currentTimeMillis() - startedAt
        recId = null; recDoc = null
        val title = (ad.ifBlank { App.store.state.value.docs[doc]?.title ?: "Ders" }) + " · " + java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale("tr")).format(java.util.Date(startedAt))
        App.store.update { it.copy(recordings = it.recordings + Recording(id, doc, startedAt, dur, title)) }
        App.toast("Ders kaydı kaydedildi · ${fmt(dur)}")
    }

    fun play(c: Context, id: String, ms: Long) {
        val f = file(c, id)
        if (!f.exists()) { App.toast("Kayıt dosyası bulunamadı"); return }
        stopPlay()
        runCatching {
            val p = MediaPlayer()
            p.setDataSource(f.absolutePath); p.prepare(); p.seekTo((ms - 2000).coerceAtLeast(0).toInt()); p.start()
            p.setOnCompletionListener { stopPlay() }
            player = p; playing = id
        }.onFailure { App.toast("Kayıt çalınamadı") }
    }

    fun stopPlay() { runCatching { player?.stop() }; player?.release(); player = null; playing = null }

    fun delete(c: Context, id: String) {
        file(c, id).delete(); com.nusha.okuyucu.data.Ek.sesYaz(id, null)
        App.store.update { s ->
            s.copy(recordings = s.recordings.filterNot { it.id == id },
                data = s.data.mapValues { (_, d) -> d.copy(notes = d.notes.map { if (it.recId == id) it.copy(recId = null, recMs = 0) else it }, ink = d.ink.map { if (it.recId == id) it.copy(recId = null, recMs = 0) else it }) })
        }
    }

    fun fmt(ms: Long): String { val s = ms / 1000; return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60) }
}
