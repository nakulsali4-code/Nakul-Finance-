package com.example.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.CustomIconHelper
import com.example.util.SuvicharStore

/**
 * Lightweight silent foreground service that listens dynamically for Intent.ACTION_SCREEN_ON
 * (Android blocks manifest registration of ACTION_SCREEN_ON since API 26).
 * Whenever the user wakes/turns on the mobile screen, it delivers one fresh non-repeating
 * Gujarati Suvichar notification on the lock screen and refreshes the home widget.
 */
class SuvicharScreenOnService : Service() {
    private var screenOnReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        startSilentForeground()
        registerScreenOnReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!SuvicharStore.isScreenOnEnabled(this) || !SuvicharScheduler.hasNotificationPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startSilentForeground()
        if (screenOnReceiver == null) {
            registerScreenOnReceiver()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterScreenOnReceiver()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startSilentForeground() {
        ensureServiceChannel(this)
        val notification = buildServiceNotification(this)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    SERVICE_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(SERVICE_NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enter foreground for screen-on Suvichar", e)
            stopSelf()
        }
    }

    private fun registerScreenOnReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val ctx = context ?: return
                if (intent?.action == Intent.ACTION_SCREEN_ON) {
                    SuvicharScheduler.triggerOnScreenOn(ctx)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
        try {
            ContextCompat.registerReceiver(
                this,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            screenOnReceiver = receiver
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register ACTION_SCREEN_ON receiver", e)
        }
    }

    private fun unregisterScreenOnReceiver() {
        screenOnReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        screenOnReceiver = null
    }

    companion object {
        private const val TAG = "SuvicharScreenOnSvc"
        private const val SERVICE_CHANNEL_ID = "gujarati_suvichar_service_channel"
        private const val SERVICE_NOTIFICATION_ID = 9912

        fun start(context: Context) {
            val appContext = context.applicationContext
            if (!SuvicharStore.isScreenOnEnabled(appContext) ||
                !SuvicharScheduler.hasNotificationPermission(appContext)
            ) {
                return
            }
            val intent = Intent(appContext, SuvicharScreenOnService::class.java)
            try {
                ContextCompat.startForegroundService(appContext, intent)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start SuvicharScreenOnService", e)
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, SuvicharScreenOnService::class.java))
            }
        }

        private fun ensureServiceChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(SERVICE_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        SERVICE_CHANNEL_ID,
                        "સુવિચાર સ્ક્રીન-ઓન સેવા",
                        NotificationManager.IMPORTANCE_MIN
                    ).apply {
                        description = "મોબાઇલ સ્ક્રીન ઓન થતા સુવિચાર બતાવવા માટેની શાંત બેકગ્રાઉન્ડ સેવા"
                        setShowBadge(false)
                        enableVibration(false)
                        setSound(null, null)
                        lockscreenVisibility = Notification.VISIBILITY_SECRET
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        private fun buildServiceNotification(context: Context): Notification {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                SERVICE_NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val appIconBitmap = CustomIconHelper.loadNotificationIconBitmap(context, 128)
            val builder = NotificationCompat.Builder(context, SERVICE_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("સુવિચાર સ્ક્રીન-ઓન સેવા ચાલુ છે")
                .setContentText("સ્ક્રીન ઓન થતા નવો સુવિચાર આવશે")
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(pendingIntent)
            if (appIconBitmap != null) {
                builder.setLargeIcon(appIconBitmap)
            }
            return builder.build()
        }
    }
}

/**
 * Restarts the silent screen-on Suvichar listener after device reboot or app update.
 */
class SuvicharBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                SuvicharScheduler.cancel(context)
                SuvicharScheduler.scheduleIfEnabled(context)
            }
        }
    }
}
