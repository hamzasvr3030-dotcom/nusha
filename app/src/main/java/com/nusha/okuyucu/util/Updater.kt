package com.nusha.okuyucu.util

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.nusha.okuyucu.App
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

// ============================ Uygulama içi güncelleme ============================
object Updater {
    const val REPO = "hamzasvr3030-dotcom/nusha"
    data class Rel(val version: String, val notes: String, val apkUrl: String, val size: Long)

    @Volatile var lastError: String? = null

    fun current(ctx: Context): String = try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0" } catch (_: Exception) { "0" }

    fun newer(a: String, b: String): Boolean {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }; val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) { val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }; if (d != 0) return d > 0 }
        return false
    }

    suspend fun check(): Rel? = withContext(Dispatchers.IO) {
        lastError = null
        // Kasa kuruluysa GitHub'a gitme: Kasa zaten denetliyor ve güncelleme bildirimi atıyor.
        kasa.sdk.KasaSdk.appContext()?.let { kasa.sdk.KasaSdk.latest(it) }?.let { k ->
            if (!k.known) { lastError = "Kasa henüz denetlemedi — Kasa'yı açınca güncellemeler görünür"; return@withContext null }
            if (k.version.isBlank()) return@withContext null
            if (k.url.isBlank()) { lastError = "Bu sürüm Kasa'dan kurulur"; return@withContext null }
            return@withContext Rel(k.version, k.notes, k.url, k.size)
        }
        try {
            val c = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
            c.setRequestProperty("Accept", "application/vnd.github+json"); c.setRequestProperty("User-Agent", "Nusha-Android")
            c.connectTimeout = 10000; c.readTimeout = 10000
            val code = c.responseCode
            if (code != 200) { lastError = if (code == 403 || code == 429) "GitHub geçici olarak sınırladı, birkaç dakika sonra dene" else "Sunucu yanıtı: HTTP $code"; return@withContext null }
            val o = JSONObject(c.inputStream.bufferedReader().readText())
            val assets = o.getJSONArray("assets")
            var url = ""; var size = 0L
            for (i in 0 until assets.length()) { val a = assets.getJSONObject(i); if (a.getString("name").endsWith(".apk")) { url = a.getString("browser_download_url"); size = a.optLong("size") } }
            if (url.isEmpty()) { lastError = "Sürümde APK dosyası yok"; null } else Rel(o.getString("tag_name").removePrefix("v"), o.optString("body"), url, size)
        } catch (e: Exception) { lastError = "İnternete bağlanılamadı (${e.javaClass.simpleName})"; null }
    }

    suspend fun download(ctx: Context, r: Rel, progress: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
        lastError = null
        val f = File(ctx.cacheDir, "update/Nusha-${r.version}.apk"); f.parentFile?.mkdirs()
        if (f.exists() && r.size > 0 && f.length() == r.size) { progress(1f); return@withContext f }
        val part = File(f.path + ".part")
        try {
            var url = r.apkUrl; var c: HttpURLConnection; var hops = 0
            while (true) {
                c = URL(url).openConnection() as HttpURLConnection
                c.instanceFollowRedirects = false; c.setRequestProperty("User-Agent", "Nusha-Android")
                c.connectTimeout = 15000; c.readTimeout = 30000
                val code = c.responseCode
                if (code in 300..399 && hops++ < 6) { url = c.getHeaderField("Location") ?: break; c.disconnect(); continue }
                if (code != 200) { lastError = "İndirme hatası: HTTP $code"; return@withContext null }
                break
            }
            val total = c.contentLengthLong.takeIf { it > 0 } ?: r.size
            c.inputStream.use { i -> FileOutputStream(part).use { o ->
                val buf = ByteArray(64 * 1024); var done = 0L
                while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; if (total > 0) progress(done.toFloat() / total) }
            } }
            if (r.size > 0 && part.length() != r.size) { lastError = "İndirme yarım kaldı, tekrar dene"; part.delete(); return@withContext null }
            f.delete(); part.renameTo(f)
            f.parentFile?.listFiles()?.filter { it.name != f.name }?.forEach { it.delete() }
            f
        } catch (e: Exception) { lastError = "İndirme kesildi (${e.javaClass.simpleName})"; part.delete(); null }
    }

    /** Yeni sürüm bildirimi (bilgi Kasa'dan gelir; GitHub istek sınırı harcanmaz). */
    fun notifyUpdate(ctx: Context, r: Rel) {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java) ?: return
        nm.createNotificationChannel(android.app.NotificationChannel("guncelleme", "Güncellemeler", android.app.NotificationManager.IMPORTANCE_DEFAULT))
        val open = ctx.packageManager.getLaunchIntentForPackage("com.kasa.merkez") ?: ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return
        val pi = PendingIntent.getActivity(ctx, 41, open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        val n = android.app.Notification.Builder(ctx, "guncelleme").setSmallIcon(com.nusha.okuyucu.R.drawable.ic_launcher_monochrome)
            .setContentTitle("Nüsha ${r.version} hazır").setContentText(r.notes.lineSequence().firstOrNull { it.isNotBlank() && !it.startsWith("#") }?.removePrefix("- ") ?: "Dokun ve güncelle")
            .setContentIntent(pi).setAutoCancel(true).build()
        runCatching { nm.notify(4101, n) }
    }

    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun install(ctx: Context, f: File): Boolean {
        if (!canInstall(ctx)) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return false
        }
        lastError = null
        runCatching { App.store.saveNow() }
        try {
            val pi = ctx.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(ctx.packageName)
            val id = pi.createSession(params)
            pi.openSession(id).use { s ->
                s.openWrite("base.apk", 0, f.length()).use { out -> f.inputStream().use { it.copyTo(out, 1 shl 16) }; s.fsync(out) }
                val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                val sender = PendingIntent.getBroadcast(ctx, id, Intent(ctx, InstallReceiver::class.java).setPackage(ctx.packageName), flags or PendingIntent.FLAG_UPDATE_CURRENT).intentSender
                s.commit(sender)
            }
        } catch (e: Exception) {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        return true
    }
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { try { context.startActivity(it) } catch (_: Exception) { Updater.lastError = "Kurulum ekranı açılamadı" } }
            }
            PackageInstaller.STATUS_SUCCESS -> Updater.lastError = null
            else -> Updater.lastError = "Kurulum başarısız: " + (intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "bilinmeyen hata")
        }
    }
}

