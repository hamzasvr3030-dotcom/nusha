package com.nusha.okuyucu.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Code
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nusha.okuyucu.ui.common.UpdateDialog
import com.nusha.okuyucu.util.DefaultOpener
import com.nusha.okuyucu.util.Updater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.AppTheme
import com.nusha.okuyucu.data.OrientationLock
import com.nusha.okuyucu.data.ReadMode
import com.nusha.okuyucu.data.ReaderTheme
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.Chip
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.SectionTitle
import com.nusha.okuyucu.ui.theme.LocalExtra
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(nav: Nav) {
    val s by App.settings.flow.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var includePdfs by remember { mutableStateOf(true) }
    var backupDialog by remember { mutableStateOf(false) }
    var resumeTick by remember { mutableStateOf(0) }
    var defaultHint by remember { mutableStateOf<String?>(null) }
    var updMsg by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var upd by remember { mutableStateOf<Updater.Rel?>(null) }
    LifecycleResumeEffect(Unit) { resumeTick++; onPauseOrDispose { } }
    upd?.let { r -> UpdateDialog(r) { upd = null } }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            App.toast("Yedek hazırlanıyor…")
            App.toast(if (App.backup.export(uri, includePdfs)) "Yedek kaydedildi" else "Yedek alınamadı")
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = App.backup.restore(uri)
            App.toast(if (n >= 0) "Yedek geri yüklendi ($n belge)" else "Bu dosya geçerli bir Nüsha yedeği değil")
        }
    }

    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 48.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { nav.pop() }
                Spacer(Modifier.height(22.dp))
                Text("Ayarlar", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(10.dp))
            }
        }
        item {
            Group("Görünüm") {
                Choice("Uygulama teması", listOf(AppTheme.SYSTEM to "Sistem", AppTheme.LIGHT to "Açık", AppTheme.DARK to "Koyu"), s.appTheme) { v -> App.settings.update { it.copy(appTheme = v) } }
                if (Build.VERSION.SDK_INT >= 31) {
                    Divider()
                    Toggle("Telefon renklerine uyum", "Duvar kağıdından renk alır (Material You)", s.dynamicColor) { v -> App.settings.update { it.copy(dynamicColor = v) } }
                }
            }
        }
        item {
            Group("Dersler — varsayılan") {
                Choice("Tema", themeOptions, s.themeCourse) { v -> App.settings.update { it.copy(themeCourse = v) } }
                Divider()
                Choice("Sayfa geçişi", modeOptions, s.modeCourse) { v -> App.settings.update { it.copy(modeCourse = v) } }
            }
        }
        item {
            Group("Kitaplar — varsayılan") {
                Choice("Tema", themeOptions, s.themeBook) { v -> App.settings.update { it.copy(themeBook = v) } }
                Divider()
                Choice("Sayfa geçişi", modeOptions, s.modeBook) { v -> App.settings.update { it.copy(modeBook = v) } }
            }
        }
        item {
            Group("Okuma") {
                Toggle("Kenar kırpma", "Beyaz kenar boşluklarını otomatik keser", s.autoCrop) { v -> App.settings.update { it.copy(autoCrop = v) } }
                Divider()
                Toggle("Kenara dokunarak çevir", "Sağa dokun: sonraki, sola dokun: önceki sayfa", s.tapZones) { v -> App.settings.update { it.copy(tapZones = v) } }
                Divider()
                Toggle("Ses tuşlarıyla çevir", "Ses kısma: sonraki, ses açma: önceki sayfa", s.volumeKeys) { v -> App.settings.update { it.copy(volumeKeys = v) } }
                Divider()
                Toggle("Okurken ekran açık kalsın", null, s.keepScreenOn) { v -> App.settings.update { it.copy(keepScreenOn = v) } }
                Divider()
                Choice("Ekran yönü", listOf(OrientationLock.NONE to "Serbest", OrientationLock.PORTRAIT to "Dikey", OrientationLock.LANDSCAPE to "Yatay"), s.orientation) { v -> App.settings.update { it.copy(orientation = v) } }
                Divider()
                Toggle("Açılışta son belgeyi aç", "Uygulama doğrudan kaldığın sayfada açılır", s.autoOpenLast) { v -> App.settings.update { it.copy(autoOpenLast = v) } }
                Divider()
                Toggle("Dokunma titreşimi", null, s.haptics) { v -> App.settings.update { it.copy(haptics = v) } }
                Divider()
                Choice("Sesli okuma hızı", listOf(0.8f to "0.8x", 1.0f to "1x", 1.25f to "1.25x", 1.5f to "1.5x"), s.ttsRate) { v -> App.settings.update { it.copy(ttsRate = v) } }
            }
        }
        item {
            Group("Dosyalar") {
                val cur = remember(resumeTick) { DefaultOpener.currentDefault(ctx) }
                val isDef = cur == ctx.packageName
                Action(
                    if (isDef) Icons.Outlined.CheckCircle else Icons.Outlined.OpenInNew,
                    if (isDef) "Nüsha varsayılan PDF açıcı" else "Varsayılan PDF açıcı yap",
                    when {
                        isDef -> "Telefondaki tüm PDF'ler doğrudan Nüsha'da açılır"
                        cur != null -> "Şu an: ${DefaultOpener.label(ctx, cur)} — dokun, Nüsha'ya geçir"
                        else -> "Şu an her seferinde soruluyor — dokun, Nüsha'yı seç"
                    },
                ) { if (!isDef) defaultHint = DefaultOpener.start(ctx) else DefaultOpener.openAppDefaults(ctx) }
                defaultHint?.let { if (!isDef) Text(it, Modifier.padding(start = 70.dp, end = 18.dp, bottom = 14.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            }
        }
        item {
            Group("Güncelleme") {
                Action(Icons.Outlined.SystemUpdate, "Sürüm ${Updater.current(ctx)}", updMsg ?: "Güncellemeleri denetlemek için dokun") {
                    if (checking) return@Action
                    checking = true; updMsg = "Denetleniyor…"
                    scope.launch {
                        val r = Updater.check(); checking = false
                        updMsg = when {
                            r == null -> Updater.lastError ?: "Denetlenemedi"
                            Updater.newer(r.version, Updater.current(ctx)) -> { upd = r; "Yeni sürüm var: ${r.version}" }
                            else -> "En güncel sürümü kullanıyorsun"
                        }
                    }
                }
                Divider()
                Action(Icons.Outlined.Code, "Proje sayfası", "github.com/${Updater.REPO}") {
                    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/${Updater.REPO}/releases"))) }
                }
            }
        }
        item {
            Group("Gizlilik") {
                Toggle("Uygulama kilidi", "Açılışta parmak izi, yüz tanıma ya da telefon şifresi ister", s.appLock) { v ->
                    if (v) {
                        val r = BiometricManager.from(ctx).canAuthenticate(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                        )
                        if (r == BiometricManager.BIOMETRIC_SUCCESS) App.settings.update { it.copy(appLock = true) }
                        else App.toast("Önce telefonuna ekran kilidi (PIN, desen ya da parmak izi) tanımlamalısın.")
                    } else App.settings.update { it.copy(appLock = false) }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 22.dp)) {
                SectionTitle("Köprü · Claude")
                Spacer(Modifier.height(10.dp))
                kopru.sync.KopruCard("Yalnızca gönderilir (Claude okur, değiştirmez): kütüphanedeki belgelerin notları ve vurgulanan metinler (belge adı, ders klasörü, sayfa) ile okuma oturumları (gün, belge, dakika). PDF dosyaları, çizimler, ses kayıtları ve kartlar telefonda kalır.")
            }
        }
        item {
            Group("Yedekleme") {
                Action(Icons.Outlined.Backup, "Yedek al", "Notlar, işaretler, çizimler ve kalınan sayfalar") { backupDialog = true }
                Divider()
                Action(Icons.Outlined.Restore, "Yedeği geri yükle", "Daha önce aldığın yedek dosyasını seç") { restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nüsha", style = MaterialTheme.typography.titleLarge)
                Text("Sürüm ${Updater.current(ctx)} · Sözlük dışında tamamen çevrimdışı", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                Text("PDF motoru: MuPDF (AGPL)", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
            }
        }
    }

    if (backupDialog) AlertDialog(
        onDismissRequest = { backupDialog = false }, shape = RoundedCornerShape(28.dp),
        title = { Text("Yedek al") },
        text = {
            Column {
                Text("Yedek dosyasını nereye kaydedeceğini seçeceksin (telefon hafızası, Google Drive vb.).")
                Spacer(Modifier.height(10.dp))
                Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { includePdfs = !includePdfs }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(includePdfs, { includePdfs = it })
                    Column {
                        Text("PDF dosyalarını da ekle")
                        Text("Dosya büyür ama tek başına her şeyi geri getirir", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { backupDialog = false; backupLauncher.launch("Nusha-yedek-${LocalDate.now()}.zip") }) { Text("Devam") } },
        dismissButton = { TextButton(onClick = { backupDialog = false }) { Text("Vazgeç") } },
    )
}

private val themeOptions = listOf(ReaderTheme.DAY to "Gündüz", ReaderTheme.SEPIA to "Sepya", ReaderTheme.GREEN to "Yeşil", ReaderTheme.NIGHT to "Gece")
private val modeOptions = listOf(ReadMode.PAGED to "Kitap modu", ReadMode.SCROLL to "Kaydırma")

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 22.dp)) {
        SectionTitle(title)
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth(), corner = 22.dp) { Column { content() } }
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(start = 18.dp), color = LocalExtra.current.cardBorder)

@Composable
private fun Toggle(title: String, sub: String?, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(value, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> Choice(title: String, options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (v, label) -> Chip(label, v == value) { onChange(v) } }
        }
    }
}

@Composable
private fun Action(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}
