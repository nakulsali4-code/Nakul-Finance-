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
import com.example.model.NoteEntry

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(EXTRA_NOTE_ID).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "નોંધ રિમાઇન્ડર" }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty().ifBlank { "તમારી નોંધ માટે રિમાઇન્ડર છે." }

        ensureNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "POST_NOTIFICATIONS permission not granted; skipping reminder notification.")
                return
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            noteId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(noteId.hashCode(), notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "Unable to post reminder notification", se)
        }
    }

    companion object {
        private const val TAG = "ReminderReceiver"
        const val CHANNEL_ID = "finance_notes_reminders"
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "નોંધ અને રિમાઇન્ડર",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "તમારી સાચવેલી નોંધો માટે સમયસર રિમાઇન્ડર"
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}

class NoteReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    init {
        ReminderReceiver.ensureNotificationChannel(appContext)
    }

    fun syncAllReminders(notes: List<NoteEntry>) {
        notes.forEach { scheduleOrCancel(it) }
    }

    fun scheduleOrCancel(note: NoteEntry) {
        if (note.id.isBlank()) return
        val shouldSchedule = note.reminderEnabled &&
            !note.completed &&
            note.reminderAtMillis > System.currentTimeMillis()
        if (shouldSchedule) {
            scheduleReminder(
                noteId = note.id,
                title = note.title,
                body = note.content,
                triggerAtMillis = note.reminderAtMillis
            )
        } else {
            cancelReminder(note.id)
        }
    }

    fun scheduleReminder(
        noteId: String,
        title: String,
        body: String,
        triggerAtMillis: Long
    ) {
        val manager = alarmManager ?: return
        if (noteId.isBlank() || triggerAtMillis <= System.currentTimeMillis()) {
            cancelReminder(noteId)
            return
        }
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_NOTE_ID, noteId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule note reminder", e)
        }
    }

    fun cancelReminder(noteId: String) {
        val manager = alarmManager ?: return
        if (noteId.isBlank()) return
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private companion object {
        const val TAG = "NoteReminderScheduler"
    }
}
