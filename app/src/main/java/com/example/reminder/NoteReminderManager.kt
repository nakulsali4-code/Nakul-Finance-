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
import com.example.model.TaskEntry

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemType = intent.getStringExtra(EXTRA_ITEM_TYPE).orEmpty().ifBlank { TYPE_NOTE }
        val isTask = itemType == TYPE_TASK
        val itemId = intent.getStringExtra(EXTRA_ITEM_ID)
            ?: intent.getStringExtra(EXTRA_NOTE_ID).orEmpty()
        val defaultTitle = if (isTask) "ટાસ્ક રિમાઇન્ડર" else "નોંધ રિમાઇન્ડર"
        val defaultBody = if (isTask) {
            "તમારો નક્કી કરેલો ટાસ્ક પૂર્ણ કરવાનો સમય થઈ ગયો છે."
        } else {
            "તમારી નોંધ માટે રિમાઇન્ડર છે."
        }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { defaultTitle }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty().ifBlank { defaultBody }

        showReminderNotification(
            context = context,
            itemType = itemType,
            itemId = itemId,
            title = title,
            body = body
        )
    }

    companion object {
        private const val TAG = "ReminderReceiver"
        const val CHANNEL_ID = "finance_notes_reminders"
        const val TASKS_CHANNEL_ID = "finance_tasks_reminders"
        const val EXTRA_NOTE_ID = "extra_note_id"
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_ITEM_TYPE = "extra_item_type"
        const val EXTRA_OPEN_SCREEN = "extra_open_screen"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val TYPE_NOTE = "NOTE"
        const val TYPE_TASK = "TASK"
        const val SCREEN_NOTES = "NOTES"
        const val SCREEN_TASKS = "TASKS"

        fun showReminderNotification(
            context: Context,
            itemType: String,
            itemId: String,
            title: String,
            body: String
        ) {
            val isTask = itemType == TYPE_TASK
            val channelId = if (isTask) TASKS_CHANNEL_ID else CHANNEL_ID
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

            val notificationKey = if (isTask) "task_$itemId" else itemId
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NOTE_ID, itemId)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_OPEN_SCREEN, if (isTask) SCREEN_TASKS else SCREEN_NOTES)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationKey.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(notificationKey.hashCode(), notification)
            } catch (se: SecurityException) {
                Log.w(TAG, "Unable to post reminder notification", se)
            }
        }

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val notesChannel = NotificationChannel(
                        CHANNEL_ID,
                        "નોંધ અને રિમાઇન્ડર",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "તમારી સાચવેલી નોંધો માટે સમયસર રિમાઇન્ડર"
                        enableVibration(true)
                    }
                    manager.createNotificationChannel(notesChannel)
                }
                if (manager.getNotificationChannel(TASKS_CHANNEL_ID) == null) {
                    val tasksChannel = NotificationChannel(
                        TASKS_CHANNEL_ID,
                        "ટાસ્ક રિમાઇન્ડર મેસેજ",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "તમારા ટાસ્ક માટે નક્કી કરેલી તારીખ અને સમયે સ્ક્રીન પર મેસેજ"
                        enableVibration(true)
                        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    }
                    manager.createNotificationChannel(tasksChannel)
                }
            }
        }
    }
}

class NoteReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ReminderReceiver.ensureNotificationChannel(appContext)
    }

    fun isGlobalRemindersEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    fun setGlobalRemindersEnabled(
        enabled: Boolean,
        notes: List<NoteEntry>,
        tasks: List<TaskEntry>
    ) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        syncAllReminders(notes)
        syncAllTaskReminders(tasks)
    }

    fun syncAllReminders(notes: List<NoteEntry>) {
        notes.forEach { scheduleOrCancel(it) }
    }

    fun syncAllTaskReminders(tasks: List<TaskEntry>) {
        tasks.forEach { scheduleOrCancelTask(it) }
    }

    fun scheduleOrCancel(note: NoteEntry) {
        if (note.id.isBlank()) return
        val shouldSchedule = isGlobalRemindersEnabled() &&
            note.reminderEnabled &&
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

    fun scheduleOrCancelTask(task: TaskEntry) {
        if (task.id.isBlank()) return
        val shouldSchedule = isGlobalRemindersEnabled() &&
            task.reminderEnabled &&
            !task.completed &&
            task.dueAtMillis > System.currentTimeMillis()
        if (shouldSchedule) {
            val detail = task.description.ifBlank {
                "ટાસ્ક સમય: ${task.dueTimeText} (${task.parsedPriority.gujaratiLabel})"
            }
            scheduleTaskReminder(
                taskId = task.id,
                title = "ટાસ્ક: ${task.title}",
                body = detail,
                triggerAtMillis = task.dueAtMillis
            )
        } else {
            cancelTaskReminder(task.id)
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
            putExtra(ReminderReceiver.EXTRA_ITEM_TYPE, ReminderReceiver.TYPE_NOTE)
            putExtra(ReminderReceiver.EXTRA_ITEM_ID, noteId)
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

    fun scheduleTaskReminder(
        taskId: String,
        title: String,
        body: String,
        triggerAtMillis: Long
    ) {
        val manager = alarmManager ?: return
        if (taskId.isBlank() || triggerAtMillis <= System.currentTimeMillis()) {
            cancelTaskReminder(taskId)
            return
        }
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ITEM_TYPE, ReminderReceiver.TYPE_TASK)
            putExtra(ReminderReceiver.EXTRA_ITEM_ID, taskId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        val requestCode = "task_$taskId".hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule task reminder", e)
        }
    }

    fun showTestTaskNotification(title: String, body: String) {
        ReminderReceiver.showReminderNotification(
            context = appContext,
            itemType = ReminderReceiver.TYPE_TASK,
            itemId = "test_preview",
            title = title.ifBlank { "ટાસ્ક રિમાઇન્ડર ટેસ્ટ" },
            body = body.ifBlank { "સરસ! તમારા ફોનમાં ટાસ્કનો સ્ક્રીન મેસેજ આ રીતે આવશે." }
        )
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

    fun cancelTaskReminder(taskId: String) {
        val manager = alarmManager ?: return
        if (taskId.isBlank()) return
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val requestCode = "task_$taskId".hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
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
        const val PREFS_NAME = "app_reminders_prefs"
        const val KEY_ENABLED = "global_reminders_enabled"
    }
}
