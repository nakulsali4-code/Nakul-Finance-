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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.example.model.NoteEntry
import com.example.util.FinanceDateUtils
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteFormSheet(
    editingNote: NoteEntry?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
        title: String,
        content: String,
        pinned: Boolean,
        completed: Boolean,
        reminderEnabled: Boolean,
        reminderDateKey: String,
        reminderTimeText: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultNextCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
    }
    val defaultDate = remember {
        FinanceDateUtils.toDateKey(defaultNextCal.timeInMillis)
    }
    val defaultTime = remember {
        String.format(
            Locale.US,
            "%02d:%02d",
            defaultNextCal.get(Calendar.HOUR_OF_DAY),
            defaultNextCal.get(Calendar.MINUTE)
        )
    }

    var title by remember(editingNote) { mutableStateOf(editingNote?.title ?: "") }
    var content by remember(editingNote) { mutableStateOf(editingNote?.content ?: "") }
    var pinned by remember(editingNote) { mutableStateOf(editingNote?.pinned ?: false) }
    var completed by remember(editingNote) { mutableStateOf(editingNote?.completed ?: false) }
    var reminderEnabled by remember(editingNote) {
        mutableStateOf(editingNote?.reminderEnabled ?: false)
    }
    var reminderDateKey by remember(editingNote) {
        mutableStateOf(editingNote?.reminderDateKey?.ifBlank { null } ?: defaultDate)
    }
    var reminderTimeText by remember(editingNote) {
        mutableStateOf(editingNote?.reminderTimeText?.ifBlank { null } ?: defaultTime)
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

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                permissionDeniedNote = false
            }
        }
    }

    fun submitNote() {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            validationError = "નોંધનું શીર્ષક દાખલ કરો."
            return
        }
        if (reminderEnabled && !completed) {
            val triggerMillis = FinanceDateUtils.combineDateAndTimeMillis(
                reminderDateKey,
                reminderTimeText
            )
            if (triggerMillis <= System.currentTimeMillis()) {
                validationError = "રિમાઇન્ડર માટે આવનાર સમય (ભવિષ્યનો સમય) પસંદ કરો."
                return
            }
        }
        onSave(
            editingNote?.id,
            cleanTitle,
            content.trim(),
            pinned,
            completed,
            reminderEnabled,
            if (reminderEnabled) reminderDateKey else "",
            if (reminderEnabled) reminderTimeText else ""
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
                    text = if (editingNote != null) {
                        stringResource(R.string.notes_edit)
                    } else {
                        stringResource(R.string.notes_add)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submitNote() },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("note_save_btn")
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
                label = { Text("નોંધનું શીર્ષક *") },
                placeholder = { Text("દા.ત. લાઇટ બિલ, EMI તારીખ, બેંક કામ") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )

            OutlinedTextField(
                value = content,
                onValueChange = {
                    if (it.length <= 2000) {
                        content = it
                    }
                },
                label = { Text("નોંધની વિગત") },
                placeholder = { Text("તમારી જરૂરી વિગત કે યાદી લખો…") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = pinned,
                    onClick = { pinned = !pinned },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text("ઉપર પિન કરો") },
                    modifier = Modifier.testTag("note_pin_chip")
                )
                if (editingNote != null) {
                    FilterChip(
                        selected = completed,
                        onClick = { completed = !completed },
                        label = { Text(if (completed) "પૂર્ણ થયું" else "પૂર્ણ ગણો") },
                        modifier = Modifier.testTag("note_completed_chip")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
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
                                    text = "રિમાઇન્ડર સેટ કરો",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "નક્કી કરેલા સમયે ફોનમાં નોટિફિકેશન આવશે",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                validationError = null
                                if (enabled) {
                                    ensureNotificationPermissionIfNeeded()
                                }
                            },
                            modifier = Modifier.testTag("note_reminder_switch")
                        )
                    }

                    AnimatedVisibility(visible = reminderEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (permissionDeniedNote) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "નોટિફિકેશન બંધ છે — ફોનની Settings માંથી પરવાનગી ચાલુ કરશો તો જ રિમાઇન્ડર આવશે.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply {
                                            add(Calendar.HOUR_OF_DAY, 1)
                                        }
                                        reminderDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                        reminderTimeText = String.format(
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
                                            set(Calendar.HOUR_OF_DAY, 20)
                                            set(Calendar.MINUTE, 0)
                                            if (timeInMillis <= System.currentTimeMillis()) {
                                                add(Calendar.DAY_OF_MONTH, 1)
                                            }
                                        }
                                        reminderDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                        reminderTimeText = "20:00"
                                        validationError = null
                                    },
                                    label = { Text("સાંજે 8:00") }
                                )
                                AssistChip(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply {
                                            add(Calendar.DAY_OF_MONTH, 1)
                                        }
                                        reminderDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                        reminderTimeText = "09:00"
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
                                        .testTag("note_reminder_date_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarToday,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(FinanceDateUtils.formatDisplayDate(reminderDateKey))
                                }

                                OutlinedButton(
                                    onClick = { showTimePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("note_reminder_time_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccessTime,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(FinanceDateUtils.formatDisplayTime12h(reminderTimeText))
                                }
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
        val initialMillis = remember(reminderDateKey) {
            FinanceDateUtils.combineDateAndTimeMillis(reminderDateKey, "12:00")
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        reminderDateKey = FinanceDateUtils.toDateKey(millis)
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
        val timeParts = reminderTimeText.split(":")
        val initHour = timeParts.getOrNull(0)?.toIntOrNull() ?: 9
        val initMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("રિમાઇન્ડર સમય પસંદ કરો") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    reminderTimeText = String.format(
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