// ============================ Varsayılan açıcı ============================
/**
 * Android bir uygulamanın kendini sessizce varsayılan yapmasına izin vermez.
 * Burada: (1) Nüsha şu an varsayılan mı diye bakılır, (2) değilse önce eski
 * varsayılanın "varsayılanları temizle" ayarı, ardından "Her zaman" seçilebilen
 * bir açma penceresi gösterilir.
 */
object DefaultOpener {
    private fun sample(ctx: Context): Intent {
        val f = File(ctx.cacheDir, "varsayilan-test.pdf")
        if (!f.exists()) runCatching { f.writeText("%PDF-1.4\n%%EOF\n") }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** null: hiçbir uygulama varsayılan değil (her seferinde sorar). */
    fun currentDefault(ctx: Context): String? {
        val ri = ctx.packageManager.resolveActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://x/a.pdf"), "application/pdf"), PackageManager.MATCH_DEFAULT_ONLY)
            ?: return null
        val pkg = ri.activityInfo?.packageName ?: return null
        if (pkg == "android" || pkg.contains("resolver") || pkg.contains("intentresolver")) return null
        return pkg
    }

    fun isDefault(ctx: Context) = currentDefault(ctx) == ctx.packageName

    fun label(ctx: Context, pkg: String): String = runCatching {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    /** Başka bir uygulama varsayılansa onun ayar sayfasını açar; değilse "Her zaman" seçtirilecek pencereyi. */
    fun start(ctx: Context): String {
        val cur = currentDefault(ctx)
        if (cur != null && cur != ctx.packageName) {
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$cur")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            return "${label(ctx, cur)} şu an varsayılan. Açılan sayfada \"Varsayılan olarak aç\" > \"Varsayılanları temizle\"ye dokun, sonra buraya dönüp tekrar dene."
        }
        val pick = sample(ctx).setComponent(null)
        return try {
            // Tek seçenek görünmesin diye seçiciyi sistem çözümleyicisine bırakıyoruz.
            ctx.startActivity(pick.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "Listeden Nüsha'yı seç ve \"Her zaman\"a dokun."
        } catch (_: Exception) {
            openAppDefaults(ctx); "Ayarlarda \"Desteklenen bağlantıları aç\" seçeneğini aç."
        }
    }

    fun openAppDefaults(ctx: Context) {
        val i = if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.parse("package:${ctx.packageName}"))
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
        runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Ayar ekranından gönderilen deneme dosyası mı? (kitaplığa eklenmez) */
    fun isProbe(uri: Uri?) = uri?.lastPathSegment?.endsWith("varsayilan-test.pdf") == true
}
