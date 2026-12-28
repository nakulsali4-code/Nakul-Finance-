package com.example.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.CustomIconHelper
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
    const val CHANNEL_ID = "gujarati_suvichar_screen_on_channel"
    private const val REQUEST_CODE = 9910
    private const val NOTIFICATION_ID = 9911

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
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "સુવિચાર (સ્ક્રીન ઓન થતા)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "મોબાઇલની સ્ક્રીન ઓન થતા તરત એક નવો પ્રેરણાદાયી ગુજરાતી સુવિચાર"
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        SuvicharStore.setScreenOnEnabled(appContext, enabled)
        // Always cancel legacy 10-minute alarm
        cancel(appContext)
        if (enabled) {
            SuvicharScreenOnService.start(appContext)
        } else {
            SuvicharScreenOnService.stop(appContext)
        }
    }

    fun scheduleIfEnabled(context: Context) {
        val appContext = context.applicationContext
        // Always cancel legacy 10-minute alarm
        cancel(appContext)
        if (SuvicharStore.isScreenOnEnabled(appContext) && hasNotificationPermission(appContext)) {
            SuvicharScreenOnService.start(appContext)
        } else {
            SuvicharScreenOnService.stop(appContext)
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
        postNotification(appContext, thought)
        SuvicharWidgetProvider.updateAllWidgets(appContext)
    }

    fun sendNow(context: Context) {
        val appContext = context.applicationContext
        val thought = SuvicharStore.nextThought(appContext)
        postNotification(appContext, thought)
        SuvicharWidgetProvider.updateAllWidgets(appContext)
    }

    fun postNotification(context: Context, thought: DailyThought) {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        if (!hasNotificationPermission(appContext)) {
            Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping suvichar notification.")
            return
        }

        val (pos, total) = SuvicharStore.currentProgress(appContext)
        val titleText = "✨ આજનો સુવિચાર ($pos/$total)"
        val quotedText = "“${thought.text}”"
        val fullText = if (thought.author.isNotBlank()) {
            "$quotedText\n— ${thought.author}"
        } else {
            quotedText
        }

        val appIconBitmap = CustomIconHelper.loadNotificationIconBitmap(appContext)

        val compactViews = android.widget.RemoteViews(
            appContext.packageName,
            R.layout.notification_suvichar
        ).apply {
            if (appIconBitmap != null) {
                setImageViewBitmap(R.id.notif_suvichar_icon, appIconBitmap)
            } else {
                setImageViewResource(R.id.notif_suvichar_icon, R.mipmap.ic_launcher)
            }
            setTextViewText(R.id.notif_suvichar_title, titleText)
            setTextViewText(R.id.notif_suvichar_text, quotedText)
            if (thought.author.isNotBlank()) {
                setTextViewText(R.id.notif_suvichar_author, "— ${thought.author}")
                setViewVisibility(R.id.notif_suvichar_author, android.view.View.VISIBLE)
            } else {
                setViewVisibility(R.id.notif_suvichar_author, android.view.View.GONE)
            }
        }

        val bigViews = android.widget.RemoteViews(
            appContext.packageName,
            R.layout.notification_suvichar_big
        ).apply {
            if (appIconBitmap != null) {
                setImageViewBitmap(R.id.notif_suvichar_big_icon, appIconBitmap)
            } else {
                setImageViewResource(R.id.notif_suvichar_big_icon, R.mipmap.ic_launcher)
            }
            setTextViewText(R.id.notif_suvichar_big_title, titleText)
            setTextViewText(R.id.notif_suvichar_big_text, quotedText)
            if (thought.author.isNotBlank()) {
                setTextViewText(R.id.notif_suvichar_big_author, "— ${thought.author}")
                setViewVisibility(R.id.notif_suvichar_big_author, android.view.View.VISIBLE)
            } else {
                setViewVisibility(R.id.notif_suvichar_big_author, android.view.View.GONE)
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

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText(fullText)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactViews)
            .setCustomBigContentView(bigViews)
            .setCustomHeadsUpContentView(bigViews)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
        if (appIconBitmap != null) {
            builder.setLargeIcon(appIconBitmap)
        }
        val notification = builder.build()

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "SecurityException posting suvichar notification", se)
        }
    }
}
