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
}

class Nav {
    val stack = mutableStateListOf<Screen>(Screen.Home)
    val current: Screen get() = stack.last()
    fun push(s: Screen) { stack.add(s) }
    fun pop(): Boolean = if (stack.size > 1) { stack.removeAt(stack.lastIndex); true } else false
    fun replaceTop(s: Screen) { stack[stack.lastIndex] = s }
    fun openReader(docId: String, page: Int? = null, external: Boolean = false) {
        // Aynı okuyucu zaten açıksa değiştir
        if (current is Screen.Reader) replaceTop(Screen.Reader(docId, page, external))
        else push(Screen.Reader(docId, page, external))
    }
}
