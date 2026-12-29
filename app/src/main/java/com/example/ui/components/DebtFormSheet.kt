package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DebtEntry
import com.example.model.DebtType
import com.example.ui.theme.LocalFinanceColors
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtFormSheet(
    initialType: DebtType,
    editingEntry: DebtEntry?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        editingId: String?,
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

    var debtType by remember(editingEntry, initialType) {
        mutableStateOf(editingEntry?.parsedType ?: initialType)
    }
    var personName by remember(editingEntry) {
        mutableStateOf(editingEntry?.personName ?: "")
    }
    var amountInput by remember(editingEntry) {
        mutableStateOf(
            editingEntry?.let { IndianCurrencyFormatter.paiseToEditableString(it.amountPaise) } ?: ""
        )
    }
    var paidInput by remember(editingEntry) {
        mutableStateOf(
            editingEntry?.takeIf { it.paidPaise > 0L }
                ?.let { IndianCurrencyFormatter.paiseToEditableString(it.paidPaise) } ?: ""
        )
    }
    var dateKey by remember(editingEntry) {
        mutableStateOf(editingEntry?.dateKey?.ifBlank { null } ?: FinanceDateUtils.todayDateKey())
    }
    var dueDateKey by remember(editingEntry) {
        mutableStateOf(editingEntry?.dueDateKey ?: "")
    }
    var note by remember(editingEntry) {
        mutableStateOf(editingEntry?.note ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    val accentColor = if (debtType == DebtType.PAYABLE) {
        financeColors.debtAmber
    } else {
        financeColors.creditBlue
    }

    fun submitDebt() {
        val cleanName = personName.trim()
        val amountPaise = IndianCurrencyFormatter.parseRupeesInputToPaise(amountInput)
        val paidPaise = if (paidInput.isBlank()) {
            0L
        } else {
            IndianCurrencyFormatter.parseRupeesInputToPaise(paidInput)
        }

        when {
            cleanName.isEmpty() -> validationError = "વ્યક્તિ અથવા પાર્ટીનું નામ દાખલ કરો"
            amountPaise == null || amountPaise <= 0L -> validationError = "માન્ય કુલ રકમ દાખલ કરો"
            paidPaise == null || paidPaise < 0L -> validationError = "માન્ય ચૂકવેલ રકમ દાખલ કરો"
            paidPaise > amountPaise -> validationError = "ચૂકવેલ રકમ કુલ રકમથી વધુ ન હોઈ શકે"
            else -> {
                onSave(
                    editingEntry?.id,
                    debtType,
                    cleanName,
                    amountPaise,
                    paidPaise,
                    dateKey,
                    dueDateKey,
                    note.trim()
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
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_cancel)
                    )
                }
                Text(
                    text = if (editingEntry != null) {
                        "${debtType.shortLabel} સુધારો"
                    } else {
                        stringResource(R.string.debts_add_entry)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submitDebt() },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("debt_form_save_btn")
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

            // Debt Type Switcher: Payable (દેવું - આપવાના) vs Receivable (લેણું - લેવાના)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DebtType.entries.forEach { typeOption ->
                    val selected = debtType == typeOption
                    val chipColor = if (typeOption == DebtType.PAYABLE) {
                        financeColors.debtAmber
                    } else {
                        financeColors.creditBlue
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { debtType = typeOption },
                        leadingIcon = {
                            Icon(
                                imageVector = if (typeOption == DebtType.PAYABLE) {
                                    Icons.AutoMirrored.Filled.CallMade
                                } else {
                                    Icons.AutoMirrored.Filled.CallReceived
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = typeOption.gujaratiLabel,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipColor.copy(alpha = 0.16f),
                            selectedLabelColor = chipColor,
                            selectedLeadingIconColor = chipColor
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = chipColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("debt_type_${typeOption.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = personName,
                onValueChange = {
                    if (it.length <= 60) {
                        personName = it
                        validationError = null
                    }
                },
                label = { Text("વ્યક્તિ / પાર્ટીનું નામ") },
                placeholder = { Text("દા.ત. રમેશભાઈ, દુકાન, બેંક લોન") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_person_input")
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw ->
                    if (raw.all { it.isDigit() || it == '.' }) {
                        amountInput = raw
                        validationError = null
                    }
                },
                label = { Text("કુલ રકમ (₹)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = accentColor) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_amount_input")
            )

            OutlinedTextField(
                value = paidInput,
                onValueChange = { raw ->
                    if (raw.all { it.isDigit() || it == '.' }) {
                        paidInput = raw
                        validationError = null
                    }
                },
                label = {
                    Text(
                        if (debtType == DebtType.PAYABLE) {
                            "અત્યાર સુધી ચૂકવેલ રકમ (₹) - વૈકલ્પિક"
                        } else {
                            "અત્યાર સુધી મળેલ રકમ (₹) - વૈકલ્પિક"
                        }
                    )
                },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_paid_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("debt_date_btn")
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = FinanceDateUtils.formatDisplayDate(dateKey),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { showDueDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("debt_due_date_btn")
                ) {
                    Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (dueDateKey.isBlank()) {
                            "નિયત તારીખ"
                        } else {
                            FinanceDateUtils.formatDisplayDate(dueDateKey)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }

            if (dueDateKey.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { dueDateKey = "" }) {
                        Text("નિયત તારીખ દૂર કરો", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 200) note = it },
                label = { Text("નોંધ / વિગત (વૈકલ્પિક)") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_note_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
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
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateKey = FinanceDateUtils.toDateKey(millis)
                        }
                        showDatePicker = false
                    }
                ) {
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

    if (showDueDatePicker) {
        val baseKey = dueDateKey.ifBlank { dateKey }
        val duePickerState = rememberDatePickerState(
            initialSelectedDateMillis = FinanceDateUtils.combineDateAndTimeMillis(baseKey, "12:00")
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        duePickerState.selectedDateMillis?.let { millis ->
                            dueDateKey = FinanceDateUtils.toDateKey(millis)
                        }
                        showDueDatePicker = false
                    }
                ) {
                    Text("પસંદ કરો")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = duePickerState)
        }
    }
}
