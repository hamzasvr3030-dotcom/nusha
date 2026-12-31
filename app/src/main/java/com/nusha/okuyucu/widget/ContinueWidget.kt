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
            views.setImageViewBitmap(R.id.widget_kapak, Ciz.kapak("Nüsha")); views.setTextViewText(R.id.widget_dugme, "Aç"); views.setTextViewText(R.id.widget_kart, ""); views.setTextViewText(R.id.widget_title, "Masan boş")
            views.setTextViewText(R.id.widget_sub, "Bir PDF ekle, buradan sürdür")
            val intent = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(R.id.widget_root,
                PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            val st = s.state(doc.id)
            val total = doc.pageCount.coerceAtLeast(1)
            views.setImageViewBitmap(R.id.widget_kapak, Ciz.kapak(doc.title)); views.setTextViewText(R.id.widget_title, doc.title); val k = com.nusha.okuyucu.ui.yeni.bugunkuKartlar(s, App.settings.value).size; views.setTextViewText(R.id.widget_kart, if (k > 0) "$k kart" else "")
            views.setTextViewText(R.id.widget_sub, "Sayfa ${st.page + 1}, %${((st.page + 1) * 100 / total)}")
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
