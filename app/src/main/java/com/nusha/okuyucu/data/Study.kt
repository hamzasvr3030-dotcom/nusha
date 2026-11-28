package com.nusha.okuyucu.data

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * FSRS-4.5 (Free Spaced Repetition Scheduler) — açık kaynak algoritmanın Kotlin'e taşınmış hâli.
 * Derecelendirme: 1 Tekrar, 2 Zor, 3 İyi, 4 Kolay. Hedef hatırlama oranı %90.
 */
object Fsrs {
    private val w = doubleArrayOf(
        0.4872, 1.4003, 3.7145, 13.8206, 5.1618, 1.2298, 0.8975, 0.031, 1.6474,
        0.1367, 1.0461, 2.1072, 0.0793, 0.3246, 1.587, 0.2272, 2.8755,
    )
    private const val RETENTION = 0.9
    private const val DECAY = -0.5
    private val FACTOR = 0.9.pow(1 / DECAY) - 1
    const val MIN = 60_000L
    const val DAY = 86_400_000L

    private fun initS(r: Int) = max(w[r - 1], 0.1)
    private fun initD(r: Int) = (w[4] - (r - 3) * w[5]).coerceIn(1.0, 10.0)
    private fun nextD(d: Double, r: Int): Double {
        val nd = d - w[6] * (r - 3)
        return (w[7] * initD(3) + (1 - w[7]) * nd).coerceIn(1.0, 10.0)
    }
    fun retrievability(elapsedDays: Double, s: Double) = (1 + FACTOR * elapsedDays / s).pow(DECAY)
    private fun interval(s: Double) = max(1, min(36500, (s / FACTOR * (RETENTION.pow(1 / DECAY) - 1)).roundToInt()))
    private fun recallS(d: Double, s: Double, r: Double, rating: Int): Double {
        val hard = if (rating == 2) w[15] else 1.0
        val easy = if (rating == 4) w[16] else 1.0
        return s * (1 + exp(w[8]) * (11 - d) * s.pow(-w[9]) * (exp((1 - r) * w[10]) - 1) * hard * easy)
    }
    private fun forgetS(d: Double, s: Double, r: Double) = w[11] * d.pow(-w[12]) * ((s + 1).pow(w[13]) - 1) * exp((1 - r) * w[14])

    /** Kartı [rating] ile derecelendir; yeni zamanlamayı döndürür. */
    fun review(c: FlashCard, rating: Int, now: Long = System.currentTimeMillis()): FlashCard {
        val base = c.copy(reps = c.reps + 1, lastReview = now,
            known = c.known + if (rating >= 3) 1 else 0, unknown = c.unknown + if (rating == 1) 1 else 0)
        return when (c.state) {
            0 -> { // yeni
                val s = initS(rating); val d = initD(rating)
                when (rating) {
                    1 -> base.copy(state = 1, due = now + MIN, stability = s.toFloat(), difficulty = d.toFloat())
                    2 -> base.copy(state = 1, due = now + 6 * MIN, stability = s.toFloat(), difficulty = d.toFloat())
                    3 -> base.copy(state = 2, due = now + interval(s) * DAY, stability = s.toFloat(), difficulty = d.toFloat())
                    else -> base.copy(state = 2, due = now + interval(s) * DAY, stability = s.toFloat(), difficulty = d.toFloat())
                }
            }
            1, 3 -> { // öğreniliyor / yeniden öğreniliyor
                val s = c.stability.toDouble().coerceAtLeast(0.1); val d = nextD(c.difficulty.toDouble().coerceIn(1.0, 10.0), rating)
                when (rating) {
                    1 -> base.copy(due = now + MIN, difficulty = d.toFloat())
                    2 -> base.copy(due = now + 6 * MIN, difficulty = d.toFloat())
                    3 -> base.copy(state = 2, due = now + interval(s) * DAY, difficulty = d.toFloat())
                    else -> { val ns = max(s, initS(4)); base.copy(state = 2, due = now + interval(ns) * DAY, stability = ns.toFloat(), difficulty = d.toFloat()) }
                }
            }
            else -> { // tekrar
                val s = c.stability.toDouble().coerceAtLeast(0.1); val d0 = c.difficulty.toDouble().coerceIn(1.0, 10.0)
                val elapsed = max(0.0, (now - c.lastReview).toDouble() / DAY)
                val r = retrievability(elapsed, s)
                val d = nextD(d0, rating)
                if (rating == 1) {
                    val ns = forgetS(d0, s, r)
                    base.copy(state = 3, due = now + 10 * MIN, stability = ns.toFloat(), difficulty = d.toFloat(), lapses = c.lapses + 1)
                } else {
                    val ns = recallS(d0, s, r, rating)
                    var days = interval(ns)
                    if (rating == 2) days = max(1, min(days, interval(s)))
                    base.copy(state = 2, due = now + days * DAY, stability = ns.toFloat(), difficulty = d.toFloat())
                }
            }
        }
    }

