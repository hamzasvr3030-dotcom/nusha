package com.nusha.okuyucu

import android.app.Application
import com.artifex.mupdf.fitz.Context as FitzContext
import com.nusha.okuyucu.data.Backup
import com.nusha.okuyucu.data.Importer
import com.nusha.okuyucu.data.SettingsRepo
import com.nusha.okuyucu.data.Store
import com.nusha.okuyucu.util.Pomodoro
import com.nusha.okuyucu.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class NushaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { FitzContext.init() }
        App.store = Store(this)
        App.settings = SettingsRepo(this)
        App.importer = Importer(this, App.store)
        App.backup = Backup(this, App.store)
        App.dictionary = com.nusha.okuyucu.data.Dictionary(this)
        App.merger = com.nusha.okuyucu.data.Merger(App.store, App.importer)
        App.pomodoro = Pomodoro(this).apply {
            workMin = App.settings.value.pomodoroWork
            breakMin = App.settings.value.pomodoroBreak
        }
        App.store.onSaved = { WidgetUpdater.refreshIfChanged(this) }
    }
}

object App {
    lateinit var store: Store
    lateinit var settings: SettingsRepo
    lateinit var importer: Importer
    lateinit var backup: Backup
    lateinit var pomodoro: Pomodoro
    lateinit var dictionary: com.nusha.okuyucu.data.Dictionary
    lateinit var merger: com.nusha.okuyucu.data.Merger

    /** Ekranın altında gösterilecek kısa mesajlar. */
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    fun toast(msg: String) { messages.tryEmit(msg) }

    /** Ses tuşu olayları (+1 sonraki, -1 önceki). */
    val volumeKeys = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val readerActive = MutableStateFlow(false)
}
