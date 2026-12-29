package com.nusha.okuyucu.ui.reader

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.nusha.okuyucu.MainActivity
import com.nusha.okuyucu.R

/** Kayıt sürerken bildirimi tutar; ekran kapansa da mikrofon açık kalır. */
class KayitServisi : Service() {
    private var uyanik: PowerManager.WakeLock? = null
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "DUR") { AudioNotes.stop(this); stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("kayit", "Ses kaydı", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "kayit").setSmallIcon(R.drawable.ic_launcher_monochrome).setContentTitle("Ders kaydediliyor").setUsesChronometer(true).setWhen(AudioNotes.startedAt).setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 71, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .addAction(Notification.Action.Builder(null, "Bitir", PendingIntent.getService(this, 72, Intent(this, KayitServisi::class.java).setAction("DUR"), PendingIntent.FLAG_IMMUTABLE)).build()).build()
        runCatching { if (Build.VERSION.SDK_INT >= 30) startForeground(71, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(71, n) }.onFailure { stopSelf(); return START_NOT_STICKY }
        if (uyanik == null) uyanik = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nusha:kayit").apply { acquire(5 * 3600_000L) }
        return START_NOT_STICKY
    }
    override fun onDestroy() { runCatching { uyanik?.release() }; super.onDestroy() }
    companion object {
        fun basla(c: Context) { runCatching { c.startForegroundService(Intent(c, KayitServisi::class.java)) } }
        fun bitir(c: Context) { runCatching { c.stopService(Intent(c, KayitServisi::class.java)) } }
    }
}
