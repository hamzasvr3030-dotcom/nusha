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
            val due = Study.dueCards(s, newLimit = App.settings.value.dailyNew).size
            val wrong = Study.dueWrongs(s).size
            val exam = Study.nextExam(s)
            val sub = listOfNotNull(if (due > 0) "yaklaşık ${Study.minutesFor(due)} dk" else "bugünlük bitti", if (wrong > 0) "$wrong yanlış" else null,
                exam?.let { "${Study.folderName(s, it.folderId)} ${it.day - Study.today()} gün" }).joinToString(" · ")
            val key = "$due|$sub"
            if (!force && key == last) return
            last = key
            val v = RemoteViews(context.packageName, R.layout.widget_review)
            v.setTextViewText(R.id.wr_count, "$due kart")
            v.setTextViewText(R.id.wr_sub, sub)
            val i = Intent(context, MainActivity::class.java).apply { action = ACTION_REVIEW; flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
            val pi = PendingIntent.getActivity(context, 7, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.wr_root, pi); v.setOnClickPendingIntent(R.id.wr_btn, pi)
            manager.updateAppWidget(ids, v)
        }
    }
}
