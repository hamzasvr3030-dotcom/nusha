package com.nusha.okuyucu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.nusha.okuyucu.data.AppTheme
import com.nusha.okuyucu.ui.AppRoot
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.theme.NushaTheme
import com.nusha.okuyucu.widget.WidgetUpdater
import com.nusha.okuyucu.util.Updater
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    val nav = Nav()
    val pendingUri = mutableStateOf<Uri?>(null)
    val pendingDoc = mutableStateOf<String?>(null)
    val locked = mutableStateOf(false)
    private var stoppedAt = 0L
    private var firstStart = true

    override fun onResume() { super.onResume(); kopru.sync.Kopru.poke(this, 1500) }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        locked.value = App.settings.value.appLock
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            !getSharedPreferences("upd", MODE_PRIVATE).getBoolean("askedNotif", false)) {
            getSharedPreferences("upd", MODE_PRIVATE).edit().putBoolean("askedNotif", true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 77)
        }
        handleIntent(intent, initial = true)
        setContent {
            val settings by App.settings.flow.collectAsState()
            val dark = when (settings.appTheme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }
            androidx.compose.runtime.SideEffect {
                val c = WindowCompat.getInsetsController(window, window.decorView)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
            NushaTheme(settings.appTheme, settings.dynamicColor) {
                AppRoot(
                    nav = nav,
                    locked = locked.value,
                    onUnlock = { authenticate() },
                    pendingUri = pendingUri,
                    pendingDoc = pendingDoc,
                    autoOpenLast = firstStart && settings.autoOpenLast && pendingUri.value == null && pendingDoc.value == null,
                )
                val u = update.value
                if (u != null && !locked.value) com.nusha.okuyucu.ui.common.UpdateDialog(u,
                    onSkip = { getSharedPreferences("upd", MODE_PRIVATE).edit().putString("skip", u.version).apply() },
                    dismiss = { update.value = null })
            }
        }
        autoCheckUpdate()
    }

    val update = mutableStateOf<Updater.Rel?>(null)

    /** Günde en fazla bir kez sessizce denetle; yeni sürüm varsa pencere aç. */
    private fun autoCheckUpdate() {
        val p = getSharedPreferences("upd", MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - p.getLong("last", 0) < 6 * 3600_000L) return
        lifecycleScope.launch {
            val r = Updater.check() ?: return@launch
            p.edit().putLong("last", now).apply()
            if (Updater.newer(r.version, Updater.current(this@MainActivity)) && p.getString("skip", null) != r.version) {
                update.value = r
                if (p.getString("notified", null) != r.version) { Updater.notifyUpdate(this@MainActivity, r); p.edit().putString("notified", r.version).apply() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent, initial = false)
    }

    private fun handleIntent(intent: Intent?, initial: Boolean) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let {
                if (it.scheme == "nusha") {
                    val doc = it.getQueryParameter("doc"); val page = it.getQueryParameter("page")?.toIntOrNull()
                    if (it.host == "open" && doc != null && App.store.state.value.docs[doc] != null) nav.openReader(doc, page)
                    else nav.tab(com.nusha.okuyucu.ui.Screen.ReviewHub)
                } else if (com.nusha.okuyucu.util.DefaultOpener.isProbe(it)) {
                    App.toast("Tamam — PDF'ler artık Nüsha ile açılacak")
                    firstStart = false
                    if (nav.current != com.nusha.okuyucu.ui.Screen.Settings) nav.push(com.nusha.okuyucu.ui.Screen.Settings)
                } else pendingUri.value = it
            }
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { pendingUri.value = it }
            WidgetUpdater.ACTION_CONTINUE -> intent.getStringExtra(WidgetUpdater.EXTRA_DOC)?.let { pendingDoc.value = it }
            com.nusha.okuyucu.widget.ReviewWidget.ACTION_REVIEW -> {
                val due = com.nusha.okuyucu.data.Study.dueCards(App.store.state.value, newLimit = App.settings.value.dailyNew)
                nav.tab(com.nusha.okuyucu.ui.Screen.ReviewHub)
                if (due.isNotEmpty()) nav.push(com.nusha.okuyucu.ui.Screen.Session(due.map { it.id }, "Bugünkü tekrar"))
            }
        }
        if (!initial) firstStart = false
    }

    override fun onStart() {
        super.onStart()
        if (App.settings.value.appLock && stoppedAt > 0 && System.currentTimeMillis() - stoppedAt > 30_000) locked.value = true
        if (locked.value) window.decorView.post { authenticate() }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = System.currentTimeMillis()
        firstStart = false
        runCatching { App.store.saveNow() }
        WidgetUpdater.refresh(this)
    }

    fun authenticate() {
        if (!locked.value) return
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                locked.value = false
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Nüsha kilitli")
            .setSubtitle("Devam etmek için kimliğini doğrula")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        runCatching { prompt.authenticate(info) }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (App.readerActive.value && App.settings.value.volumeKeys) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> { App.volumeKeys.tryEmit(1); return true }
                KeyEvent.KEYCODE_VOLUME_UP -> { App.volumeKeys.tryEmit(-1); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