    /** Düğmenin altında yazacak bekleme süresi ("1 dk", "6 dk", "2 gün"). */
    fun preview(c: FlashCard, rating: Int, now: Long = System.currentTimeMillis()): String = span(review(c, rating, now).due - now)

    fun span(ms: Long): String {
        val m = ms / MIN
        return when {
            m < 60 -> "${m.coerceAtLeast(1)} dk"
            m < 60 * 24 -> "${m / 60} sa"
            m < 60 * 24 * 30 -> "${(ms + DAY / 2) / DAY} gün"
            m < 60 * 24 * 365 -> "${"%.1f".format(ms / (30.0 * DAY)).replace('.', ',').removeSuffix(",0")} ay"
            else -> "${"%.1f".format(ms / (365.0 * DAY)).replace('.', ',').removeSuffix(",0")} yıl"
        }
    }

    /** Eski (1.x) kartlarını FSRS'e taşı: bilinme oranından başlangıç kararlılığı. */
    fun migrate(c: FlashCard): FlashCard {
        if (c.state != 0 || c.reps > 0 || c.known + c.unknown == 0) return c
        val good = c.known >= c.unknown
        val s = if (good) initS(3) * (1 + c.known * 0.6) else initS(1)
        return c.copy(state = 2, stability = s.toFloat(), difficulty = initD(if (good) 3 else 1).toFloat(), reps = c.known + c.unknown,
            lastReview = c.createdAt, due = if (good) c.createdAt + interval(s) * DAY else 0)
    }
}

/** Çalışma stüdyosu hesapları: sınav hazırlığı, günlük tekrar, yanlış defteri, hazırlık planı. */
object Study {
    fun epochDay(ms: Long = System.currentTimeMillis()): Long = java.time.Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    fun today(): Long = LocalDate.now().toEpochDay()
    fun endOfToday(): Long = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    fun dayMs(d: Long): Long = LocalDate.ofEpochDay(d).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Bugün tekrar edilecek kartlar: zamanı gelenler + günlük yeni kart sınırı kadar yeni kart. */
    fun dueCards(s: LibraryState, docIds: Collection<String>? = null, newLimit: Int = 20, now: Long = System.currentTimeMillis()): List<FlashCard> {
        val pool = s.cards.filter { docIds == null || it.docId in docIds }
        val due = pool.filter { it.state != 0 && it.due <= endOfToday() }.sortedBy { it.due }
        val newToday = s.reviewDays["n" + LocalDate.now()] ?: 0
        val fresh = pool.filter { it.state == 0 }.sortedBy { it.createdAt }.take((newLimit - newToday).coerceAtLeast(0))
        return due + fresh
    }

    /** Ortalama ~30 sn/kart. */
    fun minutesFor(n: Int) = ((n * 30 + 59) / 60).coerceAtLeast(if (n > 0) 1 else 0)

    fun courseDocs(s: LibraryState, folderId: String?): List<DocEntry> =
        s.libraryDocs().filter { it.category == Category.COURSE && it.folderId == folderId }

