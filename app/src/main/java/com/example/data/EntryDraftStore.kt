package com.example.data

import android.content.Context
import com.example.model.PaymentMode
import com.example.model.TaskPriority
import com.example.ui.components.UnifiedEntryKind
import com.example.util.FinanceDateUtils

data class UnifiedEntryDraft(
    val hasDraft: Boolean = false,
    val entryKind: UnifiedEntryKind = UnifiedEntryKind.EXPENSE,
    val amountInput: String = "",
    val paidInput: String = "",
    val personName: String = "",
    val selectedCategoryId: String = "",
    val paymentMode: PaymentMode = PaymentMode.CASH,
    val dateKey: String = "",
    val dueDateKey: String = "",
    val timeText: String = "",
    val remark: String = "",
    val taskTitle: String = "",
    val taskDescription: String = "",
    val taskPriority: TaskPriority = TaskPriority.MEDIUM,
    val taskDueDateKey: String = "",
    val taskDueTimeText: String = "",
    val taskReminderEnabled: Boolean = true,
    val taskRepeatDaily: Boolean = false
)

object EntryDraftStore {
    private const val PREFS_NAME = "unified_entry_draft_prefs"

    private const val KEY_HAS_DRAFT = "has_draft"
    private const val KEY_KIND = "entry_kind"
    private const val KEY_AMOUNT = "amount_input"
    private const val KEY_PAID = "paid_input"
    private const val KEY_PERSON = "person_name"
    private const val KEY_CATEGORY_ID = "category_id"
    private const val KEY_PAYMENT_MODE = "payment_mode"
    private const val KEY_DATE_KEY = "date_key"
    private const val KEY_DUE_DATE_KEY = "due_date_key"
    private const val KEY_TIME_TEXT = "time_text"
    private const val KEY_REMARK = "remark"
    private const val KEY_TASK_TITLE = "task_title"
    private const val KEY_TASK_DESC = "task_desc"
    private const val KEY_TASK_PRIORITY = "task_priority"
    private const val KEY_TASK_DUE_DATE = "task_due_date"
    private const val KEY_TASK_DUE_TIME = "task_due_time"
    private const val KEY_TASK_REMINDER = "task_reminder"
    private const val KEY_TASK_REPEAT_DAILY = "task_repeat_daily"

    fun load(context: Context): UnifiedEntryDraft? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_DRAFT, false)) return null

        val kindRaw = prefs.getString(KEY_KIND, null)
        val kind = UnifiedEntryKind.entries.firstOrNull { it.name == kindRaw }
            ?: UnifiedEntryKind.EXPENSE
        val paymentRaw = prefs.getString(KEY_PAYMENT_MODE, null)
        val payment = PaymentMode.entries.firstOrNull { it.name == paymentRaw }
            ?: PaymentMode.CASH
        val priorityRaw = prefs.getString(KEY_TASK_PRIORITY, null)
        val priority = TaskPriority.fromRaw(priorityRaw.orEmpty())

        val draft = UnifiedEntryDraft(
            hasDraft = true,
            entryKind = kind,
            amountInput = prefs.getString(KEY_AMOUNT, "").orEmpty(),
            paidInput = prefs.getString(KEY_PAID, "").orEmpty(),
            personName = prefs.getString(KEY_PERSON, "").orEmpty(),
            selectedCategoryId = prefs.getString(KEY_CATEGORY_ID, "").orEmpty(),
            paymentMode = payment,
            dateKey = prefs.getString(KEY_DATE_KEY, "").orEmpty().ifBlank { FinanceDateUtils.todayDateKey() },
            dueDateKey = prefs.getString(KEY_DUE_DATE_KEY, "").orEmpty(),
            timeText = prefs.getString(KEY_TIME_TEXT, "").orEmpty().ifBlank { FinanceDateUtils.currentTimeText() },
            remark = prefs.getString(KEY_REMARK, "").orEmpty(),
            taskTitle = prefs.getString(KEY_TASK_TITLE, "").orEmpty(),
            taskDescription = prefs.getString(KEY_TASK_DESC, "").orEmpty(),
            taskPriority = priority,
            taskDueDateKey = prefs.getString(KEY_TASK_DUE_DATE, "").orEmpty(),
            taskDueTimeText = prefs.getString(KEY_TASK_DUE_TIME, "").orEmpty(),
            taskReminderEnabled = prefs.getBoolean(KEY_TASK_REMINDER, true),
            taskRepeatDaily = prefs.getBoolean(KEY_TASK_REPEAT_DAILY, false)
        )
        return if (hasMeaningfulContent(draft)) draft else null
    }

    fun hasMeaningfulContent(draft: UnifiedEntryDraft): Boolean {
        return draft.amountInput.isNotBlank() ||
            draft.paidInput.isNotBlank() ||
            draft.personName.isNotBlank() ||
            draft.remark.isNotBlank() ||
            draft.dueDateKey.isNotBlank() ||
            draft.taskTitle.isNotBlank() ||
            draft.taskDescription.isNotBlank()
    }

    fun save(context: Context, draft: UnifiedEntryDraft) {
        if (!hasMeaningfulContent(draft)) {
            clear(context)
            return
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_DRAFT, true)
            .putString(KEY_KIND, draft.entryKind.name)
            .putString(KEY_AMOUNT, draft.amountInput)
            .putString(KEY_PAID, draft.paidInput)
            .putString(KEY_PERSON, draft.personName)
            .putString(KEY_CATEGORY_ID, draft.selectedCategoryId)
            .putString(KEY_PAYMENT_MODE, draft.paymentMode.name)
            .putString(KEY_DATE_KEY, draft.dateKey)
            .putString(KEY_DUE_DATE_KEY, draft.dueDateKey)
            .putString(KEY_TIME_TEXT, draft.timeText)
            .putString(KEY_REMARK, draft.remark)
            .putString(KEY_TASK_TITLE, draft.taskTitle)
            .putString(KEY_TASK_DESC, draft.taskDescription)
            .putString(KEY_TASK_PRIORITY, draft.taskPriority.name)
            .putString(KEY_TASK_DUE_DATE, draft.taskDueDateKey)
            .putString(KEY_TASK_DUE_TIME, draft.taskDueTimeText)
            .putBoolean(KEY_TASK_REMINDER, draft.taskReminderEnabled)
            .putBoolean(KEY_TASK_REPEAT_DAILY, draft.taskRepeatDaily)
            .apply()
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
