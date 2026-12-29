package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FinanceTransaction
import com.example.model.SavingsEntry
import com.example.model.SavingsTarget
import com.example.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import java.util.Locale

@Composable
fun SavingsScreen(
    selectedYear: Int,
    selectedMonth: Int,
    transactions: List<FinanceTransaction>,
    savingsTargets: List<SavingsTarget>,
    savingsEntries: List<SavingsEntry>,
    isSaving: Boolean,
    onMonthYearChanged: (Int, Int) -> Unit,
    onSaveMonthlyTarget: (year: Int, month: Int, targetPaise: Long, note: String, existsAlready: Boolean) -> Unit,
    onAddSavingsEntry: (title: String, amountPaise: Long, dateKey: String, note: String) -> Unit,
    onDeleteSavingsEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val ymKey = FinanceDateUtils.toYearMonthKey(selectedYear, selectedMonth)
    val currentTarget = savingsTargets.firstOrNull { it.yearMonth == ymKey }

    val monthIncome = transactions
        .filter { it.dateKey.startsWith(ymKey) && it.parsedType == TransactionType.INCOME }
        .sumOf { it.amountPaise }
    val monthExpense = transactions
        .filter { it.dateKey.startsWith(ymKey) && it.parsedType == TransactionType.EXPENSE }
        .sumOf { it.amountPaise }
    val monthNetSavings = monthIncome - monthExpense
    val monthDedicatedEntries = savingsEntries.filter { it.dateKey.startsWith(ymKey) }
    val monthDedicatedTotal = monthDedicatedEntries.sumOf { it.amountPaise }
    val actualMonthSavings = maxOf(0L, monthNetSavings) + monthDedicatedTotal
    val targetPaise = currentTarget?.targetAmountPaise ?: 0L
    val progress = if (targetPaise > 0L) {
        (actualMonthSavings.toFloat() / targetPaise.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progressPercent = if (targetPaise > 0L) {
        (actualMonthSavings.toFloat() / targetPaise.toFloat()) * 100f
    } else 0f

    val totalAllTimeDedicated = savingsEntries.sumOf { it.amountPaise }

    var showTargetDialog by remember { mutableStateOf(false) }
    var showAddEntryDialog by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.savings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Hero Savings Vault Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_savings_vault_1797096912936),
                            contentDescription = stringResource(R.string.cd_savings_illustration),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "કુલ જમા બચત",
                                style = MaterialTheme.typography.labelLarge,
                                color = financeColors.savingsTeal
                            )
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(totalAllTimeDedicated),
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.savingsTeal
                            )
                            Button(
                                onClick = { showAddEntryDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = financeColors.savingsTeal,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("savings_add_entry_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.savings_add_entry))
                            }
                        }
                    }
                }
            }

            // Month/Year Switcher
            item {
                MonthYearSwitcherCard(
                    year = selectedYear,
                    month = selectedMonth,
                    onPrevious = {
                        val (py, pm) = FinanceDateUtils.previousMonth(selectedYear, selectedMonth)
                        onMonthYearChanged(py, pm)
                    },
                    onNext = {
                        val nextM = if (selectedMonth >= 12) 1 else selectedMonth + 1
                        val nextY = if (selectedMonth >= 12) selectedYear + 1 else selectedYear
                        onMonthYearChanged(nextY, nextM)
                    },
                    onOpenPicker = { showMonthPicker = true }
                )
            }

            // Target vs Actual Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = null,
                                    tint = financeColors.savingsTeal
                                )
                                Text(
                                    text = "લક્ષ્ય વિરુદ્ધ વાસ્તવિક બચત",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { showTargetDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("savings_set_target_btn")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (currentTarget == null) "લક્ષ્ય સેટ કરો" else "બદલો")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "માસિક લક્ષ્ય",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = IndianCurrencyFormatter.formatPaise(targetPaise),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                color = financeColors.savingsTealContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "વાસ્તવિક બચત",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = financeColors.savingsTeal
                                    )
                                    Text(
                                        text = IndianCurrencyFormatter.formatPaise(actualMonthSavings),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = financeColors.savingsTeal
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "બચત પ્રગતિ",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = String.format(Locale.US, "%.0f%%", progressPercent),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = financeColors.savingsTeal
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = financeColors.savingsTeal,
                                trackColor = financeColors.savingsTealContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Text(
                                text = "ચોખ્ખી બચત (આવક - ખર્ચ): ${IndianCurrencyFormatter.formatPaise(monthNetSavings)} • અલગ જમા: ${IndianCurrencyFormatter.formatPaise(monthDedicatedTotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = NumericFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (targetPaise > 0L) {
                                val remaining = targetPaise - actualMonthSavings
                                Text(
                                    text = if (remaining > 0L) {
                                        "લક્ષ્ય પૂરું કરવા ${IndianCurrencyFormatter.formatPaise(remaining)} બાકી છે"
                                    } else {
                                        "અભિનંદન! માસિક બચત લક્ષ્ય પૂર્ણ થયું છે"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (remaining > 0L) MaterialTheme.colorScheme.onSurfaceVariant else financeColors.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "જમા કરેલી બચતની યાદી",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (savingsEntries.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "હજુ સુધી કોઈ બચત જમા નોંધાઈ નથી. ઉપરના '+ બચત ઉમેરો' બટનથી FD, SIP કે ગલ્લાની બચત ઉમેરો.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(savingsEntries, key = { it.id }) { entry ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(financeColors.savingsTealContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Savings,
                                    contentDescription = null,
                                    tint = financeColors.savingsTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = buildString {
                                        append(FinanceDateUtils.formatDisplayDate(entry.dateKey))
                                        if (entry.note.isNotBlank()) {
                                            append(" • ")
                                            append(entry.note)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(entry.amountPaise),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.savingsTeal
                            )
                            IconButton(onClick = { onDeleteSavingsEntry(entry.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showTargetDialog) {
        var targetInput by remember {
            mutableStateOf(
                currentTarget?.let { IndianCurrencyFormatter.paiseToEditableString(it.targetAmountPaise) } ?: ""
            )
        }
        var noteInput by remember { mutableStateOf(currentTarget?.note ?: "") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${FinanceDateUtils.formatMonthYearGujarati(selectedYear, selectedMonth)} બચત લક્ષ્ય",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val paise = IndianCurrencyFormatter.parseRupeesInputToPaise(targetInput)
                            if (paise == null || paise <= 0L) {
                                error = "માન્ય રકમ દાખલ કરો"
                            } else {
                                onSaveMonthlyTarget(
                                    selectedYear,
                                    selectedMonth,
                                    paise,
                                    noteInput,
                                    currentTarget != null
                                )
                                showTargetDialog = false
                            }
                        },
                        enabled = !isSaving,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("savings_target_save_btn")
                    ) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { v ->
                            if (v.all { it.isDigit() || it == '.' }) {
                                targetInput = v
                                error = null
                            }
                        },
                        label = { Text("લક્ષ્ય રકમ (₹)") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_target_amount_input")
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { if (it.length <= 200) noteInput = it },
                        label = { Text("નોંધ (વૈકલ્પિક)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(
                            text = error ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTargetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAddEntryDialog) {
        var titleInput by remember { mutableStateOf("") }
        var amountInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddEntryDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.savings_add_entry),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val paise = IndianCurrencyFormatter.parseRupeesInputToPaise(amountInput)
                            when {
                                titleInput.trim().isEmpty() -> error = "બચતનું નામ દાખલ કરો"
                                paise == null || paise <= 0L -> error = "માન્ય રકમ દાખલ કરો"
                                else -> {
                                    onAddSavingsEntry(
                                        titleInput.trim(),
                                        paise,
                                        FinanceDateUtils.todayDateKey(),
                                        noteInput.trim()
                                    )
                                    showAddEntryDialog = false
                                }
                            }
                        },
                        enabled = !isSaving,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("savings_entry_save_btn")
                    ) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = {
                            if (it.length <= 60) {
                                titleInput = it
                                error = null
                            }
                        },
                        label = { Text("બચતનું નામ (દા.ત. SIP, FD, બેંક)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_entry_title_input")
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { v ->
                            if (v.all { it.isDigit() || it == '.' }) {
                                amountInput = v
                                error = null
                            }
                        },
                        label = { Text("રકમ (₹)") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_entry_amount_input")
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { if (it.length <= 200) noteInput = it },
                        label = { Text("નોંધ (વૈકલ્પિક)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(
                            text = error ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddEntryDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            initialYear = selectedYear,
            initialMonth = selectedMonth,
            onDismiss = { showMonthPicker = false },
            onConfirm = { y, m ->
                onMonthYearChanged(y, m)
                showMonthPicker = false
            }
        )
    }
}