    fun tagged(s: LibraryState, docId: String, tag: String): List<Int> = s.dataOf(docId).pageTags.filter { tag in it.value }.keys.sorted()
    fun pastQuestions(s: LibraryState, docIds: Collection<String>): List<Pair<String, Int>> =
        docIds.flatMap { id -> s.dataOf(id).pageTags.filter { "cikmis" in it.value || "sinav" in it.value }.keys.sorted().map { id to it } }

    data class Prep(val chaptersDone: Int, val chapters: Int, val cards: Int, val cardsLearned: Int, val questions: Int, val percent: Int, val pagesRead: Int, val pages: Int)

    /** Hazırlık yüzdesi = okunan bölüm/sayfa oranı (%60) + öğrenilmiş kart oranı (%40). */
    fun prep(s: LibraryState, folderId: String?): Prep {
        val docs = courseDocs(s, folderId)
        val ids = docs.map { it.id }.toSet()
        var read = 0; var total = 0; var done = 0
        docs.forEach { d ->
            val st = s.state(d.id)
            val r = if (st.finished) d.pageCount else if (st.lastOpened > 0) (st.page + 1).coerceAtMost(d.pageCount) else 0
            read += r; total += d.pageCount
            if (d.pageCount > 0 && r >= d.pageCount * 0.9) done++
        }
        val cards = s.cards.filter { it.docId in ids }
        val learned = cards.count { it.state == 2 && it.stability >= 2f }
        val pageFrac = if (total > 0) read.toFloat() / total else 0f
        val cardFrac = if (cards.isNotEmpty()) learned.toFloat() / cards.size else pageFrac
        val pct = ((pageFrac * 0.6f + cardFrac * 0.4f) * 100).roundToInt().coerceIn(0, 100)
        return Prep(done, docs.size, cards.size, learned, pastQuestions(s, ids).size, pct, read, total)
    }

    fun nextExam(s: LibraryState): Exam? = s.exams.filter { it.day >= today() }.minByOrNull { it.day }

    fun folderName(s: LibraryState, id: String?) = s.folders.firstOrNull { it.id == id }?.name ?: "Klasörsüz dersler"
    fun folderColor(s: LibraryState, id: String?): Long = s.folders.firstOrNull { it.id == id }?.let { FolderColors[it.colorIndex % FolderColors.size] } ?: 0xFF4F46E5L

    // ---- Yanlış defteri: 1, 3, 7 gün ----
    private val steps = longArrayOf(1, 3, 7)
    fun addWrong(s: LibraryState, docId: String, page: Int, label: String): LibraryState {
        val ex = s.wrongs.firstOrNull { it.docId == docId && it.page == page }
        val now = System.currentTimeMillis()
        val w = if (ex != null) ex.copy(step = 0, wrong = ex.wrong + 1, due = today() + 1) else WrongItem(Store.newId(), docId, page, label, now, today() + 1)
        return s.copy(wrongs = s.wrongs.filterNot { it.id == w.id } + w)
    }
    /** Doğru cevap: bir sonraki aralığa geç; 7 günlük aralıktan da doğru çıkarsa defterden düşer. */
    fun answerWrong(s: LibraryState, id: String, right: Boolean): LibraryState {
        val w = s.wrongs.firstOrNull { it.id == id } ?: return s
        if (!right) return s.copy(wrongs = s.wrongs.map { if (it.id == id) it.copy(step = 0, wrong = it.wrong + 1, due = today() + 1) else it })
        val ns = w.step + 1
        return if (ns >= steps.size) s.copy(wrongs = s.wrongs.filterNot { it.id == id })
        else s.copy(wrongs = s.wrongs.map { if (it.id == id) it.copy(step = ns, right = it.right + 1, due = today() + steps[ns]) else it })
    }
    fun dueWrongs(s: LibraryState) = s.wrongs.filter { it.due <= today() }

    // ---- Ders hazırlık planı ----
    data class PlanItem(val day: Long, val docId: String, val title: String, val from: Int, val to: Int, val minutes: Int, val kind: String)

