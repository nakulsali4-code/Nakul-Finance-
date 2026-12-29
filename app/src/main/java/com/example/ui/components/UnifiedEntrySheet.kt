package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DebtEntry
import com.example.model.DebtStatus
import com.example.model.DebtType
import com.example.model.DefaultCategories
import com.example.model.FinanceCategory
import com.example.model.PaymentMode
import com.example.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import com.example.util.WallpaperModalBottomSheet
import java.util.Calendar

enum class UnifiedEntryKind(val labelGu: String, val icon: ImageVector) {
    INCOME("આવક", Icons.Filled.ArrowDownward),
    EXPENSE("ખર્ચ", Icons.Filled.ArrowUpward),
    PAYABLE("દેવું", Icons.AutoMirrored.Filled.CallMade),
    RECEIVABLE("લેણું", Icons.AutoMirrored.Filled.CallReceived)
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
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var entryKind by remember(initialKind) { mutableStateOf(initialKind) }
    var amountInput by remember { mutableStateOf("") }
    var paidInput by remember { mutableStateOf("") }
    var personName by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var dateKey by remember { mutableStateOf(FinanceDateUtils.todayDateKey()) }
    var dueDateKey by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf(FinanceDateUtils.currentTimeText()) }
    var remark by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    val txType = when (entryKind) {
        UnifiedEntryKind.INCOME -> TransactionType.INCOME
        UnifiedEntryKind.EXPENSE -> TransactionType.EXPENSE
        else -> null
    }
    val filteredCategories = remember(categories, txType) {
        if (txType == null) emptyList() else categories.filter { it.parsedType == txType }
    }
    var selectedCategoryId by remember(entryKind) { mutableStateOf("") }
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
    }

    fun submitEntry() {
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
        }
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
                IconButton(
                    onClick = onDismiss,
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
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // 4-Way Kind Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UnifiedEntryKind.entries.forEach { kind ->
                    val isSelected = entryKind == kind
                    val kColor = when (kind) {
                        UnifiedEntryKind.INCOME -> financeColors.income
                        UnifiedEntryKind.EXPENSE -> financeColors.expense
                        UnifiedEntryKind.PAYABLE -> financeColors.debtAmber
                        UnifiedEntryKind.RECEIVABLE -> financeColors.creditBlue
                    }
                    Surface(
                        onClick = {
                            entryKind = kind
                            validationError = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) kColor else kColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (isSelected) kColor else kColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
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
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = kind.labelGu,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else kColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Amount Input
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
                        label = { Text(stringResource(R.string.field_category)) },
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
                        onDismissRequest = { categoryDropdownExpanded = false }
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("સમય પસંદ કરો") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    timeText = String.format(
                        java.util.Locale.US,
                        "%02d:%02d",
                        timeState.hour,
                        timeState.minute
                    )
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
