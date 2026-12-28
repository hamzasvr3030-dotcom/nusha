package com.nusha.okuyucu.data

enum class Category { COURSE, BOOK }
enum class ReadMode { PAGED, SCROLL }
enum class ReaderTheme { DAY, SEPIA, NIGHT, GREEN }
enum class BookSort { RECENT, NAME, ADDED }
enum class Shelf { READING, TO_READ, FINISHED }

data class Folder(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val createdAt: Long,
)

data class DocEntry(
    val id: String,
    val title: String,
    val category: Category,
    val folderId: String?,
    val inLibrary: Boolean,
    val addedAt: Long,
    val pageCount: Int,
    val fileSize: Long,
)

data class ReadingState(
    val page: Int = 0,
    val zoom: Float = 1f,
    val fracX: Float = 0f,
    val fracY: Float = 0f,
    val lastOpened: Long = 0L,
    val finished: Boolean = false,
    val finishedAt: Long = 0L,
    val mode: ReadMode? = null,
    val theme: ReaderTheme? = null,
    val crop: Boolean? = null,
)

data class Tag(
    val id: String,
    val name: String,
    val color: Long,
    val builtin: Boolean,
)

data class Note(
    val id: String,
    val page: Int,
    val text: String,
    val createdAt: Long,
    /** Ses kaydıyla senkron not: kayıt kimliği ve kaydın o anı (ms). */
    val recId: String? = null,
    val recMs: Long = 0,
)

data class Highlight(
    val id: String,
    val page: Int,
    val color: Long,
    /** Her quad 8 float: ul, ur, ll, lr (x,y) — sayfa koordinatlarında. */
    val quads: List<FloatArray>,
    val text: String,
    val createdAt: Long,
)

data class InkStroke(
    val id: String,
    val page: Int,
    val color: Long,
    val width: Float,
    val alpha: Float,
    /** x,y çiftleri — sayfa koordinatlarında. */
    val points: FloatArray,
    val createdAt: Long,
    val recId: String? = null,
    val recMs: Long = 0,
)

/** Kendini test et bandı: sayfanın bir bölgesini kapatır. */
data class Mask(val id: String, val page: Int, val rect: FloatArray)

/** Formül kartı: ön yüzde başlık, arka yüzde PDF'in seçili bölgesi. */
data class FlashCard(
    val id: String,
    val docId: String,
    val page: Int,
    val rect: FloatArray,
    val title: String,
    val createdAt: Long,
    val known: Int = 0,
    val unknown: Int = 0,
    // ---- FSRS-4.5 aralıklı tekrar ----
    /** 0 yeni, 1 öğreniliyor, 2 tekrar, 3 yeniden öğreniliyor */
    val state: Int = 0,
    val due: Long = 0,
    val stability: Float = 0f,
    val difficulty: Float = 0f,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReview: Long = 0,
    /** Yazılı arka yüz; boşsa cevap PDF'ten kesilen alandır */
    val back: String = "",
)

data class SavedWord(val word: String, val meaning: String, val docId: String?, val createdAt: Long)

data class DocCollection(val id: String, val name: String, val docIds: List<String>, val createdAt: Long)

data class DocData(
    val bookmarks: Set<Int> = emptySet(),
    val pageTags: Map<Int, Set<String>> = emptyMap(),
    val notes: List<Note> = emptyList(),
    val highlights: List<Highlight> = emptyList(),
    val ink: List<InkStroke> = emptyList(),
    /** Sayfa -> dönüş açısı (0/90/180/270). -1 anahtarı tüm sayfalar için. */
    val rotations: Map<Int, Int> = emptyMap(),
    val masks: List<Mask> = emptyList(),
) {
    fun rotationOf(page: Int): Int = ((rotations[-1] ?: 0) + (rotations[page] ?: 0)) % 360
    fun isEmpty() = bookmarks.isEmpty() && pageTags.isEmpty() && notes.isEmpty() &&
        highlights.isEmpty() && ink.isEmpty() && rotations.isEmpty() && masks.isEmpty()
}

