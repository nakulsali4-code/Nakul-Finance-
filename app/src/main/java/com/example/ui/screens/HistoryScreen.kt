package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.TransactionType
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import com.example.viewmodel.HistoryFilterState
import com.example.viewmodel.HistoryPaymentFilter
import com.example.viewmodel.HistoryTypeFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transactions: List<FinanceTransaction>,
    categories: List<FinanceCategory>,
    filterState: HistoryFilterState,
    onSearchChanged: (String) -> Unit,
    onTypeFilterChanged: (HistoryTypeFilter) -> Unit,
    onPaymentFilterChanged: (HistoryPaymentFilter) -> Unit,
    onDateFilterChanged: (year: Int?, month: Int?, dateKey: String?) -> Unit,
    onClearFilters: () -> Unit,
    onEditTransaction: (FinanceTransaction) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val categoryMap = categories.associateBy { it.id }

    var showDatePicker by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var selectedForAction by remember { mutableStateOf<FinanceTransaction?>(null) }
    var confirmDeleteTx by remember { mutableStateOf<FinanceTransaction?>(null) }

    val totalFilteredIncome = transactions
        .filter { it.parsedType == TransactionType.INCOME }
        .sumOf { it.amountPaise }
    val totalFilteredExpense = transactions
        .filter { it.parsedType == TransactionType.EXPENSE }
        .sumOf { it.amountPaise }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text(stringResource(R.string.history_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChanged("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "સાફ કરો")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }

            // Filter Chips: Type + Date + Month/Year + Clear
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HistoryTypeFilter.entries.forEach { tf ->
                        val selected = filterState.typeFilter == tf
                        val chipColor = when (tf) {
                            HistoryTypeFilter.ALL -> MaterialTheme.colorScheme.primary
                            HistoryTypeFilter.INCOME -> financeColors.income
                            HistoryTypeFilter.EXPENSE -> financeColors.expense
                            HistoryTypeFilter.TRANSFER -> MaterialTheme.colorScheme.secondary
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onTypeFilterChanged(tf) },
                            label = { Text(tf.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipColor,
                                selectedLabelColor = androidx.compose.ui.graphics.Color.White
                            ),
                            modifier = Modifier.testTag("history_filter_${tf.name.lowercase()}")
                        )
                    }

                    FilterChip(
                        selected = !filterState.selectedDateKey.isNullOrBlank(),
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = filterState.selectedDateKey?.let {
                                    FinanceDateUtils.formatDisplayDate(it)
                                } ?: "તારીખ"
                            )
                        },
                        modifier = Modifier.testTag("history_filter_date")
                    )

                    FilterChip(
                        selected = filterState.selectedDateKey == null &&
                            filterState.selectedYear != null &&
                            filterState.selectedMonth != null,
                        onClick = { showMonthPicker = true },
                        leadingIcon = {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = if (filterState.selectedYear != null && filterState.selectedMonth != null) {
                                    FinanceDateUtils.formatMonthYearGujarati(
                                        filterState.selectedYear,
                                        filterState.selectedMonth
                                    )
                                } else {
                                    "મહિનો / વર્ષ"
                                }
                            )
                        },
                        modifier = Modifier.testTag("history_filter_month")
                    )

                    if (filterState.searchQuery.isNotEmpty() ||
                        filterState.typeFilter != HistoryTypeFilter.ALL ||
                        filterState.paymentFilter != HistoryPaymentFilter.ALL ||
                        filterState.selectedDateKey != null ||
                        filterState.selectedYear != null
                    ) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.testTag("history_clear_filters")
                        ) {
                            Text("ફિલ્ટર હટાવો")
                        }
                    }
                }
            }

            // Payment Mode Filter Chips (Cash vs Bank/UPI vs Other)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HistoryPaymentFilter.entries.forEach { pf ->
                        val selected = filterState.paymentFilter == pf
                        FilterChip(
                            selected = selected,
                            onClick = { onPaymentFilterChanged(pf) },
                            label = { Text(pf.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("history_payment_${pf.name.lowercase()}")
                        )
                    }
                }
            }

            // Filtered Summary Bar
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "કુલ: ${transactions.size} વ્યવહાર",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "+${IndianCurrencyFormatter.formatPaise(totalFilteredIncome)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.income
                            )
                            Text(
                                text = "-${IndianCurrencyFormatter.formatPaise(totalFilteredExpense)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.expense
                            )
                        }
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "કોઈ વ્યવહાર મળ્યો નથી",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "તમારું સર્ચ અથવા તારીખ ફિલ્ટર બદલીને ફરી જુઓ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        category = categoryMap[tx.categoryId],
                        onClick = { selectedForAction = tx }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onDateFilterChanged(null, null, FinanceDateUtils.toDateKey(millis))
                    }
                    showDatePicker = false
                }) {
                    Text("લાગુ કરો")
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

    if (showMonthPicker) {
        val (curY, curM) = FinanceDateUtils.currentYearMonth()
        MonthYearPickerDialog(
            initialYear = filterState.selectedYear ?: curY,
            initialMonth = filterState.selectedMonth ?: curM,
            onDismiss = { showMonthPicker = false },
            onConfirm = { y, m ->
                onDateFilterChanged(y, m, null)
                showMonthPicker = false
            }
        )
    }

    selectedForAction?.let { tx ->
        AlertDialog(
            onDismissRequest = { selectedForAction = null },
            title = { Text(tx.categoryName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ID: ${tx.transactionCode}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = NumericFontFamily
                    )
                    Text(
                        text = "રકમ: ${IndianCurrencyFormatter.formatPaise(tx.amountPaise)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${FinanceDateUtils.formatDisplayDate(tx.dateKey)} • ${FinanceDateUtils.formatDisplayTime12h(tx.timeText)} • ${tx.parsedPaymentMode.gujaratiLabel}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (tx.remark.isNotBlank()) {
                        Text(
                            text = "નોંધ: ${tx.remark}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedForAction = null
                        onEditTransaction(tx)
                    },
                    modifier = Modifier.testTag("history_edit_tx_btn")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_edit))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedForAction = null
                        confirmDeleteTx = tx
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = financeColors.expense),
                    modifier = Modifier.testTag("history_delete_tx_btn")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_delete))
                }
            }
        )
    }

    confirmDeleteTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTx = null },
            title = { Text("વ્યવહાર કાઢી નાખવો છે?") },
            text = {
                Text("${tx.categoryName} (${IndianCurrencyFormatter.formatPaise(tx.amountPaise)}) હંમેશા માટે કાઢી નાખવામાં આવશે.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(tx.id)
                        confirmDeleteTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = financeColors.expense)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTx = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
