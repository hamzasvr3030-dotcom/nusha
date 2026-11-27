package com.nusha.okuyucu.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import com.nusha.okuyucu.App
import com.nusha.okuyucu.MainActivity
import com.nusha.okuyucu.R

class ContinueWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdater.refresh(context)
    }
}

object WidgetUpdater {
    const val ACTION_CONTINUE = "com.nusha.okuyucu.CONTINUE"
    const val EXTRA_DOC = "docId"
    private var lastKey: String? = null

    fun refreshIfChanged(context: Context) {
        val key = currentKey()
        if (key != lastKey) refresh(context)
    }

    private fun currentKey(): String {
        val s = App.store.state.value
        val d = s.libraryDocs().maxByOrNull { s.state(it.id).lastOpened } ?: return ""
        val st = s.state(d.id)
        return "${d.id}:${st.page}:${d.title}:${st.lastOpened > 0}"
    }

    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ContinueWidget::class.java))
        lastKey = currentKey()
        if (ids.isEmpty()) return
        val s = App.store.state.value
        val doc = s.libraryDocs().filter { s.state(it.id).lastOpened > 0 }.maxByOrNull { s.state(it.id).lastOpened }
        val views = RemoteViews(context.packageName, R.layout.widget_continue)
        if (doc == null) {
            views.setTextViewText(R.id.widget_title, "Henüz okunan belge yok")
            views.setTextViewText(R.id.widget_sub, "Nüsha'yı açıp bir PDF ekle")
            views.setViewVisibility(R.id.widget_progress, View.GONE)
            views.setImageViewResource(R.id.widget_cover, R.drawable.widget_cover_placeholder)
            val intent = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(R.id.widget_root,
                PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            val st = s.state(doc.id)
            val total = doc.pageCount.coerceAtLeast(1)
            views.setTextViewText(R.id.widget_title, doc.title)
            views.setTextViewText(R.id.widget_sub, "Sayfa ${st.page + 1} / $total · %${((st.page + 1) * 100 / total)}")
            views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
            views.setProgressBar(R.id.widget_progress, total, st.page + 1, false)
            val cover = App.store.coverFile(doc.id)
            val bmp = if (cover.exists()) runCatching {
                BitmapFactory.decodeFile(cover.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 })
            }.getOrNull() else null
            if (bmp != null) views.setImageViewBitmap(R.id.widget_cover, bmp)
            else views.setImageViewResource(R.id.widget_cover, R.drawable.widget_cover_placeholder)
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_CONTINUE
                putExtra(EXTRA_DOC, doc.id)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(R.id.widget_root,
                PendingIntent.getActivity(context, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        }
        manager.updateAppWidget(ids, views)
    }
}
