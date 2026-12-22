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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.PaymentMode
import com.example.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormSheet(
    initialType: TransactionType,
    editingTransaction: FinanceTransaction?,
    categories: List<FinanceCategory>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
        transactionCode: String,
        type: TransactionType,
        amountPaise: Long,
        category: FinanceCategory,
        paymentMode: PaymentMode,
        dateKey: String,
        timeText: String,
        remark: String
    ) -> Unit,
    onQuickAddCategory: (name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var txType by remember(editingTransaction, initialType) {
        mutableStateOf(editingTransaction?.parsedType ?: initialType)
    }
    val transactionCode = remember(editingTransaction, txType) {
        editingTransaction?.transactionCode?.ifBlank { null }
            ?: FinanceDateUtils.generateTransactionCode(txType)
    }
    var dateKey by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.dateKey?.ifBlank { null } ?: FinanceDateUtils.todayDateKey())
    }
    var timeText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.timeText?.ifBlank { null } ?: FinanceDateUtils.currentTimeText())
    }
    var amountInput by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.let { IndianCurrencyFormatter.paiseToEditableString(it.amountPaise) } ?: ""
        )
    }
    var paymentMode by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.parsedPaymentMode ?: PaymentMode.UPI)
    }
    var remark by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.remark ?: "")
    }

    val filteredCategories = remember(categories, txType) {
        categories.filter { it.parsedType == txType }
    }
    var selectedCategoryId by remember(editingTransaction, txType) {
        mutableStateOf(editingTransaction?.categoryId ?: "")
    }

    LaunchedEffect(filteredCategories, txType) {
        if (filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id ?: ""
        }
    }

    var transferDirectionId by remember(editingTransaction) {
        mutableStateOf(
            if (editingTransaction?.categoryId == com.example.model.TransferDirections.CASH_TO_BANK_ID) {
                com.example.model.TransferDirections.CASH_TO_BANK_ID
            } else {
                com.example.model.TransferDirections.BANK_TO_CASH_ID
            }
        )
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showQuickCategoryDialog by remember { mutableStateOf(false) }

    val accentColor = when (txType) {
        TransactionType.INCOME -> financeColors.income
        TransactionType.EXPENSE -> financeColors.expense
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        editingTransaction != null && txType == TransactionType.INCOME ->
                            stringResource(R.string.action_edit_income)
                        editingTransaction != null && txType == TransactionType.TRANSFER ->
                            "ટ્રાન્સફર સુધારો"
                        editingTransaction != null ->
                            stringResource(R.string.action_edit_expense)
                        txType == TransactionType.INCOME ->
                            stringResource(R.string.action_add_income)
                        txType == TransactionType.TRANSFER ->
                            "રોકડ ↔ બેંક ટ્રાન્સફર"
                        else ->
                            stringResource(R.string.action_add_expense)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "બંધ કરો")
                }
            }

            // Switch Income / Expense / Transfer Type
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionType.entries.forEach { typeOption ->
                    val selected = txType == typeOption
                    val chipColor = when (typeOption) {
                        TransactionType.INCOME -> financeColors.income
                        TransactionType.EXPENSE -> financeColors.expense
                        TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) chipColor else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { txType = typeOption }
                            .testTag("tx_type_${typeOption.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = typeOption.gujaratiLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Auto-generated Transaction ID
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.field_transaction_id)}:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = transactionCode,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountInput,
                onValueChange = { newVal ->
                    if (newVal.all { it.isDigit() || it == '.' }) {
                        amountInput = newVal
                        validationError = null
                    }
                },
                label = { Text(stringResource(R.string.field_amount)) },
                prefix = {
                    Text(
                        text = "₹ ",
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Date and Time Selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("tx_date_button")
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = FinanceDateUtils.formatDisplayDate(dateKey),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("tx_time_button")
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = FinanceDateUtils.formatDisplayTime12h(timeText),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }

            if (txType == TransactionType.TRANSFER) {
                Text(
                    text = "ટ્રાન્સફરની દિશા પસંદ કરો",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf(
                        com.example.model.TransferDirections.BANK_TO_CASH_ID to com.example.model.TransferDirections.BANK_TO_CASH_LABEL,
                        com.example.model.TransferDirections.CASH_TO_BANK_ID to com.example.model.TransferDirections.CASH_TO_BANK_LABEL
                    )
                    options.forEach { (dirId, dirLabel) ->
                        val selected = transferDirectionId == dirId
                        FilterChip(
                            selected = selected,
                            onClick = { transferDirectionId = dirId },
                            label = {
                                Text(
                                    text = dirLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // Category Selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.field_category),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = { showQuickCategoryDialog = true },
                        modifier = Modifier.testTag("tx_quick_add_category")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("નવી કેટેગરી")
                    }
                }

                if (filteredCategories.isEmpty()) {
                    Text(
                        text = "કોઈ કેટેગરી ઉપલબ્ધ નથી. કૃપા કરીને નવી કેટેગરી ઉમેરો.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        filteredCategories.forEach { cat ->
                            val isSelected = cat.id == selectedCategoryId
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    validationError = null
                                },
                                label = {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIconHelper.iconForKey(cat.iconKey),
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else Color(cat.colorHex),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(cat.colorHex),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Payment Mode Selection
                Text(
                    text = stringResource(R.string.field_payment_mode),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMode.entries.forEach { mode ->
                        val selected = paymentMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { paymentMode = mode },
                            label = {
                                Text(
                                    text = mode.gujaratiLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // Description / Remark
            OutlinedTextField(
                value = remark,
                onValueChange = { if (it.length <= 300) remark = it },
                label = { Text(stringResource(R.string.field_remark)) },
                placeholder = { Text("દા.ત. શાકભાજી, ઓફિસ પેટ્રોલ, પગાર, ATM ઉપાડ...") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_remark_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    color = financeColors.expense,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = {
                    val paise = IndianCurrencyFormatter.parseRupeesInputToPaise(amountInput)
                    if (paise == null || paise <= 0L) {
                        validationError = "કૃપા કરીને માન્ય રકમ (₹) દાખલ કરો"
                    } else if (txType == TransactionType.TRANSFER) {
                        val isBankToCash = transferDirectionId == com.example.model.TransferDirections.BANK_TO_CASH_ID
                        val transferCat = FinanceCategory(
                            id = transferDirectionId,
                            name = if (isBankToCash) {
                                com.example.model.TransferDirections.BANK_TO_CASH_LABEL
                            } else {
                                com.example.model.TransferDirections.CASH_TO_BANK_LABEL
                            },
                            type = TransactionType.TRANSFER.name
                        )
                        val mode = if (isBankToCash) PaymentMode.BANK_TRANSFER else PaymentMode.CASH
                        onSave(
                            editingTransaction?.id,
                            transactionCode,
                            TransactionType.TRANSFER,
                            paise,
                            transferCat,
                            mode,
                            dateKey,
                            timeText,
                            remark
                        )
                    } else {
                        val selectedCat = filteredCategories.firstOrNull { it.id == selectedCategoryId }
                        if (selectedCat == null) {
                            validationError = "કૃપા કરીને કેટેગરી પસંદ કરો"
                        } else {
                            onSave(
                                editingTransaction?.id,
                                transactionCode,
                                txType,
                                paise,
                                selectedCat,
                                paymentMode,
                                dateKey,
                                timeText,
                                remark
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("tx_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dateKey) {
            FinanceDateUtils.combineDateAndTimeMillis(dateKey, "12:00")
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        dateKey = FinanceDateUtils.toDateKey(millis)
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
        val timeParts = timeText.split(":")
        val initHour = timeParts.getOrNull(0)?.toIntOrNull() ?: 12
        val initMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("સમય પસંદ કરો") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    timeText = String.format(
                        java.util.Locale.US,
                        "%02d:%02d",
                        timePickerState.hour,
                        timePickerState.minute
                    )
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

    if (showQuickCategoryDialog) {
        CategoryEditDialog(
            initialType = txType,
            editingCategory = null,
            isSaving = isSaving,
            onDismiss = { showQuickCategoryDialog = false },
            onSave = { _, name, type, iconKey, colorHex ->
                onQuickAddCategory(name, type, iconKey, colorHex)
                showQuickCategoryDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditDialog(
    initialType: TransactionType,
    editingCategory: FinanceCategory?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (editingId: String?, name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit
) {
    var name by remember(editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
    var type by remember(editingCategory, initialType) {
        mutableStateOf(editingCategory?.parsedType ?: initialType)
    }
    var iconKey by remember(editingCategory) { mutableStateOf(editingCategory?.iconKey ?: "other") }
    var colorHex by remember(editingCategory) {
        mutableLongStateOf(editingCategory?.colorHex ?: CategoryIconHelper.colorPalette.first())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editingCategory == null) stringResource(R.string.categories_add)
                else stringResource(R.string.categories_edit),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 50) {
                            name = it
                            errorText = null
                        }
                    },
                    label = { Text("કેટેગરીનું નામ") },
                    placeholder = { Text("દા.ત. દૂધ / કરિયાણું") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.gujaratiLabel) }
                        )
                    }
                }

                Text("આઇકન પસંદ કરો", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIconHelper.choices.forEach { choice ->
                        val selected = iconKey == choice.key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, Color(colorHex)) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { iconKey = choice.key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = choice.icon,
                                    contentDescription = choice.label,
                                    tint = if (selected) Color(colorHex)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text("રંગ પસંદ કરો", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconHelper.colorPalette.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        errorText = "કેટેગરીનું નામ દાખલ કરો"
                    } else {
                        onSave(editingCategory?.id, trimmed, type, iconKey, colorHex)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("category_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
