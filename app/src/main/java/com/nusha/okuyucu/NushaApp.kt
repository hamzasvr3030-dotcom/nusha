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
        com.nusha.okuyucu.data.Ek.init(this); com.nusha.okuyucu.data.Okul.init(this); com.nusha.okuyucu.data.Yapay.init(this)
        App.store = Store(this)
        runCatching { App.store.copuBosalt() }
        App.settings = SettingsRepo(this)
        App.importer = Importer(this, App.store)
        App.backup = Backup(this, App.store)
        App.dictionary = com.nusha.okuyucu.data.Dictionary(this)
        App.merger = com.nusha.okuyucu.data.Merger(App.store, App.importer)
        App.pomodoro = Pomodoro(this).apply {
            workMin = App.settings.value.pomodoroWork
            breakMin = App.settings.value.pomodoroBreak
        }
        kopru.sync.Kopru.init(this) { listOf(com.nusha.okuyucu.eco.KopruNushaNotes(this), com.nusha.okuyucu.eco.KopruNushaReading(this), com.nusha.okuyucu.eco.KopruNushaCards(this)) }
        App.store.onSaved = { WidgetUpdater.refreshIfChanged(this); com.nusha.okuyucu.widget.ReviewWidget.refresh(this); com.nusha.okuyucu.widget.BugunWidget.refresh(this); com.nusha.okuyucu.widget.KartWidget.refresh(this); kopru.sync.Kopru.poke(this, 8000) }
        // Kasa SDK: çökme raporu, açılış testi, şifreli veri yedeği (notlar, çizimler, kartlar)
        kasa.sdk.KasaSdk.init(this,
            backup = { out -> App.store.saveNow(); out.write(App.store.exportJson().toByteArray()) },
            restore = { inp -> App.store.replaceAll(com.nusha.okuyucu.data.Store.fromJson(org.json.JSONObject(inp.readBytes().decodeToString()))); App.store.saveNow() })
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

    /** Belgenin dosyası değişince (araya sayfa ekleme) okuyucuyu yeniden aç. */
    val reload = MutableStateFlow<Map<String, Int>>(emptyMap())
    fun reloadDoc(id: String) { reload.value = reload.value + (id to ((reload.value[id] ?: 0) + 1)) }
}