data class DayStat(val seconds: Long = 0, val pages: Int = 0)

data class LibraryState(
    val folders: List<Folder> = emptyList(),
    val docs: Map<String, DocEntry> = emptyMap(),
    val states: Map<String, ReadingState> = emptyMap(),
    val data: Map<String, DocData> = emptyMap(),
    val tags: List<Tag> = DefaultTags,
    val days: Map<String, DayStat> = emptyMap(),
    /** belge -> (gün -> okunan sayfa sayısı) */
    val docDays: Map<String, Map<String, Int>> = emptyMap(),
    val cards: List<FlashCard> = emptyList(),
    val words: List<SavedWord> = emptyList(),
    val collections: List<DocCollection> = emptyList(),
    /** Elle seçilmiş raf (yoksa okuma durumundan hesaplanır). */
    val shelves: Map<String, Shelf> = emptyMap(),
    // ---- 2.0 çalışma stüdyosu ----
    val exams: List<Exam> = emptyList(),
    val wrongs: List<WrongItem> = emptyList(),
    val mocks: List<MockResult> = emptyList(),
    val recordings: List<Recording> = emptyList(),
    /** gün -> tekrar edilen kart sayısı */
    val reviewDays: Map<String, Int> = emptyMap(),
) {
    fun shelfOf(id: String): Shelf {
        shelves[id]?.let { return it }
        val st = state(id)
        return when {
            st.finished -> Shelf.FINISHED
            st.lastOpened > 0 -> Shelf.READING
            else -> Shelf.TO_READ
        }
    }
    fun libraryDocs() = docs.values.filter { it.inLibrary }
    fun state(id: String) = states[id] ?: ReadingState()
    fun dataOf(id: String) = data[id] ?: DocData()
    fun tag(id: String) = tags.firstOrNull { it.id == id }
}

val DefaultTags = listOf(
    Tag("cikmis", "Çıkmış soru", 0xFFE0567AL, true),
    Tag("sinav", "Sınav", 0xFFE07A6FL, true),
    Tag("formul", "Formül", 0xFF6F9BD8L, true),
    Tag("onemli", "Önemli", 0xFFE3B65BL, true),
)

val FolderColors = listOf(0xFFFFD84A, 0xFFFFB59C, 0xFFE4EAFB, 0xFF9DD3C4, 0xFFF2B7A0, 0xFFC9D4F5, 0xFFFFE680, 0xFFB9E3F5)

val TagPalette = listOf(
    0xFFE07A6FL, 0xFF6F9BD8L, 0xFFE3B65BL, 0xFF7FBF8EL,
    0xFFB08AD8L, 0xFF5FB8C2L, 0xFFE59BC0L, 0xFF9AA3AFL,
)

val HighlightColors = listOf(0xFFFFE066L, 0xFF9BE6A5L, 0xFFFFA3C7L, 0xFF8EC9FFL)

val InkColors = listOf(
    0xFF1A1E3AL, 0xFFD64545L, 0xFF4F46E5L, 0xFF0EA5E9L, 0xFF1F8F5CL, 0xFFE0A21FL, 0xFF8A4FD1L, 0xFFE0567AL,
)

/** Sınav: bir ders klasörüne bağlı tarih. */
data class Exam(val id: String, val folderId: String?, val title: String, val day: Long, val kind: String = "Vize", val createdAt: Long = 0)

/** Yanlış defteri: yanlış işaretlenen soru sayfası; 1-3-7 gün aralıkla yeniden sorulur. */
data class WrongItem(
    val id: String, val docId: String, val page: Int, val label: String,
    val addedAt: Long, val due: Long, val step: Int = 0, val wrong: Int = 1, val right: Int = 0,
)

/** Deneme sınavı sonucu. */
data class MockResult(val id: String, val at: Long, val title: String, val results: List<Boolean>, val seconds: Long)

/** Ders kaydı (ses dosyası filesDir/rec/<id>.m4a). */
data class Recording(val id: String, val docId: String, val startedAt: Long, val durationMs: Long, val title: String)
