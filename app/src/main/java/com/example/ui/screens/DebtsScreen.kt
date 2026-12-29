package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.compositeOver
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
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter

private enum class DebtFilterOption(val label: String) {
    ALL("બધા"),
    PAYABLE("દેવું (આપવાના)"),
    RECEIVABLE("લેણું (લેવાના)")
}

private enum class DebtStatusFilter(val label: String) {
    PENDING("બાકી"),
    SETTLED("ચૂકતે"),
    ALL("બધી સ્થિતિ")
}

@Composable
fun DebtsScreen(
    debtEntries: List<DebtEntry>,
    initialTypeFilter: DebtType?,
    totalPayablePaise: Long,
    totalReceivablePaise: Long,
    isSaving: Boolean,
    onBack: () -> Unit,
    onAddDebt: (DebtType) -> Unit,
    onEditDebt: (DebtEntry) -> Unit,
    onRecordPayment: (entry: DebtEntry, addedPaise: Long) -> Unit,
    onMarkSettled: (DebtEntry) -> Unit,
    onDeleteDebt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val financeColors = LocalFinanceColors.current
    var typeFilter by remember(initialTypeFilter) {
        mutableStateOf(
            when (initialTypeFilter) {
                DebtType.PAYABLE -> DebtFilterOption.PAYABLE
                DebtType.RECEIVABLE -> DebtFilterOption.RECEIVABLE
                null -> DebtFilterOption.ALL
            }
        )
    }
    var statusFilter by remember { mutableStateOf(DebtStatusFilter.PENDING) }
    var searchQuery by remember { mutableStateOf("") }

    var paymentDialogEntry by remember { mutableStateOf<DebtEntry?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<DebtEntry?>(null) }

    val filteredEntries = remember(debtEntries, typeFilter, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        debtEntries.filter { entry ->
            val matchesType = when (typeFilter) {
                DebtFilterOption.ALL -> true
                DebtFilterOption.PAYABLE -> entry.parsedType == DebtType.PAYABLE
                DebtFilterOption.RECEIVABLE -> entry.parsedType == DebtType.RECEIVABLE
            }
            val matchesStatus = when (statusFilter) {
                DebtStatusFilter.PENDING -> entry.parsedStatus == DebtStatus.PENDING && entry.remainingPaise > 0L
                DebtStatusFilter.SETTLED -> entry.parsedStatus == DebtStatus.SETTLED || entry.remainingPaise == 0L
                DebtStatusFilter.ALL -> true
            }
            val matchesQuery = q.isEmpty() ||
                entry.personName.lowercase().contains(q) ||
                entry.note.lowercase().contains(q)
            matchesType && matchesStatus && matchesQuery
        }.sortedByDescending { it.timestampMillis }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("debts_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "પાછા જાઓ"
                            )
                        }
                        Text(
                            text = stringResource(R.string.debts_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("debts_screen_title")
                        )
                    }
                    Button(
                        onClick = {
                            val defaultType = if (typeFilter == DebtFilterOption.RECEIVABLE) {
                                DebtType.RECEIVABLE
                            } else {
                                DebtType.PAYABLE
                            }
                            onAddDebt(defaultType)
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("debts_add_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ઉમેરો")
                    }
                }
            }

            // Summary Totals Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = financeColors.debtAmberContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.debts_total_payable),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = financeColors.debtAmber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = IndianCurrencyFormatter.formatPaise(totalPayablePaise),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Surface(
                                color = financeColors.creditBlueContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.debts_total_receivable),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = financeColors.creditBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = IndianCurrencyFormatter.formatPaise(totalReceivablePaise),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        val netPosition = totalReceivablePaise - totalPayablePaise
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ચોખ્ખો હિસાબ (લેણું - દેવું)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(netPosition, showPlusSign = true),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    netPosition > 0L -> financeColors.creditBlue
                                    netPosition < 0L -> financeColors.debtAmber
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("વ્યક્તિનું નામ અથવા નોંધ શોધો…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "સાફ કરો")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debts_search_input")
                )
            }

            // Filter Chips Row 1: Type
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DebtFilterOption.entries.forEach { option ->
                        FilterChip(
                            selected = typeFilter == option,
                            onClick = { typeFilter = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("debts_filter_${option.name.lowercase()}")
                        )
                    }
                }
            }

            // Filter Chips Row 2: Status
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DebtStatusFilter.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("debts_status_${st.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "કોઈ દેવું કે લેણું નોંધાયેલું નથી",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ઉપરના '+ ઉમેરો' બટનથી કોઈ વ્યક્તિને આપેલા કે લીધેલા પૈસાનો હિસાબ ઉમેરો.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    DebtEntryCard(
                        entry = entry,
                        onRecordPayment = { paymentDialogEntry = entry },
                        onMarkSettled = { onMarkSettled(entry) },
                        onEdit = { onEditDebt(entry) },
                        onDelete = { deleteConfirmEntry = entry }
                    )
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
    }

    val activePayEntry = paymentDialogEntry
    if (activePayEntry != null) {
        var partialInput by remember(activePayEntry.id) { mutableStateOf("") }
        var err by remember(activePayEntry.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { paymentDialogEntry = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (activePayEntry.parsedType == DebtType.PAYABLE) {
                            "${activePayEntry.personName} ને ચુકવણી નોંધો"
                        } else {
                            "${activePayEntry.personName} પાસેથી મળેલ રકમ"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val paise = IndianCurrencyFormatter.parseRupeesInputToPaise(partialInput)
                            when {
                                paise == null || paise <= 0L -> err = "માન્ય રકમ દાખલ કરો"
                                paise > activePayEntry.remainingPaise -> {
                                    err = "રકમ બાકી રકમ (${IndianCurrencyFormatter.formatPaise(activePayEntry.remainingPaise)}) થી વધુ ન હોઈ શકે"
                                }
                                else -> {
                                    onRecordPayment(activePayEntry, paise)
                                    paymentDialogEntry = null
                                }
                            }
                        },
                        enabled = !isSaving,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("debt_partial_payment_save_btn")
                    ) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "બાકી રકમ: ${IndianCurrencyFormatter.formatPaise(activePayEntry.remainingPaise)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = partialInput,
                        onValueChange = { raw ->
                            if (raw.all { it.isDigit() || it == '.' }) {
                                partialInput = raw
                                err = null
                            }
                        },
                        label = { Text("આજે ચૂકવેલ / મળેલ રકમ (₹)") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debt_partial_payment_input")
                    )
                    TextButton(
                        onClick = {
                            partialInput = IndianCurrencyFormatter.paiseToEditableString(
                                activePayEntry.remainingPaise
                            )
                            err = null
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("પૂરી બાકી રકમ ભરો")
                    }
                    if (err != null) {
                        Text(
                            text = err ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { paymentDialogEntry = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    val activeDelete = deleteConfirmEntry
    if (activeDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmEntry = null },
            title = { Text("એન્ટ્રી કાઢી નાખવી છે?") },
            text = {
                Text("${activeDelete.personName} (${IndianCurrencyFormatter.formatPaise(activeDelete.amountPaise)}) નો હિસાબ હંમેશા માટે દૂર થશે.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDebt(activeDelete.id)
                        deleteConfirmEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmEntry = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun DebtEntryCard(
    entry: DebtEntry,
    onRecordPayment: () -> Unit,
    onMarkSettled: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val isPayable = entry.parsedType == DebtType.PAYABLE
    val accent = if (isPayable) financeColors.debtAmber else financeColors.creditBlue
    val container = if (isPayable) financeColors.debtAmberContainer else financeColors.creditBlueContainer
    val isSettled = entry.parsedStatus == DebtStatus.SETTLED || entry.remainingPaise == 0L
    val progress = if (entry.amountPaise > 0L) {
        (entry.paidPaise.toFloat() / entry.amountPaise.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val cardBg = if (isSettled) {
        financeColors.income.copy(alpha = 0.08f)
            .compositeOver(MaterialTheme.colorScheme.surface)
    } else {
        accent.copy(alpha = 0.10f)
            .compositeOver(MaterialTheme.colorScheme.surface)
    }
    val cardBorderColor = if (isSettled) {
        financeColors.income.copy(alpha = 0.28f)
    } else {
        accent.copy(alpha = 0.30f)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("debt_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPayable) {
                            Icons.AutoMirrored.Filled.CallMade
                        } else {
                            Icons.AutoMirrored.Filled.CallReceived
                        },
                        contentDescription = entry.parsedType.shortLabel,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entry.personName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = container,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = entry.parsedType.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(FinanceDateUtils.formatDisplayDate(entry.dateKey))
                            if (entry.dueDateKey.isNotBlank()) {
                                append(" • નિયત: ${FinanceDateUtils.formatDisplayDate(entry.dueDateKey)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(
                            if (isSettled) entry.amountPaise else entry.remainingPaise
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettled) financeColors.income else accent
                    )
                    Text(
                        text = if (isSettled) "ચૂકતે" else "બાકી",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSettled) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (entry.paidPaise > 0L && !isSettled) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = accent,
                        trackColor = container,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "કુલ: ${IndianCurrencyFormatter.formatPaise(entry.amountPaise)} • ચૂકવેલ: ${IndianCurrencyFormatter.formatPaise(entry.paidPaise)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = NumericFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (entry.note.isNotBlank()) {
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSettled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRecordPayment,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ચુકવણી", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = onMarkSettled,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = financeColors.income,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ચૂકતે", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    Surface(
                        color = financeColors.incomeContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "પૂર્ણ હિસાબ ચૂકતે",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = financeColors.income,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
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
}
