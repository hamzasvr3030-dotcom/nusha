package com.nusha.okuyucu.ui.reader

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nusha.okuyucu.pdf.PdfDoc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

/** Telefonun kendi sesiyle sayfaları sırayla okur. */
class TtsController(context: Context, private val scope: CoroutineScope) {
    var available by mutableStateOf<Boolean?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var page by mutableIntStateOf(-1)
        private set
    var rate = 1.0f
        set(v) { field = v; tts?.setSpeechRate(v) }

    private var tts: TextToSpeech? = null
    private var pdf: PdfDoc? = null
    private var onPage: ((Int) -> Unit)? = null
    private var job: Job? = null
    private var chunks: List<String> = emptyList()
    private var chunkIndex = 0
    /** Her parça için (karakter başlangıcı, satır kutusu). */
    private var chunkLines: List<List<Pair<Int, FloatArray>>> = emptyList()
    var onLine: ((Pair<Int, FloatArray>?) -> Unit)? = null
    var docId: String = ""

    /** Türkçe sesler (ses seçimi). */
    fun voices(): List<android.speech.tts.Voice> = runCatching { tts?.voices?.filter { it.locale.language == "tr" }?.sortedBy { it.name } }.getOrNull().orEmpty()
    fun setVoice(name: String) { if (name.isBlank()) return; runCatching { tts?.voices?.firstOrNull { it.name == name }?.let { tts?.voice = it } } }

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val ok = status == TextToSpeech.SUCCESS && tts?.let {
                val r = it.setLanguage(Locale("tr", "TR"))
                r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
            } == true
            available = ok
            tts?.setSpeechRate(rate)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onRangeStart(id: String?, start: Int, end: Int, frame: Int) {
                    val ci = id?.substringAfterLast("_c")?.toIntOrNull() ?: return
                    val ls = chunkLines.getOrNull(ci) ?: return
                    val hit = ls.lastOrNull { it.first <= start } ?: return
                    val p = page
                    scope.launch(Dispatchers.Main) { onLine?.invoke(p to hit.second) }
                }
                override fun onError(id: String?) {}
                override fun onDone(id: String?) {
                    scope.launch(Dispatchers.Main) { onChunkDone(id) }
                }
            })
        }
    }

    fun start(doc: PdfDoc, fromPage: Int, onPageChange: (Int) -> Unit) {
        pdf = doc
        onPage = onPageChange
        playing = true
        speakPage(fromPage)
    }

    private fun speakPage(p: Int) {
        val d = pdf ?: return
        if (p >= d.pageCount) { stop(); return }
        page = p
        onPage?.invoke(p)
        job?.cancel()
        job = scope.launch {
            val lines = if (com.nusha.okuyucu.App.settings.value.ttsLine) d.lines(p).ifEmpty { Ocr.load(docId)[p]?.map { it.text to it.rect }.orEmpty() } else emptyList()
            if (lines.isNotEmpty()) {
                // satırları birleştirip parçalara böl; her satırın parça içindeki başlangıcını sakla
                val cs = mutableListOf<String>(); val cl = mutableListOf<List<Pair<Int, FloatArray>>>()
                val sb = StringBuilder(); var cur = mutableListOf<Pair<Int, FloatArray>>()
                for ((s0, r) in lines) {
                    if (sb.length + s0.length > 700 && sb.isNotEmpty()) { cs += sb.toString(); cl += cur; sb.clear(); cur = mutableListOf() }
                    if (sb.isNotEmpty()) { if (sb.endsWith("-")) sb.setLength(sb.length - 1) else sb.append(' ') }
                    cur += sb.length to r; sb.append(s0)
                }
                if (sb.isNotBlank()) { cs += sb.toString(); cl += cur }
                chunks = cs; chunkLines = cl
            } else {
                chunks = split(clean(d.pageText(p).ifBlank { Ocr.pageText(docId, p) })); chunkLines = emptyList()
            }
            chunkIndex = 0
            if (!playing) return@launch
            if (chunks.isEmpty()) speakPage(p + 1) else speakChunk()
        }
    }

    private fun speakChunk() {
        val t = tts ?: return
        if (chunkIndex >= chunks.size) { speakPage(page + 1); return }
        t.speak(chunks[chunkIndex], TextToSpeech.QUEUE_FLUSH, null, "p${page}_c$chunkIndex")
    }

    private fun onChunkDone(id: String?) {
        if (!playing) return
        if (id != "p${page}_c$chunkIndex") return
        chunkIndex++
        speakChunk()
    }

    fun pause() { playing = false; tts?.stop() }
    fun resume() { if (pdf != null && page >= 0) { playing = true; speakChunk() } }
    fun stop() { playing = false; tts?.stop(); page = -1; job?.cancel(); onLine?.invoke(null) }
    fun skip(delta: Int) { val p = (page + delta).coerceAtLeast(0); playing = true; tts?.stop(); speakPage(p) }

    fun shutdown() { stop(); tts?.shutdown(); tts = null }

    private fun clean(s: String): String = s
        .replace(Regex("-\\n(?=\\p{Ll})"), "")       // satır sonu tirelemesi
        .replace(Regex("(?<![.!?:])\\n(?!\\n)"), " ") // satır sonlarını birleştir
        .replace(Regex("[ \\t]+"), " ")
        .trim()

    private fun split(s: String): List<String> {
        if (s.isBlank()) return emptyList()
        val out = mutableListOf<String>()
        val sentences = s.split(Regex("(?<=[.!?;:])\\s+|\\n+"))
        val sb = StringBuilder()
        for (sen in sentences) {
            if (sb.length + sen.length > 900 && sb.isNotEmpty()) { out += sb.toString(); sb.clear() }
            if (sen.length > 3500) { out += sen.chunked(3500); continue }
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(sen)
        }
        if (sb.isNotBlank()) out += sb.toString()
        return out
    }
}
