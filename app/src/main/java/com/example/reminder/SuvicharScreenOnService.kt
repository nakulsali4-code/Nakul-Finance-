package com.example.reminder

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.util.SuvicharStore

/**
 * Lightweight silent foreground service that listens dynamically for Intent.ACTION_SCREEN_ON
 * (Android blocks manifest registration of ACTION_SCREEN_ON since API 26).
 * Uses the exact same notification ID as SuvicharScheduler so the lock screen always displays
 * the full untruncated Gujarati Suvichar directly — never a truncated service-status banner.
 */
class SuvicharScreenOnService : Service() {
    private var screenOnReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        startSuvicharForeground()
        registerScreenOnReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!SuvicharStore.isScreenOnEnabled(this) || !SuvicharScheduler.hasNotificationPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startSuvicharForeground()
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

    private fun startSuvicharForeground() {
        SuvicharScheduler.ensureChannel(this)
        SuvicharScheduler.clearLegacyServiceNotification(this)
        val notification = SuvicharScheduler.buildNotification(
            context = this,
            thought = SuvicharStore.currentThought(this),
            ongoing = true,
            silentUpdate = true
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    SuvicharScheduler.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(SuvicharScheduler.NOTIFICATION_ID, notification)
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
