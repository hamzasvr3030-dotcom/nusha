package com.nusha.okuyucu.ui

import androidx.compose.runtime.mutableStateListOf

sealed interface Screen {
    data object Home : Screen
    /** id == null: klasörsüz dersler */
    data class Folder(val id: String?) : Screen
    data class Reader(val docId: String, val page: Int? = null, val external: Boolean = false) : Screen
    data class Review(val docIds: List<String>, val title: String, val tags: Set<String>) : Screen
    data object Stats : Screen
    data object Settings : Screen
    data class Cards(val docIds: List<String>, val title: String) : Screen
    data object Words : Screen
    // 2.0 sekmeler ve çalışma stüdyosu
    data object Panel : Screen
    data object ReviewHub : Screen
    data object Exams : Screen
    data object Profile : Screen
    data class ExamPlan(val id: String) : Screen
    data class Mock(val items: List<String>, val minutes: Int, val title: String, val wrong: Boolean) : Screen
    data object WrongBook : Screen
    data class Session(val ids: List<String>, val title: String) : Screen
    data object Recordings : Screen
    // 3.0
    data object Tumu : Screen
    data class Sor(val docId: String? = null) : Screen
    data object Formul : Screen
    data object Tahta : Screen
    data object Cop : Screen
    data object AyarDetay : Screen
    data class Deneme(val testId: String) : Screen
    // 3.1
    data object Cozum : Screen
    data class CozumGor(val id: String) : Screen
    data class Anlat(val docId: String? = null) : Screen
    data class SesNotu(val id: String) : Screen
    data class SoruYap(val yazi: String = "", val ad: String = "") : Screen
}

class Nav {
    val stack = mutableStateListOf<Screen>(Screen.Panel)
    val current: Screen get() = stack.last()
    fun push(s: Screen) { stack.add(s) }
    fun pop(): Boolean = if (stack.size > 1) { stack.removeAt(stack.lastIndex); true } else false
    fun replaceTop(s: Screen) { stack[stack.lastIndex] = s }
    /** Alt sekmeye geç: yığını o sekmeyle başlat. */
    fun tab(s: Screen) { stack.clear(); stack.add(s) }
    fun openReader(docId: String, page: Int? = null, external: Boolean = false) {
        // Aynı okuyucu zaten açıksa değiştir
        if (current is Screen.Reader) replaceTop(Screen.Reader(docId, page, external))
        else push(Screen.Reader(docId, page, external))
    }
}
