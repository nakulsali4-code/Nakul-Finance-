package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.TransactionType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.MonthlyChartPoint
import kotlin.math.max

@Composable
fun MonthlyIncomeExpenseBarChart(
    points: List<MonthlyChartPoint>,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val incomeColor = financeColors.income
    val expenseColor = financeColors.expense

    if (points.isEmpty() || points.all { it.incomePaise == 0L && it.expensePaise == 0L }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "ચાર્ટ જોવા માટે આવક અથવા ખર્ચ ઉમેરો",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val maxVal = max(
        1L,
        points.maxOf { max(it.incomePaise, it.expensePaise) }
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = incomeColor, label = "આવક")
            ChartLegendDot(color = expenseColor, label = "ખર્ચ")
            Spacer(Modifier.weight(1f))
            Text(
                text = "મહત્તમ: ${IndianCurrencyFormatter.formatCompact(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = NumericFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val w = size.width
            val h = size.height
            val gridLines = 3
            for (i in 0..gridLines) {
                val y = h - (h / gridLines) * i
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val groupCount = points.size.coerceAtLeast(1)
            val groupWidth = w / groupCount
            val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 24.dp.toPx())
            val gap = (groupWidth * 0.08f).coerceAtLeast(3.dp.toPx())
            val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = ((pt.incomePaise.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx()))
                    .coerceAtLeast(if (pt.incomePaise > 0L) 6.dp.toPx() else 0f)
                val expHeight = ((pt.expensePaise.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx()))
                    .coerceAtLeast(if (pt.expensePaise > 0L) 6.dp.toPx() else 0f)

                if (incHeight > 0f) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, h - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = corner
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + gap / 2f, h - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdownItem>,
    centerTitle: String,
    centerAmountPaise: Long,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeWidth = 22.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            if (items.isEmpty() || centerAmountPaise <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            } else {
                var startAngle = -90f
                val gapDegrees = if (items.size > 1) 2.5f else 0f
                items.forEach { item ->
                    val sweep = (item.percentage / 100f) * 360f
                    val adjustedSweep = (sweep - gapDegrees).coerceAtLeast(1.5f)
                    drawArc(
                        color = Color(item.colorHex),
                        startAngle = startAngle,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = IndianCurrencyFormatter.formatCompact(centerAmountPaise),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    transaction: FinanceTransaction,
    category: FinanceCategory?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val txType = transaction.parsedType
    val amountColor = when (txType) {
        TransactionType.INCOME -> financeColors.income
        TransactionType.EXPENSE -> financeColors.expense
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
    }
    val badgeBg = when {
        txType == TransactionType.TRANSFER -> MaterialTheme.colorScheme.primaryContainer
        category != null -> Color(category.colorHex).copy(alpha = 0.14f)
        txType == TransactionType.INCOME -> financeColors.incomeContainer
        else -> financeColors.expenseContainer
    }
    val badgeTint = when {
        txType == TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
        category != null -> Color(category.colorHex)
        else -> amountColor
    }

    val rowBg = badgeTint.copy(alpha = 0.09f)
        .compositeOver(MaterialTheme.colorScheme.surface)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = rowBg),
        border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.24f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (txType == TransactionType.TRANSFER) {
                        androidx.compose.material.icons.Icons.Filled.SwapHoriz
                    } else {
                        CategoryIconHelper.iconForKey(category?.iconKey ?: "other")
                    },
                    contentDescription = transaction.categoryName,
                    tint = badgeTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.categoryName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleText = buildString {
                    append(FinanceDateUtils.formatDisplayDate(transaction.dateKey))
                    append(" • ")
                    append(FinanceDateUtils.formatDisplayTime12h(transaction.timeText))
                    if (transaction.remark.isNotBlank()) {
                        append(" • ")
                        append(transaction.remark)
                    }
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (txType == TransactionType.TRANSFER) {
                                "રોકડ ↔ બેંક"
                            } else {
                                transaction.parsedPaymentMode.gujaratiLabel
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = transaction.transactionCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = NumericFontFamily,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = when (txType) {
                    TransactionType.INCOME -> "+${IndianCurrencyFormatter.formatPaise(transaction.amountPaise)}"
                    TransactionType.EXPENSE -> "-${IndianCurrencyFormatter.formatPaise(transaction.amountPaise)}"
                    TransactionType.TRANSFER -> "⇄ ${IndianCurrencyFormatter.formatPaise(transaction.amountPaise)}"
                },
                style = MaterialTheme.typography.titleSmall,
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}
