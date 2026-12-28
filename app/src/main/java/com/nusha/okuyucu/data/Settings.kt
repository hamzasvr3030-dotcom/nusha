package com.nusha.okuyucu.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTheme { SYSTEM, LIGHT, DARK }
enum class OrientationLock { NONE, PORTRAIT, LANDSCAPE }

data class AppSettings(
    val appTheme: AppTheme = AppTheme.SYSTEM,
    val dynamicColor: Boolean = false,
    val themeCourse: ReaderTheme = ReaderTheme.DAY,
    val themeBook: ReaderTheme = ReaderTheme.SEPIA,
    val modeCourse: ReadMode = ReadMode.SCROLL,
    val modeBook: ReadMode = ReadMode.PAGED,
    val tapZones: Boolean = true,
    val volumeKeys: Boolean = false,
    val keepScreenOn: Boolean = true,
    val autoCrop: Boolean = true,
    val autoOpenLast: Boolean = false,
    val orientation: OrientationLock = OrientationLock.NONE,
    val appLock: Boolean = false,
    val haptics: Boolean = true,
    val ttsRate: Float = 1.0f,
    val pomodoroWork: Int = 25,
    val pomodoroBreak: Int = 5,
    val bookSort: BookSort = BookSort.RECENT,
    val brightness: Float = -1f,
    val goalPages: Int = 20,
    val goalMinutes: Int = 30,
    val goalBooksMonth: Int = 2,
    val focusSize: Int = 1,
    // 2.0
    val pomoToRota: Boolean = true,
    val shapeSnap: Boolean = true,
    val dailyNew: Int = 20,
    val ttsLine: Boolean = true,
    val ttsVoice: String = "",
    val ecoTheme: Boolean = true,
    // 3.0
    val reduceMotion: Boolean = false,
    val akilliTekrar: Boolean = true,
    val yapay: Boolean = true,
) {
    fun themeFor(c: Category) = if (c == Category.BOOK) themeBook else themeCourse
    fun modeFor(c: Category) = if (c == Category.BOOK) modeBook else modeCourse
}

class SettingsRepo(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(read())
    val flow: StateFlow<AppSettings> = _flow.asStateFlow()
    val value get() = _flow.value

    fun update(block: (AppSettings) -> AppSettings) {
        val n = block(_flow.value)
        _flow.value = n
        write(n)
    }

    private inline fun <reified E : Enum<E>> enumOf(key: String, def: E): E =
        prefs.getString(key, null)?.let { s -> runCatching { enumValueOf<E>(s) }.getOrNull() } ?: def

    private fun read(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            appTheme = enumOf("appTheme", d.appTheme),
            dynamicColor = prefs.getBoolean("dynamicColor", d.dynamicColor),
            themeCourse = enumOf("themeCourse", d.themeCourse),
            themeBook = enumOf("themeBook", d.themeBook),
            modeCourse = enumOf("modeCourse", d.modeCourse),
            modeBook = enumOf("modeBook", d.modeBook),
            tapZones = prefs.getBoolean("tapZones", d.tapZones),
            volumeKeys = prefs.getBoolean("volumeKeys", d.volumeKeys),
            keepScreenOn = prefs.getBoolean("keepScreenOn", d.keepScreenOn),
            autoCrop = prefs.getBoolean("autoCrop", d.autoCrop),
            autoOpenLast = prefs.getBoolean("autoOpenLast", d.autoOpenLast),
            orientation = enumOf("orientation", d.orientation),
            appLock = prefs.getBoolean("appLock", d.appLock),
            haptics = prefs.getBoolean("haptics", d.haptics),
            ttsRate = prefs.getFloat("ttsRate", d.ttsRate),
            pomodoroWork = prefs.getInt("pomodoroWork", d.pomodoroWork),
            pomodoroBreak = prefs.getInt("pomodoroBreak", d.pomodoroBreak),
            bookSort = enumOf("bookSort", d.bookSort),
            brightness = prefs.getFloat("brightness", d.brightness),
            goalPages = prefs.getInt("goalPages", d.goalPages),
            goalMinutes = prefs.getInt("goalMinutes", d.goalMinutes),
            goalBooksMonth = prefs.getInt("goalBooksMonth", d.goalBooksMonth),
            focusSize = prefs.getInt("focusSize", d.focusSize),
            pomoToRota = prefs.getBoolean("pomoToRota", d.pomoToRota),
            shapeSnap = prefs.getBoolean("shapeSnap", d.shapeSnap),
            dailyNew = prefs.getInt("dailyNew", d.dailyNew),
            ttsLine = prefs.getBoolean("ttsLine", d.ttsLine),
            ttsVoice = prefs.getString("ttsVoice", d.ttsVoice) ?: "",
            ecoTheme = prefs.getBoolean("ecoTheme", d.ecoTheme),
            reduceMotion = prefs.getBoolean("reduceMotion", false), akilliTekrar = prefs.getBoolean("akilliTekrar", true), yapay = prefs.getBoolean("yapay", true),
        )
    }

    private fun write(s: AppSettings) {
        prefs.edit()
            .putString("appTheme", s.appTheme.name)
            .putBoolean("dynamicColor", s.dynamicColor)
            .putString("themeCourse", s.themeCourse.name)
            .putString("themeBook", s.themeBook.name)
            .putString("modeCourse", s.modeCourse.name)
            .putString("modeBook", s.modeBook.name)
            .putBoolean("tapZones", s.tapZones)
            .putBoolean("volumeKeys", s.volumeKeys)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putBoolean("autoCrop", s.autoCrop)
            .putBoolean("autoOpenLast", s.autoOpenLast)
            .putString("orientation", s.orientation.name)
            .putBoolean("appLock", s.appLock)
            .putBoolean("haptics", s.haptics)
            .putFloat("ttsRate", s.ttsRate)
            .putInt("pomodoroWork", s.pomodoroWork)
            .putInt("pomodoroBreak", s.pomodoroBreak)
            .putString("bookSort", s.bookSort.name)
            .putFloat("brightness", s.brightness)
            .putInt("goalPages", s.goalPages)
            .putInt("goalMinutes", s.goalMinutes)
            .putInt("goalBooksMonth", s.goalBooksMonth)
            .putInt("focusSize", s.focusSize)
            .putBoolean("pomoToRota", s.pomoToRota)
            .putBoolean("shapeSnap", s.shapeSnap)
            .putInt("dailyNew", s.dailyNew)
            .putBoolean("ttsLine", s.ttsLine)
            .putString("ttsVoice", s.ttsVoice)
            .putBoolean("ecoTheme", s.ecoTheme).putBoolean("reduceMotion", s.reduceMotion).putBoolean("akilliTekrar", s.akilliTekrar).putBoolean("yapay", s.yapay)
            .apply()
    }
}
