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
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.DailyThought
import com.example.util.SuvicharStore
import com.example.widget.SuvicharWidgetProvider

class SuvicharNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!SuvicharStore.isPeriodicEnabled(context)) {
            SuvicharScheduler.cancel(context)
            return
        }
        val thought = SuvicharStore.nextThought(context)
        SuvicharScheduler.postNotification(context, thought)
        SuvicharWidgetProvider.updateAllWidgets(context)
    }
}

object SuvicharScheduler {
    private const val TAG = "SuvicharScheduler"
    const val CHANNEL_ID = "gujarati_suvichar_channel"
    private const val REQUEST_CODE = 9910
    private const val NOTIFICATION_ID = 9911
    private const val INTERVAL_10_MIN_MS = 10L * 60L * 1000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "સુવિચાર નોટિફિકેશન (દર 10 મિનિટે)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "દર 10 મિનિટે એક નવો પ્રેરણાદાયી ગુજરાતી સુવિચાર"
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        SuvicharStore.setPeriodicEnabled(appContext, enabled)
        if (enabled) {
            schedule(appContext)
        } else {
            cancel(appContext)
        }
    }

    fun scheduleIfEnabled(context: Context) {
        if (SuvicharStore.isPeriodicEnabled(context)) {
            schedule(context)
        }
    }

    fun schedule(context: Context) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(appContext)
        val firstTrigger = SystemClock.elapsedRealtime() + INTERVAL_10_MIN_MS
        try {
            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                firstTrigger,
                INTERVAL_10_MIN_MS,
                pendingIntent
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to schedule suvichar alarm", e)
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

    fun sendNow(context: Context) {
        val appContext = context.applicationContext
        val thought = SuvicharStore.nextThought(appContext)
        postNotification(appContext, thought)
        SuvicharWidgetProvider.updateAllWidgets(appContext)
    }

    fun postNotification(context: Context, thought: DailyThought) {
        val appContext = context.applicationContext
        ensureChannel(appContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping suvichar notification.")
                return
            }
        }

        val (pos, total) = SuvicharStore.currentProgress(appContext)
        val fullText = if (thought.author.isNotBlank()) {
            "“${thought.text}”\n— ${thought.author}"
        } else {
            "“${thought.text}”"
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

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("✨ આજનો સુવિચાર ($pos/$total)")
            .setContentText(thought.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullText))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "SecurityException posting suvichar notification", se)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SuvicharNotificationReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
