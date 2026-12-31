package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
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
        for (appWidgetId in appWidgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            appWidgetManager.updateAppWidget(
                appWidgetId,
                buildRemoteViews(context, thought.text, thought.author, options)
            )
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val thought = SuvicharStore.currentThought(context)
        appWidgetManager.updateAppWidget(
            appWidgetId,
            buildRemoteViews(context, thought.text, thought.author, newOptions)
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_SUVICHAR) {
            val thought = SuvicharStore.nextThought(context)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SuvicharWidgetProvider::class.java))
            for (id in ids) {
                val options = manager.getAppWidgetOptions(id)
                manager.updateAppWidget(
                    id,
                    buildRemoteViews(context, thought.text, thought.author, options)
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
            for (id in ids) {
                val options = manager.getAppWidgetOptions(id)
                manager.updateAppWidget(
                    id,
                    buildRemoteViews(appContext, thought.text, thought.author, options)
                )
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

        private fun computeIdealTextSizeDp(quoteLength: Int, widgetMinHeightDp: Int, widgetMinWidthDp: Int): Float {
            // Use DP (instead of SP) for widget RemoteViews so oversized launcher font scales
            // never push the second half of a Gujarati quote outside the widget frame.
            var size = when {
                quoteLength <= 42 -> 15.5f
                quoteLength <= 62 -> 14.0f
                quoteLength <= 82 -> 13.0f
                else -> 12.0f
            }
            if (widgetMinHeightDp in 1..105) {
                size -= 1.8f
            } else if (widgetMinHeightDp in 106..125) {
                size -= 0.8f
            }
            if (widgetMinWidthDp in 1..220) {
                size -= 1.0f
            }
            return size.coerceIn(10.5f, 15.5f)
        }

        private fun buildRemoteViews(
            context: Context,
            quoteText: String,
            author: String,
            options: Bundle?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_suvichar)
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val textSizeDp = computeIdealTextSizeDp(quoteText.length, minHeightDp, minWidthDp)

            views.setTextViewText(R.id.widget_suvichar_text, "“$quoteText”")
            views.setTextViewTextSize(
                R.id.widget_suvichar_text,
                TypedValue.COMPLEX_UNIT_DIP,
                textSizeDp
            )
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
