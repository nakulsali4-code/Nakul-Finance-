package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.EntryDraftStore
import com.example.data.UnifiedEntryDraft
import com.example.model.DebtEntry
import com.example.model.DebtStatus
import com.example.model.DebtType
import com.example.model.DefaultCategories
import com.example.model.FinanceCategory
import com.example.model.PaymentMode
import com.example.model.TaskPriority
import com.example.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import com.example.util.WallpaperModalBottomSheet
import java.util.Calendar
import java.util.Locale

enum class UnifiedEntryKind(val labelGu: String, val icon: ImageVector) {
    INCOME("આવક", Icons.Filled.ArrowDownward),
    EXPENSE("ખર્ચ", Icons.Filled.ArrowUpward),
    PAYABLE("દેવું", Icons.AutoMirrored.Filled.CallMade),
    RECEIVABLE("લેણું", Icons.AutoMirrored.Filled.CallReceived),
    TASK("ટાસ્ક", Icons.Filled.TaskAlt)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedEntrySheet(
    initialKind: UnifiedEntryKind = UnifiedEntryKind.EXPENSE,
    categories: List<FinanceCategory>,
    debtEntries: List<DebtEntry>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveTransaction: (
        transactionCode: String,
        type: TransactionType,
        amountPaise: Long,
        category: FinanceCategory,
        paymentMode: PaymentMode,
        dateKey: String,
        timeText: String,
        remark: String,
        linkedDebtEntry: DebtEntry?
    ) -> Unit,
    onSaveDebt: (
        type: DebtType,
        personName: String,
        amountPaise: Long,
        paidPaise: Long,
        dateKey: String,
        dueDateKey: String,
        note: String
    ) -> Unit,
    onSaveTask: (
        title: String,
        description: String,
        priority: TaskPriority,
        dueDateKey: String,
        dueTimeText: String,
        reminderEnabled: Boolean,
        repeatDaily: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onTestTaskNotification: (title: String, body: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    val savedDraft = remember { EntryDraftStore.load(context) }

    val defaultNextTaskCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val defaultTaskDate = remember { FinanceDateUtils.toDateKey(defaultNextTaskCal.timeInMillis) }
    val defaultTaskTime = remember {
        String.format(
            Locale.US,
            "%02d:%02d",
            defaultNextTaskCal.get(Calendar.HOUR_OF_DAY),
            defaultNextTaskCal.get(Calendar.MINUTE)
        )
    }

    var entryKind by remember { mutableStateOf(savedDraft?.entryKind ?: initialKind) }
    var amountInput by remember { mutableStateOf(savedDraft?.amountInput.orEmpty()) }
    var paidInput by remember { mutableStateOf(savedDraft?.paidInput.orEmpty()) }
    var personName by remember { mutableStateOf(savedDraft?.personName.orEmpty()) }
    var paymentMode by remember { mutableStateOf(savedDraft?.paymentMode ?: PaymentMode.CASH) }
    var dateKey by remember {
        mutableStateOf(savedDraft?.dateKey?.ifBlank { null } ?: FinanceDateUtils.todayDateKey())
    }
    var dueDateKey by remember { mutableStateOf(savedDraft?.dueDateKey.orEmpty()) }
    var timeText by remember {
        mutableStateOf(savedDraft?.timeText?.ifBlank { null } ?: FinanceDateUtils.currentTimeText())
    }
    var remark by remember { mutableStateOf(savedDraft?.remark.orEmpty()) }
    var selectedCategoryId by remember { mutableStateOf(savedDraft?.selectedCategoryId.orEmpty()) }

    // Task fields
    var taskTitle by remember { mutableStateOf(savedDraft?.taskTitle.orEmpty()) }
    var taskDescription by remember { mutableStateOf(savedDraft?.taskDescription.orEmpty()) }
    var taskPriority by remember { mutableStateOf(savedDraft?.taskPriority ?: TaskPriority.MEDIUM) }
    var taskDueDateKey by remember {
        mutableStateOf(savedDraft?.taskDueDateKey?.ifBlank { null } ?: defaultTaskDate)
    }
    var taskDueTimeText by remember {
        mutableStateOf(savedDraft?.taskDueTimeText?.ifBlank { null } ?: defaultTaskTime)
    }
    var taskReminderEnabled by remember { mutableStateOf(savedDraft?.taskReminderEnabled ?: true) }
    var taskRepeatDaily by remember { mutableStateOf(savedDraft?.taskRepeatDaily ?: false) }
    var taskPermissionDeniedNote by remember { mutableStateOf(false) }

    var restoredDraftBanner by remember { mutableStateOf(savedDraft != null) }
    var draftClearedBySubmit by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showTaskDatePicker by remember { mutableStateOf(false) }
    var showTaskTimePicker by remember { mutableStateOf(false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        taskPermissionDeniedNote = !granted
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
                taskPermissionDeniedNote = false
                onGranted?.invoke()
            }
        } else {
            onGranted?.invoke()
        }
    }

    fun currentDraftSnapshot(): UnifiedEntryDraft = UnifiedEntryDraft(
        hasDraft = true,
        entryKind = entryKind,
        amountInput = amountInput,
        paidInput = paidInput,
        personName = personName,
        selectedCategoryId = selectedCategoryId,
        paymentMode = paymentMode,
        dateKey = dateKey,
        dueDateKey = dueDateKey,
        timeText = timeText,
        remark = remark,
        taskTitle = taskTitle,
        taskDescription = taskDescription,
        taskPriority = taskPriority,
        taskDueDateKey = taskDueDateKey,
        taskDueTimeText = taskDueTimeText,
        taskReminderEnabled = taskReminderEnabled,
        taskRepeatDaily = taskRepeatDaily
    )

    // Auto-persist draft on every change so accidental Back never loses work
    LaunchedEffect(
        entryKind,
        amountInput,
        paidInput,
        personName,
        selectedCategoryId,
        paymentMode,
        dateKey,
        dueDateKey,
        timeText,
        remark,
        taskTitle,
        taskDescription,
        taskPriority,
        taskDueDateKey,
        taskDueTimeText,
        taskReminderEnabled,
        taskRepeatDaily,
        draftClearedBySubmit
    ) {
        if (!draftClearedBySubmit) {
            EntryDraftStore.save(context, currentDraftSnapshot())
        }
    }

    fun clearDraftAndResetForm() {
        EntryDraftStore.clear(context)
        restoredDraftBanner = false
        amountInput = ""
        paidInput = ""
        personName = ""
        selectedCategoryId = ""
        paymentMode = PaymentMode.CASH
        dateKey = FinanceDateUtils.todayDateKey()
        dueDateKey = ""
        timeText = FinanceDateUtils.currentTimeText()
        remark = ""
        taskTitle = ""
        taskDescription = ""
        taskPriority = TaskPriority.MEDIUM
        taskDueDateKey = defaultTaskDate
        taskDueTimeText = defaultTaskTime
        taskReminderEnabled = true
        taskRepeatDaily = false
        validationError = null
    }

    fun dismissPreservingDraft() {
        if (!draftClearedBySubmit) {
            EntryDraftStore.save(context, currentDraftSnapshot())
        }
        onDismiss()
    }

    val txType = when (entryKind) {
        UnifiedEntryKind.INCOME -> TransactionType.INCOME
        UnifiedEntryKind.EXPENSE -> TransactionType.EXPENSE
        else -> null
    }
    val filteredCategories = remember(categories, txType) {
        if (txType == null) emptyList() else categories.filter { it.parsedType == txType }
    }
    LaunchedEffect(filteredCategories, entryKind) {
        if (txType != null && filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id.orEmpty()
        }
    }
    val selectedCategory = filteredCategories.firstOrNull { it.id == selectedCategoryId }

    val matchingDebtType: DebtType? = when {
        txType == null -> null
        DefaultCategories.isPayableCategory(selectedCategory) -> DebtType.PAYABLE
        DefaultCategories.isReceivableCategory(selectedCategory) -> DebtType.RECEIVABLE
        else -> null
    }
    val pendingMatchingDebts = remember(debtEntries, matchingDebtType) {
        if (matchingDebtType == null) emptyList()
        else debtEntries.filter {
            it.parsedType == matchingDebtType &&
                it.parsedStatus != DebtStatus.SETTLED &&
                it.remainingPaise > 0L
        }.sortedByDescending { it.remainingPaise }
    }
    var selectedDebtId by remember(entryKind, selectedCategoryId) { mutableStateOf("") }
    val selectedDebtEntry = pendingMatchingDebts.firstOrNull { it.id == selectedDebtId }

    val accentColor = when (entryKind) {
        UnifiedEntryKind.INCOME -> financeColors.income
        UnifiedEntryKind.EXPENSE -> financeColors.expense
        UnifiedEntryKind.PAYABLE -> financeColors.debtAmber
        UnifiedEntryKind.RECEIVABLE -> financeColors.creditBlue
        UnifiedEntryKind.TASK -> MaterialTheme.colorScheme.primary
    }

    fun submitEntry() {
        if (entryKind == UnifiedEntryKind.TASK) {
            val cleanTitle = taskTitle.trim()
            if (cleanTitle.isEmpty()) {
                validationError = "ટાસ્કનું નામ દાખલ કરો."
                return
            }
            if (taskReminderEnabled && !taskRepeatDaily) {
                val triggerMillis = FinanceDateUtils.combineDateAndTimeMillis(
                    taskDueDateKey,
                    taskDueTimeText
                )
                if (triggerMillis <= System.currentTimeMillis()) {
                    validationError = "સ્ક્રીન મેસેજ માટે આવનાર તારીખ અને સમય પસંદ કરો (અથવા 'દરરોજ રિમાઇન્ડર' ચાલુ કરો)."
                    return
                }
            }
            if (taskReminderEnabled) {
                requestNotificationPermissionIfNeeded()
            }
            draftClearedBySubmit = true
            EntryDraftStore.clear(context)
            onSaveTask(
                cleanTitle,
                taskDescription.trim(),
                taskPriority,
                taskDueDateKey,
                taskDueTimeText,
                taskReminderEnabled,
                taskRepeatDaily
            )
            return
        }

        val amountPaise = IndianCurrencyFormatter.parseRupeesInputToPaise(amountInput)
        if (amountPaise == null || amountPaise <= 0L) {
            validationError = "કૃપા કરીને યોગ્ય રકમ (₹) દાખલ કરો."
            return
        }
        when (entryKind) {
            UnifiedEntryKind.INCOME, UnifiedEntryKind.EXPENSE -> {
                val type = if (entryKind == UnifiedEntryKind.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
                val cat = selectedCategory ?: filteredCategories.firstOrNull()
                if (cat == null) {
                    validationError = "કેટેગરી ઉપલબ્ધ નથી."
                    return
                }
                val code = FinanceDateUtils.generateTransactionCode(type)
                draftClearedBySubmit = true
                EntryDraftStore.clear(context)
                onSaveTransaction(
                    code,
                    type,
                    amountPaise,
                    cat,
                    paymentMode,
                    dateKey,
                    timeText,
                    remark.trim(),
                    selectedDebtEntry
                )
            }
            UnifiedEntryKind.PAYABLE, UnifiedEntryKind.RECEIVABLE -> {
                val name = personName.trim()
                if (name.isBlank()) {
                    validationError = "કૃપા કરીને વ્યક્તિ કે પેઢીનું નામ લખો."
                    return
                }
                val paidPaise = if (paidInput.isBlank()) 0L else {
                    IndianCurrencyFormatter.parseRupeesInputToPaise(paidInput) ?: 0L
                }
                val dType = if (entryKind == UnifiedEntryKind.PAYABLE) DebtType.PAYABLE else DebtType.RECEIVABLE
                draftClearedBySubmit = true
                EntryDraftStore.clear(context)
                onSaveDebt(
                    dType,
                    name,
                    amountPaise,
                    paidPaise.coerceAtMost(amountPaise),
                    dateKey,
                    dueDateKey,
                    remark.trim()
                )
            }
            UnifiedEntryKind.TASK -> Unit
        }
    }

    WallpaperModalBottomSheet(
        onDismissRequest = { dismissPreservingDraft() },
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
                IconButton(
                    onClick = { dismissPreservingDraft() },
                    modifier = Modifier.testTag("unified_entry_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "નવી એન્ટ્રી ફોર્મ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entryKind.labelGu,
                        style = MaterialTheme.typography.bodySmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = { submitEntry() },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("unified_entry_save_btn")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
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
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Restored Draft Banner
                AnimatedVisibility(visible = restoredDraftBanner) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_draft_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "અધૂરી એન્ટ્રી પાછી લાવી દેવામાં આવી છે",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { clearDraftAndResetForm() },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("unified_draft_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "સાફ કરો",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("સાફ કરો", maxLines = 1)
                            }
                        }
                    }
                }

                // 5-Way Kind Selector (આવક | ખર્ચ | દેવું | લેણું | ટાસ્ક)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    UnifiedEntryKind.entries.forEach { kind ->
                        val isSelected = entryKind == kind
                        val kColor = when (kind) {
                            UnifiedEntryKind.INCOME -> financeColors.income
                            UnifiedEntryKind.EXPENSE -> financeColors.expense
                            UnifiedEntryKind.PAYABLE -> financeColors.debtAmber
                            UnifiedEntryKind.RECEIVABLE -> financeColors.creditBlue
                            UnifiedEntryKind.TASK -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            onClick = {
                                entryKind = kind
                                validationError = null
                                categoryDropdownExpanded = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) kColor else kColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (isSelected) kColor else kColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("unified_kind_${kind.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = kind.icon,
                                    contentDescription = kind.labelGu,
                                    tint = if (isSelected) Color.White else kColor,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = kind.labelGu,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else kColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }

                if (entryKind == UnifiedEntryKind.TASK) {
                    // Task Fields inside Unified Entry Sheet
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = {
                            if (it.length <= 100) {
                                taskTitle = it
                                validationError = null
                            }
                        },
                        label = { Text("ટાસ્કનું નામ *") },
                        placeholder = { Text("દા.ત. બેંકમાં જવાનું, બિલ ભરવાનું") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_task_title_input")
                    )

                    OutlinedTextField(
                        value = taskDescription,
                        onValueChange = {
                            if (it.length <= 1000) taskDescription = it
                        },
                        label = { Text("ટાસ્કની વિગત (વૈકલ્પિક)") },
                        placeholder = { Text("જે મેસેજ સ્ક્રીન પર જોવો હોય તે અહીં લખો…") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_task_desc_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "પ્રાથમિકતા (Priority)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskPriority.entries.forEach { option ->
                                val selected = taskPriority == option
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
                                    onClick = { taskPriority = option },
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
                                    modifier = Modifier.height(48.dp)
                                )
                            }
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
                                        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 15) }
                                        taskDueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                        taskDueTimeText = String.format(
                                            Locale.US, "%02d:%02d",
                                            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)
                                        )
                                        validationError = null
                                    },
                                    label = { Text("૧૫ મિનિટ પછી") },
                                    modifier = Modifier.height(48.dp)
                                )
                                AssistChip(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
                                        taskDueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                        taskDueTimeText = String.format(
                                            Locale.US, "%02d:%02d",
                                            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)
                                        )
                                        validationError = null
                                    },
                                    label = { Text("૧ કલાક પછી") },
                                    modifier = Modifier.height(48.dp)
                                )
                                AssistChip(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
                                        taskDueDateKey = FinanceDateUtils.toDateKey(cal.timeInMillis)
                                        taskDueTimeText = "09:00"
                                        validationError = null
                                    },
                                    label = { Text("આવતીકાલે 9:00 AM") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showTaskDatePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(FinanceDateUtils.formatDisplayDate(taskDueDateKey), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showTaskTimePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(FinanceDateUtils.formatDisplayTime12h(taskDueTimeText), maxLines = 1)
                                }
                            }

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
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("સ્ક્રીન પર મેસેજ રિમાઇન્ડર", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "નક્કી સમયે નોટિફિકેશન મેસેજ આવશે",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = taskReminderEnabled,
                                    onCheckedChange = { enabled ->
                                        taskReminderEnabled = enabled
                                        if (!enabled) taskRepeatDaily = false
                                        validationError = null
                                        if (enabled) requestNotificationPermissionIfNeeded()
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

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
                                        Icons.Filled.Repeat,
                                        contentDescription = null,
                                        tint = if (taskRepeatDaily) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column {
                                        Text("દરરોજ રિમાઇન્ડર (Daily)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (taskRepeatDaily) {
                                                "દરરોજ ${FinanceDateUtils.formatDisplayTime12h(taskDueTimeText)} વાગ્યે આવશે"
                                            } else {
                                                "દરરોજ આ જ સમયે રિમાઇન્ડર આવે"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = taskRepeatDaily,
                                    onCheckedChange = { enabled ->
                                        taskRepeatDaily = enabled
                                        if (enabled && !taskReminderEnabled) {
                                            taskReminderEnabled = true
                                            requestNotificationPermissionIfNeeded()
                                        }
                                        validationError = null
                                    }
                                )
                            }

                            AnimatedVisibility(visible = taskReminderEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (taskPermissionDeniedNote) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "નોટિફિકેશન બંધ છે — Settings -> Apps -> Notifications માંથી ચાલુ કરો.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            requestNotificationPermissionIfNeeded {
                                                val pTitle = taskTitle.trim().ifBlank { "ટાસ્ક રિમાઇન્ડર ટેસ્ટ" }
                                                val pBody = taskDescription.trim().ifBlank {
                                                    if (taskRepeatDaily) "દરરોજ • ${FinanceDateUtils.formatDisplayTime12h(taskDueTimeText)}"
                                                    else "સમય: ${FinanceDateUtils.formatDisplayDate(taskDueDateKey)} • ${FinanceDateUtils.formatDisplayTime12h(taskDueTimeText)}"
                                                }
                                                onTestTaskNotification(
                                                    if (taskRepeatDaily) "ટાસ્ક (દરરોજ): $pTitle" else "ટાસ્ક: $pTitle",
                                                    pBody
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("અત્યારે ટેસ્ટ મેસેજ મોકલી ચકાસો")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Amount Input (Income / Expense / Payable / Receivable)
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { value ->
                            val filtered = value.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) {
                                amountInput = filtered
                                validationError = null
                            }
                        },
                        label = { Text(stringResource(R.string.field_amount)) },
                        prefix = {
                            Text(
                                "₹ ",
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_amount_input")
                    )

                    if (entryKind == UnifiedEntryKind.INCOME || entryKind == UnifiedEntryKind.EXPENSE) {
                        val categoryLabel = if (entryKind == UnifiedEntryKind.INCOME) {
                            "આવકના સ્ત્રોત (કેટેગરી)"
                        } else {
                            "ખર્ચના સ્ત્રોત (કેટેગરી)"
                        }

                        // Category Dropdown
                        ExposedDropdownMenuBox(
                            expanded = categoryDropdownExpanded,
                            onExpandedChange = {
                                if (filteredCategories.isNotEmpty()) {
                                    categoryDropdownExpanded = !categoryDropdownExpanded
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val selectedColor = selectedCategory?.let { Color(it.colorHex) } ?: accentColor
                            OutlinedTextField(
                                value = selectedCategory?.name ?: "કેટેગરી પસંદ કરો",
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text(categoryLabel) },
                                leadingIcon = if (selectedCategory != null) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(selectedColor.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = CategoryIconHelper.iconForKey(selectedCategory.iconKey),
                                                contentDescription = null,
                                                tint = selectedColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                } else null,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("unified_category_dropdown")
                            )

                            ExposedDropdownMenu(
                                expanded = categoryDropdownExpanded,
                                onDismissRequest = { categoryDropdownExpanded = false },
                                modifier = Modifier.heightIn(max = 320.dp)
                            ) {
                                filteredCategories.forEach { cat ->
                                    val isSelected = cat.id == selectedCategoryId
                                    val catColor = Color(cat.colorHex)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = cat.name,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) catColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(catColor.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = CategoryIconHelper.iconForKey(cat.iconKey),
                                                    contentDescription = null,
                                                    tint = catColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        },
                                        trailingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = catColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            selectedCategoryId = cat.id
                                            validationError = null
                                            categoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Auto-deduct Debt / Receivable link when matching category selected
                        if (matchingDebtType != null && pendingMatchingDebts.isNotEmpty()) {
                            val dColor = if (matchingDebtType == DebtType.PAYABLE) financeColors.debtAmber else financeColors.creditBlue
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = dColor.copy(alpha = 0.10f).compositeOver(MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (matchingDebtType == DebtType.PAYABLE) {
                                            "કયા દેવામાંથી બાદ કરવું? (ઓટો-કપાત)"
                                        } else {
                                            "કયા લેણામાંથી બાદ કરવું? (ઓટો-કપાત)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dColor
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = selectedDebtId.isBlank(),
                                            onClick = { selectedDebtId = "" },
                                            label = { Text("બાદ ન કરો") },
                                            modifier = Modifier.height(48.dp)
                                        )
                                        pendingMatchingDebts.forEach { entry ->
                                            val isChosen = selectedDebtId == entry.id
                                            FilterChip(
                                                selected = isChosen,
                                                onClick = {
                                                    selectedDebtId = entry.id
                                                    amountInput = IndianCurrencyFormatter.paiseToEditableString(entry.remainingPaise)
                                                    if (remark.isBlank()) {
                                                        remark = if (matchingDebtType == DebtType.PAYABLE) {
                                                            "${entry.personName} - દેવું ચુકવણી"
                                                        } else {
                                                            "${entry.personName} - લેણું વસૂલાત"
                                                        }
                                                    }
                                                },
                                                label = {
                                                    Text(
                                                        "${entry.personName} (${IndianCurrencyFormatter.formatCompact(entry.remainingPaise)})",
                                                        maxLines = 1
                                                    )
                                                },
                                                leadingIcon = if (isChosen) {
                                                    { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                } else null,
                                                modifier = Modifier.height(48.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Payment Mode
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.field_payment_mode),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PaymentMode.entries.forEach { mode ->
                                    val selected = paymentMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { paymentMode = mode },
                                        label = { Text(mode.gujaratiLabel) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }

                        // Date + Time Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(FinanceDateUtils.formatDisplayDate(dateKey), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showTimePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(timeText, maxLines = 1)
                            }
                        }
                    } else {
                        // Payable / Receivable Fields
                        OutlinedTextField(
                            value = personName,
                            onValueChange = {
                                personName = it
                                validationError = null
                            },
                            label = { Text("વ્યક્તિ / પેઢીનું નામ") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unified_person_input")
                        )

                        OutlinedTextField(
                            value = paidInput,
                            onValueChange = { value ->
                                val filtered = value.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) paidInput = filtered
                            },
                            label = {
                                Text(
                                    if (entryKind == UnifiedEntryKind.PAYABLE) {
                                        "ચૂકવેલી રકમ ₹ (મરજિયાત)"
                                    } else {
                                        "મળેલી રકમ ₹ (મરજિયાત)"
                                    }
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(FinanceDateUtils.formatDisplayDate(dateKey), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showDueDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (dueDateKey.isBlank()) "મુદત (મરજિયાત)" else FinanceDateUtils.formatDisplayDate(dueDateKey),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Remark / Note
                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text(stringResource(R.string.field_remark)) },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unified_remark_input")
                    )
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = FinanceDateUtils.combineDateAndTimeMillis(dateKey, "12:00")
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        dateKey = FinanceDateUtils.toDateKey(it)
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDueDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (dueDateKey.isNotBlank()) {
                FinanceDateUtils.combineDateAndTimeMillis(dueDateKey, "12:00")
            } else {
                FinanceDateUtils.combineDateAndTimeMillis(dateKey, "12:00")
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        dueDateKey = FinanceDateUtils.toDateKey(it)
                    }
                    showDueDatePicker = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember { Calendar.getInstance() }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("સમય પસંદ કરો") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    timeText = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showTaskDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = FinanceDateUtils.combineDateAndTimeMillis(taskDueDateKey, "12:00")
        )
        DatePickerDialog(
            onDismissRequest = { showTaskDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        taskDueDateKey = FinanceDateUtils.toDateKey(it)
                        validationError = null
                    }
                    showTaskDatePicker = false
                }) { Text("પસંદ કરો") }
            },
            dismissButton = {
                TextButton(onClick = { showTaskDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTaskTimePicker) {
        val timeParts = taskDueTimeText.split(":")
        val initHour = timeParts.getOrNull(0)?.toIntOrNull() ?: 9
        val initMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTaskTimePicker = false },
            title = { Text("ટાસ્કનો સમય પસંદ કરો") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    taskDueTimeText = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                    validationError = null
                    showTaskTimePicker = false
                }) { Text("પસંદ કરો") }
            },
            dismissButton = {
                TextButton(onClick = { showTaskTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
