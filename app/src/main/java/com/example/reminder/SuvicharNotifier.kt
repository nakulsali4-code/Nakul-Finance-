package com.example.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.DailyThought
import com.example.util.SuvicharStore
import com.example.widget.SuvicharWidgetProvider

/**
 * Kept solely so any legacy 10-minute AlarmManager pending intent cancels itself cleanly
 * on update without posting timed notifications.
 */
class SuvicharNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SuvicharScheduler.cancel(context)
    }
}

object SuvicharScheduler {
    private const val TAG = "SuvicharScheduler"
    const val CHANNEL_ID = "gujarati_suvichar_full_channel"
    private const val LEGACY_SERVICE_CHANNEL_ID = "gujarati_suvichar_service_channel"
    private const val LEGACY_SCREEN_ON_CHANNEL_ID = "gujarati_suvichar_screen_on_channel"
    private const val REQUEST_CODE = 9910
    const val NOTIFICATION_ID = 9911
    const val LEGACY_SERVICE_NOTIFICATION_ID = 9912

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context.applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            // Clean up old channels whose cached IMPORTANCE_MIN / VISIBILITY_SECRET caused truncation
            runCatching { manager.deleteNotificationChannel(LEGACY_SERVICE_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel(LEGACY_SCREEN_ON_CHANNEL_ID) }
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "સુવિચાર (સ્ક્રીન ઓન થતા)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "મોબાઇલની સ્ક્રીન ઓન થતા તરત આખો પ્રેરણાદાયી ગુજરાતી સુવિચાર"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(false)
                    setSound(null, null)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        SuvicharStore.setScreenOnEnabled(appContext, enabled)
        cancel(appContext)
        clearLegacyServiceNotification(appContext)
        if (enabled) {
            SuvicharScreenOnService.start(appContext)
        } else {
            SuvicharScreenOnService.stop(appContext)
        }
    }

    fun scheduleIfEnabled(context: Context) {
        val appContext = context.applicationContext
        cancel(appContext)
        clearLegacyServiceNotification(appContext)
        if (SuvicharStore.isScreenOnEnabled(appContext) && hasNotificationPermission(appContext)) {
            SuvicharScreenOnService.start(appContext)
        } else {
            SuvicharScreenOnService.stop(appContext)
        }
    }

    fun clearLegacyServiceNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext)
                .cancel(LEGACY_SERVICE_NOTIFICATION_ID)
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, SuvicharNotificationReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    fun triggerOnScreenOn(context: Context) {
        val appContext = context.applicationContext
        if (!SuvicharStore.isScreenOnEnabled(appContext)) return
        if (!SuvicharStore.markAndCheckScreenOnCooldown(appContext)) return
        val thought = SuvicharStore.nextThought(appContext)
        postNotification(appContext, thought, ongoing = true, silentUpdate = false)
        SuvicharWidgetProvider.updateAllWidgets(appContext)
    }

    fun sendNow(context: Context) {
        val appContext = context.applicationContext
        val thought = SuvicharStore.nextThought(appContext)
        val keepOngoing = SuvicharStore.isScreenOnEnabled(appContext)
        postNotification(appContext, thought, ongoing = keepOngoing, silentUpdate = false)
        SuvicharWidgetProvider.updateAllWidgets(appContext)
    }

    private fun collapsedQuoteSizeDp(length: Int): Float = when {
        length <= 42 -> 13.0f
        length <= 62 -> 11.8f
        else -> 10.6f
    }

    fun buildNotification(
        context: Context,
        thought: DailyThought,
        ongoing: Boolean = true,
        silentUpdate: Boolean = false
    ): Notification {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        val titleText = "✨ આજનો સુવિચાર"
        val quotedText = "“${thought.text}”"
        val fullText = if (thought.author.isNotBlank()) {
            "$quotedText\n— ${thought.author}"
        } else {
            quotedText
        }

        val collapsedText = if (thought.author.isNotBlank()) {
            "$quotedText — ${thought.author}"
        } else {
            quotedText
        }

        val collapsedViews = RemoteViews(
            appContext.packageName,
            R.layout.notification_suvichar_collapsed
        ).apply {
            setTextViewText(R.id.notif_suvichar_title, titleText)
            setTextViewText(R.id.notif_suvichar_text, collapsedText)
            setTextViewTextSize(
                R.id.notif_suvichar_text,
                TypedValue.COMPLEX_UNIT_DIP,
                collapsedQuoteSizeDp(collapsedText.length)
            )
        }

        val expandedViews = RemoteViews(
            appContext.packageName,
            R.layout.notification_suvichar_expanded
        ).apply {
            setTextViewText(R.id.notif_suvichar_big_title, titleText)
            setTextViewText(R.id.notif_suvichar_big_text, quotedText)
            if (thought.author.isNotBlank()) {
                setTextViewText(R.id.notif_suvichar_big_author, "— ${thought.author}")
                setViewVisibility(R.id.notif_suvichar_big_author, View.VISIBLE)
            } else {
                setViewVisibility(R.id.notif_suvichar_big_author, View.GONE)
            }
        }

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Use custom full-width RemoteViews (without large icon or BigTextStyle override)
        // so Xiaomi MIUI / HyperOS lock screen displays the complete Gujarati quote
        // immediately in collapsed state without requiring the user to tap expand.
        return NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_suvichar_notif)
            .setContentTitle(titleText)
            .setContentText(fullText)
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setCustomHeadsUpContentView(expandedViews)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setOnlyAlertOnce(silentUpdate)
            .setContentIntent(contentIntent)
            .build()
    }

    fun postNotification(
        context: Context,
        thought: DailyThought,
        ongoing: Boolean = SuvicharStore.isScreenOnEnabled(context),
        silentUpdate: Boolean = false
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        clearLegacyServiceNotification(appContext)

        if (!hasNotificationPermission(appContext)) {
            Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping suvichar notification.")
            return
        }

        val notification = buildNotification(
            context = appContext,
            thought = thought,
            ongoing = ongoing,
            silentUpdate = silentUpdate
        )

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "SecurityException posting suvichar notification", se)
        }
    }
}
