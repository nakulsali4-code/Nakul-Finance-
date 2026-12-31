package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.SuvicharStore

class SuvicharWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val thought = SuvicharStore.nextThought(context)
        val (pos, total) = SuvicharStore.currentProgress(context)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(
                appWidgetId,
                buildRemoteViews(context, thought.text, thought.author, "$pos / $total")
            )
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_SUVICHAR) {
            val thought = SuvicharStore.nextThought(context)
            val (pos, total) = SuvicharStore.currentProgress(context)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SuvicharWidgetProvider::class.java))
            for (id in ids) {
                manager.updateAppWidget(
                    id,
                    buildRemoteViews(context, thought.text, thought.author, "$pos / $total")
                )
            }
        }
    }

    companion object {
        const val ACTION_NEXT_SUVICHAR = "com.aistudio.personalfinance.kxmpzq.ACTION_NEXT_SUVICHAR"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, SuvicharWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val thought = SuvicharStore.currentThought(appContext)
            val (pos, total) = SuvicharStore.currentProgress(appContext)
            val views = buildRemoteViews(appContext, thought.text, thought.author, "$pos / $total")
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = AppWidgetManager.getInstance(context)
                if (manager.isRequestPinAppWidgetSupported) {
                    val provider = ComponentName(context, SuvicharWidgetProvider::class.java)
                    manager.requestPinAppWidget(provider, null, null)
                } else {
                    false
                }
            } else {
                false
            }
        }

        private fun buildRemoteViews(
            context: Context,
            quoteText: String,
            author: String,
            counter: String
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_suvichar)
            views.setTextViewText(R.id.widget_suvichar_text, "“$quoteText”")
            views.setViewVisibility(R.id.widget_suvichar_counter, View.GONE)
            if (author.isNotBlank()) {
                views.setTextViewText(R.id.widget_suvichar_author, "— $author")
                views.setViewVisibility(R.id.widget_suvichar_author, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_suvichar_author, View.GONE)
            }

            val nextIntent = Intent(context, SuvicharWidgetProvider::class.java).apply {
                action = ACTION_NEXT_SUVICHAR
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                8811,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_suvichar_refresh, nextPending)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                8812,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_suvichar_root, openPending)
            return views
        }
    }
}