    /**
     * Sınava kalan güne göre okunmamış sayfaları günlere böler; son gün genel tekrar ve deneme,
     * her güne de aralıklı tekrar kartları eklenir.
     */
    fun plan(s: LibraryState, exam: Exam): List<PlanItem> {
        val days = (exam.day - today()).toInt()
        if (days <= 0) return emptyList()
        val studyDays = if (days >= 3) days - 1 else days
        val docs = courseDocs(s, exam.folderId)
        val chunks = mutableListOf<Triple<DocEntry, Int, Int>>()
        docs.forEach { d ->
            val st = s.state(d.id)
            val start = if (st.finished) d.pageCount else if (st.lastOpened > 0) st.page + 1 else 0
            if (start < d.pageCount) chunks += Triple(d, start, d.pageCount)
        }
        val remaining = chunks.sumOf { it.third - it.second }
        val perDay = if (remaining == 0) 0 else (remaining + studyDays - 1) / studyDays
        val out = mutableListOf<PlanItem>()
        var dayIdx = 0; var left = perDay
        for ((d, a, b) in chunks) {
            var p = a
            while (p < b && dayIdx < studyDays) {
                val take = min(left, b - p)
                out += PlanItem(today() + dayIdx, d.id, d.title, p + 1, p + take, (take * 3).coerceAtLeast(10), "okuma")
                p += take; left -= take
                if (left <= 0) { dayIdx++; left = perDay }
            }
        }
        val ids = docs.map { it.id }.toSet()
        val nCards = s.cards.count { it.docId in ids }
        if (nCards > 0) for (i in 0 until days) out += PlanItem(today() + i, "", "Aralıklı tekrar", 0, 0, minutesFor(min(nCards, 30)), "tekrar")
        if (days >= 2) out += PlanItem(exam.day - 1, "", "Genel tekrar ve deneme sınavı", 0, 0, 60, "deneme")
        return out.sortedWith(compareBy({ it.day }, { it.kind != "okuma" }))
    }

    fun dayLabel(d: Long): String {
        val x = LocalDate.ofEpochDay(d)
        val diff = d - today()
        val gun = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")[x.dayOfWeek.value - 1]
        return when (diff) { 0L -> "Bugün"; 1L -> "Yarın"; else -> "${x.dayOfMonth} ${months[x.monthValue - 1]} $gun" }
    }
    val months = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

    /** Tekrar serisi: üst üste kart tekrar edilen gün sayısı. */
    /** Bir kartı derecelendir ve günlük sayaçları güncelle. */
    fun rate(s: LibraryState, id: String, rating: Int): LibraryState {
        val c = s.cards.firstOrNull { it.id == id } ?: return s
        val k = LocalDate.now().toString()
        var rd = s.reviewDays + (k to ((s.reviewDays[k] ?: 0) + 1))
        if (c.state == 0) rd = rd + ("n$k" to ((rd["n$k"] ?: 0) + 1))
        return s.copy(cards = s.cards.map { if (it.id == id) Fsrs.review(it, rating) else it }, reviewDays = rd)
    }

    fun reviewStreak(s: LibraryState): Int {
        var d = LocalDate.now(); var n = 0
        if ((s.reviewDays[d.toString()] ?: 0) == 0) d = d.minusDays(1)
        while ((s.reviewDays[d.toString()] ?: 0) > 0) { n++; d = d.minusDays(1) }
        return n
    }

    /** Çalışma ısı haritası: son [weeks] hafta, her gün çalışılan dakika (okuma + tekrar). */
    fun heat(s: LibraryState, weeks: Int = 12): List<List<Int>> {
        val today = LocalDate.now()
        val start = today.minusDays((today.dayOfWeek.value - 1).toLong()).minusWeeks((weeks - 1).toLong())
        return (0 until weeks).map { w ->
            (0 until 7).map { d ->
                val day = start.plusDays((w * 7 + d).toLong())
                if (day.isAfter(today)) -1 else (((s.days[day.toString()]?.seconds ?: 0) / 60).toInt() + ((s.reviewDays[day.toString()] ?: 0) + 1) / 2)
            }
        }
    }
}
