package com.nusha.okuyucu.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.nusha.okuyucu.App
import com.nusha.okuyucu.MainActivity
import com.nusha.okuyucu.R
import com.nusha.okuyucu.data.Study

/** Tekrar widget'ı: "bugün 24 kart" ve tek dokunuşla başla. */
class ReviewWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { refresh(context, force = true) }

    companion object {
        const val ACTION_REVIEW = "com.nusha.okuyucu.REVIEW"
        private var last = ""
        fun refresh(context: Context, force: Boolean = false) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ReviewWidget::class.java))
            if (ids.isEmpty()) return
            val s = App.store.state.value
            val due = com.nusha.okuyucu.ui.yeni.bugunkuKartlar(s, App.settings.value).size
            val wrong = Study.dueWrongs(s).size + com.nusha.okuyucu.data.Yanlislar.bugunku(com.nusha.okuyucu.data.Ek.yanlis).size
            val sub = if (due > 0) "kart bekliyor" else if (wrong > 0) "kart, $wrong yanlış var" else "Bugün bitti"
            val key = "$due|$sub"
            if (!force && key == last) return
            last = key
            val v = RemoteViews(context.packageName, R.layout.widget_review)
            v.setTextViewText(R.id.wr_count, "$due")
            v.setTextViewText(R.id.wr_sub, sub)
            val i = Intent(context, MainActivity::class.java).apply { action = ACTION_REVIEW; flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
            val pi = PendingIntent.getActivity(context, 7, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.wr_root, pi)
            manager.updateAppWidget(ids, v)
        }
    }
}

/** Son yedi günün okuma çubukları. */
class BugunWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)
    companion object { fun refresh(context: Context) {
        val m = AppWidgetManager.getInstance(context); val ids = m.getAppWidgetIds(ComponentName(context, BugunWidget::class.java)); if (ids.isEmpty()) return
        val s = App.store.state.value; val g = (6 downTo 0).map { s.days[java.time.LocalDate.now().minusDays(it.toLong()).toString()]?.seconds ?: 0L }; val enCok = g.max().coerceAtLeast(1)
        val b = android.graphics.Bitmap.createBitmap(360, 192, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint().apply { isAntiAlias = true }
        g.forEachIndexed { i, x -> val h = 10f + 182f * x / enCok; p.color = if (i == 6) 0xFF2A3034.toInt() else 0xFF98A2A7.toInt(); c.drawRoundRect(i * 53f, 192 - h, i * 53f + 36, 192f, 8f, 8f, p) }
        val v = RemoteViews(context.packageName, R.layout.widget_bugun); v.setImageViewBitmap(R.id.wb_img, b); v.setTextViewText(R.id.wb_sub, if (g.last() < 60) "Henüz okumadın" else "${g.last() / 60} dk okudun")
        v.setOnClickPendingIntent(R.id.wb_root, PendingIntent.getActivity(context, 8, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)); m.updateAppWidget(ids, v)
    } }
}

/** Günün kartı: dokununca cevabı açılır, bir daha dokununca kapanır. */
class KartWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { refresh(context) }
    override fun onReceive(context: Context, intent: Intent) { if (intent.action == CEVIR) { acik = !acik; refresh(context) } else super.onReceive(context, intent) }
    companion object { private const val CEVIR = "com.nusha.okuyucu.CEVIR"; private var acik = false
        /** Yazılı cevabı olan kartlardan biri; yoksa yaklaşan sınavın formülü. */
        fun gunun(s: com.nusha.okuyucu.data.LibraryState): Triple<String, String, String> { val g = java.time.LocalDate.now(); val k = s.cards.filter { it.back.isNotBlank() }
            if (k.isNotEmpty()) return k[(g.toEpochDay() % k.size).toInt()].let { Triple("Günün kartı", it.title, it.back) }
            val f = com.nusha.okuyucu.ui.yeni.gununFormulleri(s, g).firstOrNull() ?: com.nusha.okuyucu.data.Formuller.hepsi().let { it[(g.toEpochDay() % it.size).toInt()] }; return Triple("Günün kartı, ${f.ders}", f.ad, f.yazi) }
        fun refresh(context: Context) { val m = AppWidgetManager.getInstance(context); val ids = m.getAppWidgetIds(ComponentName(context, KartWidget::class.java)); if (ids.isEmpty()) return
            val (u, q, a) = gunun(App.store.state.value); val v = RemoteViews(context.packageName, R.layout.widget_kart); v.setTextViewText(R.id.wk_ust, u); v.setTextViewText(R.id.wk_soru, q); v.setTextViewText(R.id.wk_alt, if (acik) a else "Dokun, cevabı gör")
            v.setOnClickPendingIntent(R.id.wk_root, PendingIntent.getBroadcast(context, 9, Intent(context, KartWidget::class.java).setAction(CEVIR), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)); m.updateAppWidget(ids, v) } }
}
