package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.MonthlyIncomeExpenseBarChart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import com.example.util.LocalAppWallpaper
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.MonthlyChartPoint
import com.example.viewmodel.MonthlyReportSummary
import java.util.Locale

@Composable
fun ReportsScreen(
    selectedYear: Int,
    selectedMonth: Int,
    report: MonthlyReportSummary,
    onMonthYearChanged: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var showMonthYearPicker by remember { mutableStateOf(false) }

    val (prevYear, prevMonth) = FinanceDateUtils.previousMonth(selectedYear, selectedMonth)
    val comparisonPoints = listOf(
        MonthlyChartPoint(
            year = prevYear,
            month = prevMonth,
            label = FinanceDateUtils.formatMonthYearGujarati(prevYear, prevMonth),
            incomePaise = report.prevIncomePaise,
            expensePaise = report.prevExpensePaise
        ),
        MonthlyChartPoint(
            year = selectedYear,
            month = selectedMonth,
            label = FinanceDateUtils.formatMonthYearGujarati(selectedYear, selectedMonth),
            incomePaise = report.incomePaise,
            expensePaise = report.expensePaise
        )
    )

    val hasWallpaper = LocalAppWallpaper.current.hasWallpaper
    val reportsBg = if (hasWallpaper) {
        financeColors.reportsBackground.copy(alpha = 0.88f)
    } else {
        financeColors.reportsBackground
    }
    val reportOnBg = if (financeColors.reportsBackground.luminance() > 0.52f) {
        Color(0xFF0F172A)
    } else {
        Color(0xFFF8FAFC)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(reportsBg),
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
                    text = stringResource(R.string.reports_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = reportOnBg
                )
            }

            // Month & Year Picker Card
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
                    onOpenPicker = { showMonthYearPicker = true }
                )
            }

            // Monthly Summary Trio: Income, Expense, Balance
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportStatTile(
                        label = "માસિક આવક",
                        amountPaise = report.incomePaise,
                        accentColor = financeColors.income,
                        containerColor = financeColors.incomeContainer,
                        modifier = Modifier.weight(1f)
                    )
                    ReportStatTile(
                        label = "માસિક ખર્ચ",
                        amountPaise = report.expensePaise,
                        accentColor = financeColors.expense,
                        containerColor = financeColors.expenseContainer,
                        modifier = Modifier.weight(1f)
                    )
                    ReportStatTile(
                        label = "માસિક બેલેન્સ",
                        amountPaise = report.balancePaise,
                        accentColor = financeColors.balancePink,
                        containerColor = financeColors.balancePinkContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Previous Month Comparison Card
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
                        Text(
                            text = stringResource(R.string.reports_prev_comparison),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ગયો મહિનો: ${FinanceDateUtils.formatMonthYearGujarati(prevYear, prevMonth)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ComparisonDeltaRow(
                            label = "આવક",
                            currentPaise = report.incomePaise,
                            previousPaise = report.prevIncomePaise,
                            positiveIsGood = true
                        )
                        ComparisonDeltaRow(
                            label = "ખર્ચ",
                            currentPaise = report.expensePaise,
                            previousPaise = report.prevExpensePaise,
                            positiveIsGood = false
                        )
                        ComparisonDeltaRow(
                            label = "બેલેન્સ",
                            currentPaise = report.balancePaise,
                            previousPaise = report.prevBalancePaise,
                            positiveIsGood = true
                        )
                    }
                }
            }

            // Income vs Expense Bar Chart
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reports_bar_chart),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        MonthlyIncomeExpenseBarChart(points = comparisonPoints)
                    }
                }
            }

            // Category-wise Expense Breakdown
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.reports_category_breakdown),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${report.monthTransactionsCount} વ્યવહાર",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        CategoryDonutChart(
                            items = report.expenseBreakdown,
                            centerTitle = "કુલ ખર્ચ",
                            centerAmountPaise = report.expensePaise
                        )

                        if (report.expenseBreakdown.isEmpty()) {
                            Text(
                                text = "આ મહિનામાં કોઈ ખર્ચ નોંધાયો નથી",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(report.expenseBreakdown, key = { it.categoryId }) { item ->
                CategoryBreakdownRowCard(item = item)
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initialYear = selectedYear,
            initialMonth = selectedMonth,
            onDismiss = { showMonthYearPicker = false },
            onConfirm = { y, m ->
                onMonthYearChanged(y, m)
                showMonthYearPicker = false
            }
        )
    }
}

@Composable
fun MonthYearSwitcherCard(
    year: Int,
    month: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("prev_month_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "અગાઉનો મહિનો")
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenPicker)
                    .testTag("select_month_year_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = FinanceDateUtils.formatMonthYearGujarati(year, month),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("next_month_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "આગળનો મહિનો")
            }
        }
    }
}

@Composable
fun MonthYearPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var year by remember { mutableIntStateOf(initialYear) }
    var month by remember { mutableIntStateOf(initialMonth) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("મહિનો અને વર્ષ પસંદ કરો") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { year -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "અગાઉનું વર્ષ")
                    }
                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { year += 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "આગળનું વર્ષ")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 3) {
                                val m = row * 3 + col + 1
                                val selected = m == month
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { month = m }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = FinanceDateUtils.shortGujaratiMonthName(m),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(year, month) }) {
                Text("પસંદ કરો")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ReportStatTile(
    label: String,
    amountPaise: Long,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = IndianCurrencyFormatter.formatPaise(amountPaise),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ComparisonDeltaRow(
    label: String,
    currentPaise: Long,
    previousPaise: Long,
    positiveIsGood: Boolean
) {
    val financeColors = LocalFinanceColors.current
    val diff = currentPaise - previousPaise
    val pctText = if (previousPaise > 0L) {
        val pct = ((diff.toFloat() / previousPaise.toFloat()) * 100f)
        String.format(Locale.US, "%+.1f%%", pct)
    } else if (currentPaise > 0L) {
        "+100%"
    } else {
        "0%"
    }
    val isGood = if (diff == 0L) true else if (positiveIsGood) diff > 0L else diff < 0L
    val badgeColor = if (diff == 0L) MaterialTheme.colorScheme.onSurfaceVariant
    else if (isGood) financeColors.income else financeColors.expense

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "અગાઉ: ${IndianCurrencyFormatter.formatPaise(previousPaise)}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = NumericFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            color = badgeColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "${IndianCurrencyFormatter.formatPaise(diff, showPlusSign = true)} ($pctText)",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun CategoryBreakdownRowCard(
    item: CategoryBreakdownItem,
    modifier: Modifier = Modifier
) {
    val itemColor = Color(item.colorHex)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(itemColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIconHelper.iconForKey(item.iconKey),
                        contentDescription = item.categoryName,
                        tint = itemColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.transactionCount} વ્યવહાર",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(item.totalPaise),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", item.percentage),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = NumericFontFamily,
                        color = itemColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                color = itemColor,
                trackColor = itemColor.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
