package com.nusha.okuyucu.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

/** Tüm kitaplık verisini tutan, JSON dosyasına kaydeden basit depo. */
class Store(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file = File(context.filesDir, "library.json")
    private val _state = MutableStateFlow(load())
    val state: StateFlow<LibraryState> = _state.asStateFlow()
    private var saveJob: Job? = null
    var onSaved: (() -> Unit)? = null

    val docsDir: File get() = File(context.filesDir, "docs").apply { mkdirs() }
    val externalDir: File get() = File(context.cacheDir, "external").apply { mkdirs() }
    val coversDir: File get() = File(context.filesDir, "covers").apply { mkdirs() }
    val metaDir: File get() = File(context.filesDir, "meta").apply { mkdirs() }

    fun fileFor(id: String): File {
        val lib = File(docsDir, "$id.pdf")
        if (lib.exists()) return lib
        return File(externalDir, "$id.pdf")
    }

    fun coverFile(id: String) = File(coversDir, "$id.png")

    fun update(block: (LibraryState) -> LibraryState) {
        _state.update(block)
        scheduleSave()
    }

    fun replaceAll(newState: LibraryState) {
        _state.value = newState
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(600)
            saveNow()
        }
    }

    @Synchronized
    fun saveNow() {
        val json = toJson(_state.value).toString()
        val tmp = File(file.parentFile, "library.json.tmp")
        tmp.writeText(json)
        if (!tmp.renameTo(file)) {
            file.delete(); tmp.renameTo(file)
        }
        onSaved?.invoke()
    }

    fun exportJson(): String = toJson(_state.value).toString(2)

    private fun load(): LibraryState = try {
        if (file.exists()) fromJson(JSONObject(file.readText())) else LibraryState()
    } catch (e: Exception) {
        LibraryState()
    }

    // ---------- Yardımcı işlemler ----------

    fun updateState(id: String, block: (ReadingState) -> ReadingState) = update { s ->
        s.copy(states = s.states + (id to block(s.state(id))))
    }

    fun updateData(id: String, block: (DocData) -> DocData) = update { s ->
        s.copy(data = s.data + (id to block(s.dataOf(id))))
    }

    fun updateDoc(id: String, block: (DocEntry) -> DocEntry) = update { s ->
        val d = s.docs[id] ?: return@update s
        s.copy(docs = s.docs + (id to block(d)))
    }

    fun addFolder(name: String): Folder {
        val f = Folder(newId(), name.trim(), (_state.value.folders.size) % FolderColors.size, System.currentTimeMillis())
        update { it.copy(folders = it.folders + f) }
        return f
    }

    fun renameFolder(id: String, name: String) = update { s ->
        s.copy(folders = s.folders.map { if (it.id == id) it.copy(name = name.trim()) else it })
    }

    fun deleteFolder(id: String) = update { s ->
        s.copy(
            folders = s.folders.filterNot { it.id == id },
            docs = s.docs.mapValues { (_, d) -> if (d.folderId == id) d.copy(folderId = null) else d },
        )
    }

    fun addTag(name: String, color: Long): Tag {
        val t = Tag(newId(), name.trim(), color, false)
        update { it.copy(tags = it.tags + t) }
        return t
    }

    fun deleteTag(id: String) = update { s ->
        s.copy(
            tags = s.tags.filterNot { it.id == id && !it.builtin },
            data = s.data.mapValues { (_, d) ->
                d.copy(pageTags = d.pageTags.mapValues { it.value - id }.filterValues { it.isNotEmpty() })
            },
        )
    }

    private val copDir: File get() = File(context.filesDir, "cop").apply { mkdirs() }
    /** Belgeyi 30 günlüğüne çöp kutusuna taşır. */
    fun removeFromLibrary(id: String, deleteHistory: Boolean) {
        val f = File(docsDir, "$id.pdf")
        if (f.exists() && f.renameTo(File(copDir, "$id.pdf"))) { Ek.copeAt(id, deleteHistory); update { s -> s.docs[id]?.let { s.copy(docs = s.docs + (id to it.copy(inLibrary = false))) } ?: s } }
        else kaliciSil(id, deleteHistory)
    }
    fun coptenAl(id: String) { val f = File(copDir, "$id.pdf"); if (f.exists()) f.renameTo(File(docsDir, "$id.pdf")); Ek.coptenCikar(id); update { s -> s.docs[id]?.let { s.copy(docs = s.docs + (id to it.copy(inLibrary = true))) } ?: s } }
    fun coptenSil(ids: Set<String>) { copuBosalt(Long.MAX_VALUE, ids); Ek.parcaCikar(ids) }
    private fun parca(ad: String, s: LibraryState) = Parca(newId(), ad, System.currentTimeMillis(), toJson(s).toString())
    fun kartSil(ids: Set<String>) { val l = state.value.cards.filter { it.id in ids }; Ek.parcaAt(l.map { parca("Kart: ${it.title}", LibraryState(tags = emptyList(), cards = listOf(it))) }); update { s -> s.copy(cards = s.cards.filter { it.id !in ids }) } }
    fun kelimeSil(k: Set<String>) { val l = state.value.words.filter { it.word in k }; Ek.parcaAt(l.map { parca("Kelime: ${it.word}", LibraryState(tags = emptyList(), words = listOf(it))) }); update { s -> s.copy(words = s.words.filter { it.word !in k }) } }
    fun yanlisSil(ids: Set<String>) { val l = state.value.wrongs.filter { it.id in ids }; Ek.parcaAt(l.map { parca("Yanlış: ${it.label}", LibraryState(tags = emptyList(), wrongs = listOf(it))) }); update { s -> s.copy(wrongs = s.wrongs.filter { it.id !in ids }) } }
    fun parcaGeri(id: String) { val p = Ek.parca.firstOrNull { it.id == id } ?: return; runCatching { JSONObject(p.json).optJSONObject("yanlisSoru") }.getOrNull()?.let { y -> Ek.yanlisYaz { l -> (l + Yanlislar.oku(y)).distinctBy { it.id } }; Ek.parcaCikar(setOf(id)); return }; val x = runCatching { fromJson(JSONObject(p.json)) }.getOrNull() ?: return; update { s -> s.copy(cards = (s.cards + x.cards).distinctBy { it.id }, words = (s.words + x.words).distinctBy { it.word }, wrongs = (s.wrongs + x.wrongs).distinctBy { it.id }) }; Ek.parcaCikar(setOf(id)) }
    fun copuBosalt(eski: Long = System.currentTimeMillis() - 30L * 86_400_000, ids: Set<String>? = null) = Ek.cop.filter { it.value.first < eski && (ids == null || it.key in ids) }.forEach { (id, v) -> File(copDir, "$id.pdf").delete(); Ek.coptenCikar(id); if (state.value.docs[id]?.inLibrary != true) kaliciSil(id, v.second) }

    private fun kaliciSil(id: String, deleteHistory: Boolean) {
        File(docsDir, "$id.pdf").delete()
        coverFile(id).delete()
        update { s ->
            if (deleteHistory) {
                File(metaDir, "$id.meta").delete()
                s.copy(
                    docs = s.docs - id, states = s.states - id, data = s.data - id,
                    docDays = s.docDays - id, cards = s.cards.filterNot { it.docId == id },
                    collections = s.collections.map { c -> c.copy(docIds = c.docIds - id) }, shelves = s.shelves - id,
                )
            } else {
                val d = s.docs[id] ?: return@update s
                s.copy(docs = s.docs + (id to d.copy(inLibrary = false)))
            }
        }
    }

    /** Okuma süresini ve okunan sayfaları günlük istatistiğe ekler. */
    fun addReading(docId: String, seconds: Long, pages: Int) {
        if (seconds <= 0 && pages <= 0) return
        if (seconds > 0) runCatching {
            val st = state.value; val d = st.docs[docId]
            com.nusha.okuyucu.eco.ReadLog.add(context, docId, d?.folderId?.let { f -> st.folders.firstOrNull { it.id == f }?.name } ?: "", d?.title ?: "", seconds)
        }
        val day = today()
        update { s ->
            val cur = s.days[day] ?: DayStat()
            val docMap = s.docDays[docId] ?: emptyMap()
            s.copy(
                days = s.days + (day to DayStat(cur.seconds + seconds, cur.pages + pages)),
                docDays = if (pages > 0) s.docDays + (docId to (docMap + (day to ((docMap[day] ?: 0) + pages)))) else s.docDays,
            )
        }
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(16)
        fun today(): String = LocalDate.now().toString()

        // ---------- JSON ----------

        fun toJson(s: LibraryState): JSONObject = JSONObject().apply {
            put("version", 1)
            put("folders", JSONArray().apply {
                s.folders.forEach {
                    put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.colorIndex).put("createdAt", it.createdAt))
                }
            })
            put("docs", JSONArray().apply {
                s.docs.values.forEach {
                    put(JSONObject().put("id", it.id).put("title", it.title).put("category", it.category.name)
                        .put("folderId", it.folderId ?: JSONObject.NULL).put("inLibrary", it.inLibrary)
                        .put("addedAt", it.addedAt).put("pageCount", it.pageCount).put("fileSize", it.fileSize))
                }
            })
            put("states", JSONObject().apply {
                s.states.forEach { (id, r) ->
                    put(id, JSONObject().put("page", r.page).put("zoom", r.zoom.toDouble())
                        .put("fracX", r.fracX.toDouble()).put("fracY", r.fracY.toDouble())
                        .put("lastOpened", r.lastOpened).put("finished", r.finished).put("finishedAt", r.finishedAt)
                        .put("mode", r.mode?.name ?: JSONObject.NULL)
                        .put("theme", r.theme?.name ?: JSONObject.NULL)
                        .put("crop", r.crop ?: JSONObject.NULL))
                }
            })
            put("data", JSONObject().apply {
                s.data.forEach { (id, d) -> if (!d.isEmpty()) put(id, dataToJson(d)) }
            })
            put("tags", JSONArray().apply {
                s.tags.forEach {
                    put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("builtin", it.builtin))
                }
            })
            put("days", JSONObject().apply {
                s.days.forEach { (k, v) -> put(k, JSONObject().put("s", v.seconds).put("p", v.pages)) }
            })
            put("docDays", JSONObject().apply {
                s.docDays.forEach { (id, m) ->
                    put(id, JSONObject().apply { m.forEach { (k, v) -> put(k, v) } })
                }
            })
            put("cards", JSONArray().apply {
                s.cards.forEach { c ->
                    put(JSONObject().put("id", c.id).put("docId", c.docId).put("page", c.page).put("rect", floatsToJson(c.rect))
                        .put("title", c.title).put("createdAt", c.createdAt).put("known", c.known).put("unknown", c.unknown)
                        .put("st", c.state).put("due", c.due).put("S", c.stability.toDouble()).put("D", c.difficulty.toDouble()).put("reps", c.reps).put("lapses", c.lapses).put("last", c.lastReview).put("b", c.back))
                }
            })
            put("words", JSONArray().apply {
                s.words.forEach { w -> put(JSONObject().put("word", w.word).put("meaning", w.meaning).put("docId", w.docId ?: JSONObject.NULL).put("createdAt", w.createdAt)) }
            })
            put("collections", JSONArray().apply {
                s.collections.forEach { c -> put(JSONObject().put("id", c.id).put("name", c.name).put("docIds", JSONArray(c.docIds)).put("createdAt", c.createdAt)) }
            })
            put("shelves", JSONObject().apply { s.shelves.forEach { (k, v) -> put(k, v.name) } })
            put("exams", JSONArray().apply { s.exams.forEach { e -> put(JSONObject().put("id", e.id).put("folderId", e.folderId ?: JSONObject.NULL).put("title", e.title).put("day", e.day).put("kind", e.kind).put("createdAt", e.createdAt)) } })
            put("wrongs", JSONArray().apply { s.wrongs.forEach { w -> put(JSONObject().put("id", w.id).put("docId", w.docId).put("page", w.page).put("label", w.label).put("addedAt", w.addedAt).put("due", w.due).put("step", w.step).put("wrong", w.wrong).put("right", w.right)) } })
            put("mocks", JSONArray().apply { s.mocks.forEach { m -> put(JSONObject().put("id", m.id).put("at", m.at).put("title", m.title).put("r", JSONArray(m.results)).put("sec", m.seconds)) } })
            put("recordings", JSONArray().apply { s.recordings.forEach { r -> put(JSONObject().put("id", r.id).put("docId", r.docId).put("at", r.startedAt).put("dur", r.durationMs).put("title", r.title)) } })
            put("reviewDays", JSONObject().apply { s.reviewDays.forEach { (k, v) -> put(k, v) } })
        }

        private fun dataToJson(d: DocData) = JSONObject().apply {
            put("bookmarks", JSONArray(d.bookmarks.toList()))
            put("pageTags", JSONObject().apply {
                d.pageTags.forEach { (p, t) -> put(p.toString(), JSONArray(t.toList())) }
            })
            put("notes", JSONArray().apply {
                d.notes.forEach { put(JSONObject().put("id", it.id).put("page", it.page).put("text", it.text).put("createdAt", it.createdAt).apply { it.recId?.let { r -> put("rec", r); put("recMs", it.recMs) } }) }
            })
            put("highlights", JSONArray().apply {
                d.highlights.forEach { h ->
                    put(JSONObject().put("id", h.id).put("page", h.page).put("color", h.color).put("text", h.text)
                        .put("createdAt", h.createdAt)
                        .put("quads", JSONArray().apply { h.quads.forEach { q -> put(floatsToJson(q)) } }))
                }
            })
            put("ink", JSONArray().apply {
                d.ink.forEach { k ->
                    put(JSONObject().put("id", k.id).put("page", k.page).put("color", k.color)
                        .put("width", k.width.toDouble()).put("alpha", k.alpha.toDouble())
                        .put("createdAt", k.createdAt).put("points", floatsToJson(k.points)).apply { k.recId?.let { r -> put("rec", r); put("recMs", k.recMs) } })
                }
            })
            put("rotations", JSONObject().apply { d.rotations.forEach { (p, r) -> put(p.toString(), r) } })
            put("masks", JSONArray().apply { d.masks.forEach { m -> put(JSONObject().put("id", m.id).put("page", m.page).put("rect", floatsToJson(m.rect))) } })
        }

        private fun floatsToJson(f: FloatArray) = JSONArray().apply {
            f.forEach { put(Math.round(it * 100) / 100.0) }
        }

        private fun jsonToFloats(a: JSONArray) = FloatArray(a.length()) { a.getDouble(it).toFloat() }

        fun fromJson(o: JSONObject): LibraryState {
            val folders = o.optJSONArray("folders").objs().map {
                Folder(it.getString("id"), it.getString("name"), it.optInt("color"), it.optLong("createdAt"))
            }
            val docs = o.optJSONArray("docs").objs().map {
                DocEntry(
                    id = it.getString("id"), title = it.getString("title"),
                    category = runCatching { Category.valueOf(it.getString("category")) }.getOrDefault(Category.BOOK),
                    folderId = if (it.isNull("folderId")) null else it.optString("folderId"),
                    inLibrary = it.optBoolean("inLibrary", true), addedAt = it.optLong("addedAt"),
                    pageCount = it.optInt("pageCount"), fileSize = it.optLong("fileSize"),
                )
            }.associateBy { it.id }
            val states = mutableMapOf<String, ReadingState>()
            o.optJSONObject("states")?.let { so ->
                so.keys().forEach { id ->
                    val r = so.getJSONObject(id)
                    states[id] = ReadingState(
                        page = r.optInt("page"), zoom = r.optDouble("zoom", 1.0).toFloat(),
                        fracX = r.optDouble("fracX", 0.0).toFloat(), fracY = r.optDouble("fracY", 0.0).toFloat(),
                        lastOpened = r.optLong("lastOpened"), finished = r.optBoolean("finished"), finishedAt = r.optLong("finishedAt"),
                        mode = r.optStringOrNull("mode")?.let { runCatching { ReadMode.valueOf(it) }.getOrNull() },
                        theme = r.optStringOrNull("theme")?.let { runCatching { ReaderTheme.valueOf(it) }.getOrNull() },
                        crop = if (r.isNull("crop") || !r.has("crop")) null else r.optBoolean("crop"),
                    )
                }
            }
            val data = mutableMapOf<String, DocData>()
            o.optJSONObject("data")?.let { dobj ->
                dobj.keys().forEach { id -> data[id] = dataFromJson(dobj.getJSONObject(id)) }
            }
            val tags = o.optJSONArray("tags")?.objs()?.map {
                Tag(it.getString("id"), it.getString("name"), it.getLong("color"), it.optBoolean("builtin"))
            }?.takeIf { it.isNotEmpty() } ?: DefaultTags
            val days = mutableMapOf<String, DayStat>()
            o.optJSONObject("days")?.let { dobj ->
                dobj.keys().forEach { k -> val v = dobj.getJSONObject(k); days[k] = DayStat(v.optLong("s"), v.optInt("p")) }
            }
            val docDays = mutableMapOf<String, Map<String, Int>>()
            o.optJSONObject("docDays")?.let { dobj ->
                dobj.keys().forEach { id ->
                    val m = dobj.getJSONObject(id)
                    docDays[id] = m.keys().asSequence().associateWith { m.getInt(it) }
                }
            }
            val cards = o.optJSONArray("cards").objs().map { c ->
                FlashCard(c.getString("id"), c.getString("docId"), c.getInt("page"), jsonToFloats(c.getJSONArray("rect")),
                    c.optString("title"), c.optLong("createdAt"), c.optInt("known"), c.optInt("unknown"),
                    c.optInt("st"), c.optLong("due"), c.optDouble("S", 0.0).toFloat(), c.optDouble("D", 0.0).toFloat(), c.optInt("reps"), c.optInt("lapses"), c.optLong("last"), c.optString("b"))
            }.map(Fsrs::migrate)
            val words = o.optJSONArray("words").objs().map { w ->
                SavedWord(w.getString("word"), w.optString("meaning"), w.optStringOrNull("docId"), w.optLong("createdAt"))
            }
            val collections = o.optJSONArray("collections").objs().map { c ->
                val a = c.getJSONArray("docIds")
                DocCollection(c.getString("id"), c.getString("name"), (0 until a.length()).map { a.getString(it) }, c.optLong("createdAt"))
            }
            val shelves = mutableMapOf<String, Shelf>()
            o.optJSONObject("shelves")?.let { so -> so.keys().forEach { k -> runCatching { shelves[k] = Shelf.valueOf(so.getString(k)) } } }
            val exams = o.optJSONArray("exams").objs().map { e -> Exam(e.getString("id"), e.optStringOrNull("folderId"), e.optString("title"), e.optLong("day"), e.optString("kind", "Vize"), e.optLong("createdAt")) }
            val wrongs = o.optJSONArray("wrongs").objs().map { w -> WrongItem(w.getString("id"), w.getString("docId"), w.getInt("page"), w.optString("label"), w.optLong("addedAt"), w.optLong("due"), w.optInt("step"), w.optInt("wrong", 1), w.optInt("right")) }
            val mocks = o.optJSONArray("mocks").objs().map { m -> val a = m.optJSONArray("r") ?: JSONArray(); MockResult(m.getString("id"), m.optLong("at"), m.optString("title"), (0 until a.length()).map { a.getBoolean(it) }, m.optLong("sec")) }
            val recs = o.optJSONArray("recordings").objs().map { r -> Recording(r.getString("id"), r.getString("docId"), r.optLong("at"), r.optLong("dur"), r.optString("title")) }
            val rd = mutableMapOf<String, Int>(); o.optJSONObject("reviewDays")?.let { r -> r.keys().forEach { rd[it] = r.getInt(it) } }
            // 2.0: "Çıkmış soru" yerleşik etiketi
            val tags2 = if (tags.none { it.id == "cikmis" }) listOf(DefaultTags[0]) + tags else tags
            return LibraryState(folders, docs, states, data, tags2, days, docDays, cards, words, collections, shelves, exams, wrongs, mocks, recs, rd)
        }

        private fun dataFromJson(o: JSONObject): DocData {
            val bm = o.optJSONArray("bookmarks")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet()
            val pt = mutableMapOf<Int, Set<String>>()
            o.optJSONObject("pageTags")?.let { p ->
                p.keys().forEach { k ->
                    val a = p.getJSONArray(k)
                    pt[k.toInt()] = (0 until a.length()).map { a.getString(it) }.toSet()
                }
            }
            val notes = o.optJSONArray("notes").objs().map {
                Note(it.getString("id"), it.getInt("page"), it.getString("text"), it.optLong("createdAt"), it.optStringOrNull("rec"), it.optLong("recMs"))
            }
            val hl = o.optJSONArray("highlights").objs().map { h ->
                val qa = h.getJSONArray("quads")
                Highlight(h.getString("id"), h.getInt("page"), h.getLong("color"),
                    (0 until qa.length()).map { jsonToFloats(qa.getJSONArray(it)) }, h.optString("text"), h.optLong("createdAt"))
            }
            val ink = o.optJSONArray("ink").objs().map { k ->
                InkStroke(k.getString("id"), k.getInt("page"), k.getLong("color"), k.getDouble("width").toFloat(),
                    k.optDouble("alpha", 1.0).toFloat(), jsonToFloats(k.getJSONArray("points")), k.optLong("createdAt"), k.optStringOrNull("rec"), k.optLong("recMs"))
            }
            val rot = mutableMapOf<Int, Int>()
            o.optJSONObject("rotations")?.let { r -> r.keys().forEach { rot[it.toInt()] = r.getInt(it) } }
            val masks = o.optJSONArray("masks").objs().map { m -> Mask(m.getString("id"), m.getInt("page"), jsonToFloats(m.getJSONArray("rect"))) }
            return DocData(bm, pt, notes, hl, ink, rot, masks)
        }

        private fun JSONArray?.objs(): List<JSONObject> =
            if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

        private fun JSONObject.optStringOrNull(k: String): String? = if (!has(k) || isNull(k)) null else optString(k)
    }
}
