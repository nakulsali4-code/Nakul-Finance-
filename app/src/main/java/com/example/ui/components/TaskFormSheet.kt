package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.util.WallpaperModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.TaskEntry
import com.example.model.TaskPriority
import com.example.ui.theme.LocalFinanceColors
import com.example.util.FinanceDateUtils
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskFormSheet(
    editingTask: TaskEntry?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onTestNotification: (title: String, body: String) -> Unit,
    onSave: (
        editingId: String?,
        title: String,
        description: String,
        priority: TaskPriority,
        completed: Boolean,
        dueDateKey: String,
        dueTimeText: String,
        reminderEnabled: Boolean,
        repeatDaily: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val financeColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultNextCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val defaultDate = remember { FinanceDateUtils.toDateKey(defaultNextCal.timeInMillis) }
    val defaultTime = remember {
        String.format(
            Locale.US,
            "%02d:%02d",
            defaultNextCal.get(Calendar.HOUR_OF_DAY),
            defaultNextCal.get(Calendar.MINUTE)
        )
    }

    var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var description by remember(editingTask) { mutableStateOf(editingTask?.description ?: "") }
    var priority by remember(editingTask) {
        mutableStateOf(editingTask?.parsedPriority ?: TaskPriority.MEDIUM)
    }
    var completed by remember(editingTask) { mutableStateOf(editingTask?.completed ?: false) }
    var dueDateKey by remember(editingTask) {
        mutableStateOf(editingTask?.dueDateKey?.ifBlank { null } ?: defaultDate)
    }
    var dueTimeText by remember(editingTask) {
        mutableStateOf(editingTask?.dueTimeText?.ifBlank { null } ?: defaultTime)
    }
    var reminderEnabled by remember(editingTask) {
        mutableStateOf(editingTask?.reminderEnabled ?: true)
    }
    var repeatDaily by remember(editingTask) {
        mutableStateOf(editingTask?.repeatDaily ?: false)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDeniedNote = !granted
    }

    fun requestNotificationPermissionIfNeeded(onGranted: (() -> Unit)? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                permissionDeniedNote = false
                onGranted?.invoke()
            }
        } else {
            onGranted?.invoke()
        }
    }

    fun submitTask() {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            validationError = "ટાસ્કનું નામ દાખલ કરો."
            return
        }
        if (reminderEnabled && !completed) {
            if (!repeatDaily) {
                val triggerMillis = FinanceDateUtils.combineDateAndTimeMillis(
                    dueDateKey,
                    dueTimeText
                )
                if (triggerMillis <= System.currentTimeMillis()) {
                    validationError = "સ્ક્રીન મેસેજ માટે આવનાર તારીખ અને સમય (ભવિષ્યનો સમય) પસંદ કરો."
                    return
                }
            }
            requestNotificationPermissionIfNeeded()
        }
        onSave(
            editingTask?.id,
            cleanTitle,
            description.trim(),
            priority,
            completed,
            dueDateKey,
            dueTimeText,
            reminderEnabled,
            repeatDaily
        )
    }

    WallpaperModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sticky Top Header with Save button pinned at the TOP
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_cancel)
                    )
                }
                Text(
                    text = if (editingTask != null) {
                        stringResource(R.string.tasks_edit)
                    } else {
                        stringResource(R.string.tasks_add)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submitTask() },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("task_save_btn")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 100) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("ટાસ્કનું નામ *") },
                placeholder = { Text("દા.ત. બેંકમાં જવાનું, બિલ ભરવાનું, ફોન કરવાનો") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 1000) {
                        description = it
                    }
                },
                label = { Text("ટાસ્કની વિગત (વૈકલ્પિક)") },
                placeholder = { Text("જે મેસેજ સ્ક્રીન પર જોવો હોય તે અહીં લખો…") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_description_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "પ્રાથમિકતા (Priority)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { option ->
                        val selected = priority == option
                        val containerColor = when (option) {
                            TaskPriority.HIGH -> financeColors.expenseContainer
                            TaskPriority.MEDIUM -> financeColors.debtAmberContainer
                            TaskPriority.LOW -> financeColors.incomeContainer
                        }
                        val labelColor = when (option) {
                            TaskPriority.HIGH -> financeColors.expense
                            TaskPriority.MEDIUM -> financeColors.debtAmber
                            TaskPriority.LOW -> financeColors.income
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { priority = option },
                            label = {
                                Text(
                                    text = option.gujaratiLabel,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = containerColor,
                                selectedLabelColor = labelColor
                            ),
                            modifier = Modifier.testTag("task_priority_${option.name.lowercase()}")
                        )
                    }
                    if (editingTask != null) {
                        FilterChip(
                            selected = completed,
                            onClick = { completed = !completed },
                            label = { Text(if (completed) "પૂર્ણ થયું" else "બાકી") },
                            modifier = Modifier.testTag("task_completed_chip")
                        )
                    }
                }
            }

            // Date & Time Selection Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "તારીખ અને સમય *",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.MINUTE, 15)
                                }
                                dueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                dueTimeText = String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE)
                                )
                                validationError = null
                            },
                            label = { Text("૧૫ મિનિટ પછી") }
                        )
                        AssistChip(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.HOUR_OF_DAY, 1)
                                }
                                dueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                dueTimeText = String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE)
                                )
                                validationError = null
                            },
                            label = { Text("૧ કલાક પછી") }
                        )
                        AssistChip(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    set(Calendar.HOUR_OF_DAY, 18)
                                    set(Calendar.MINUTE, 0)
                                    if (timeInMillis <= System.currentTimeMillis()) {
                                        add(Calendar.DAY_OF_MONTH, 1)
                                    }
                                }
                                dueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                dueTimeText = "18:00"
                                validationError = null
                            },
                            label = { Text("સાંજે 6:00") }
                        )
                        AssistChip(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_MONTH, 1)
                                }
                                dueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                dueTimeText = "09:00"
                                validationError = null
                            },
                            label = { Text("આવતીકાલે 9:00 AM") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("task_date_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(FinanceDateUtils.formatDisplayDate(dueDateKey))
                        }

                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("task_time_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(FinanceDateUtils.formatDisplayTime12h(dueTimeText))
                        }
                    }

                    // Screen Notification Reminder Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "સ્ક્રીન પર મેસેજ રિમાઇન્ડર",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "સેટ કરેલી તારીખ અને સમયે સ્ક્રીન પર નોટિફિકેશન મેસેજ આવશે",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                if (!enabled) {
                                    repeatDaily = false
                                }
                                validationError = null
                                if (enabled) {
                                    requestNotificationPermissionIfNeeded()
                                }
                            },
                            modifier = Modifier.testTag("task_reminder_switch")
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )

                    // Daily Repeat Reminder Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = if (repeatDaily) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Column {
                                Text(
                                    text = "દરરોજ રિમાઇન્ડર (Daily)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (repeatDaily) {
                                        "દરરોજ ${FinanceDateUtils.formatDisplayTime12h(dueTimeText)} વાગ્યે આપમેળે રિમાઇન્ડર આવશે"
                                    } else {
                                        "ચાલુ કરશો તો આ ટાસ્કનું રિમાઇન્ડર દરરોજ આ જ સમયે આવશે"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = repeatDaily,
                            onCheckedChange = { enabled ->
                                repeatDaily = enabled
                                if (enabled && !reminderEnabled) {
                                    reminderEnabled = true
                                    requestNotificationPermissionIfNeeded()
                                }
                                validationError = null
                            },
                            modifier = Modifier.testTag("task_repeat_daily_switch")
                        )
                    }

                    if (repeatDaily && reminderEnabled && !completed) {
                        val selectedMillis = FinanceDateUtils.combineDateAndTimeMillis(
                            dueDateKey,
                            dueTimeText
                        )
                        if (selectedMillis <= System.currentTimeMillis()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "આ સમય આજે વીતી ગયો છે — આવતીકાલે ${FinanceDateUtils.formatDisplayTime12h(dueTimeText)} થી દરરોજ રિમાઇન્ડર આવશે.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = reminderEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (permissionDeniedNote) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "નોટિફિકેશન બંધ છે — ફોનની Settings -> Apps -> Notifications માંથી ચાલુ કરશો તો જ સ્ક્રીન પર મેસેજ આવશે.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    requestNotificationPermissionIfNeeded {
                                        val previewTitle = title.trim().ifBlank { "ટાસ્ક રિમાઇન્ડર ટેસ્ટ" }
                                        val previewBody = description.trim().ifBlank {
                                            if (repeatDaily) {
                                                "દરરોજ • ${FinanceDateUtils.formatDisplayTime12h(dueTimeText)}"
                                            } else {
                                                "સમય: ${FinanceDateUtils.formatDisplayDate(dueDateKey)} • ${FinanceDateUtils.formatDisplayTime12h(dueTimeText)}"
                                            }
                                        }
                                        val titlePrefix = if (repeatDaily) "ટાસ્ક (દરરોજ)" else "ટાસ્ક"
                                        onTestNotification("$titlePrefix: $previewTitle", previewBody)
                                    }
                                },
                                modifier = Modifier.testTag("task_test_notification_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("અત્યારે ટેસ્ટ મેસેજ મોકલી ચકાસો")
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dueDateKey) {
            FinanceDateUtils.combineDateAndTimeMillis(dueDateKey, "12:00")
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        dueDateKey = FinanceDateUtils.toDateKey(millis)
                        validationError = null
                    }
                    showDatePicker = false
                }) {
                    Text("પસંદ કરો")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timeParts = dueTimeText.split(":")
        val initHour = timeParts.getOrNull(0)?.toIntOrNull() ?: 9
        val initMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("ટાસ્કનો સમય પસંદ કરો") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    dueTimeText = String.format(
                        Locale.US,
                        "%02d:%02d",
                        timePickerState.hour,
                        timePickerState.minute
                    )
                    validationError = null
                    showTimePicker = false
                }) {
                    Text("પસંદ કરો")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
