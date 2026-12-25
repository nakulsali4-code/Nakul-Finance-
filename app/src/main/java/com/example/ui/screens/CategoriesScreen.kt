package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.TransactionType
import com.example.ui.components.CategoryEditDialog
import com.example.ui.components.CategoryIconHelper
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.IndianCurrencyFormatter
import java.util.Locale

@Composable
fun CategoriesScreen(
    categories: List<FinanceCategory>,
    transactions: List<FinanceTransaction>,
    isSaving: Boolean,
    onSaveCategory: (editingId: String?, name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var selectedTab by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingCategory by remember { mutableStateOf<FinanceCategory?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var confirmDeleteCategory by remember { mutableStateOf<FinanceCategory?>(null) }

    val filteredCategories = categories.filter { it.parsedType == selectedTab }
    val relevantTransactions = transactions.filter { it.parsedType == selectedTab }
    val grandTotalPaise = relevantTransactions.sumOf { it.amountPaise }
    val totalsByCatId = relevantTransactions.groupBy { it.categoryId }
        .mapValues { (_, list) -> list.sumOf { it.amountPaise } to list.size }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.categories_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            editingCategory = null
                            showCategoryDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("add_category_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("નવી ઉમેરો")
                    }
                }
            }

            // Type Toggle: Expense / Income
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TransactionType.entries.forEach { t ->
                        val selected = selectedTab == t
                        val accent = if (t == TransactionType.INCOME) financeColors.income else financeColors.expense
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTab = t }
                                .testTag("category_tab_${t.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${t.gujaratiLabel} કેટેગરી",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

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
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "કુલ ${selectedTab.gujaratiLabel} (${filteredCategories.size} કેટેગરી)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = IndianCurrencyFormatter.formatPaise(grandTotalPaise),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == TransactionType.INCOME) financeColors.income else financeColors.expense
                        )
                    }
                }
            }

            items(filteredCategories, key = { it.id }) { cat ->
                val (catAmount, txCount) = totalsByCatId[cat.id] ?: (0L to 0)
                val pct = if (grandTotalPaise > 0L) (catAmount.toFloat() / grandTotalPaise.toFloat()) * 100f else 0f
                val catColor = Color(cat.colorHex)
                val tintedBg = catColor.copy(alpha = 0.12f)
                    .compositeOver(MaterialTheme.colorScheme.surface)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = tintedBg),
                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.30f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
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
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(catColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryIconHelper.iconForKey(cat.iconKey),
                                    contentDescription = cat.name,
                                    tint = catColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${IndianCurrencyFormatter.formatPaise(catAmount)} • ${String.format(Locale.US, "%.1f%%", pct)} ($txCount વ્યવહાર)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = NumericFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    editingCategory = cat
                                    showCategoryDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { confirmDeleteCategory = cat }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = financeColors.expense,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = catColor,
                            trackColor = catColor.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCategoryDialog) {
        CategoryEditDialog(
            initialType = selectedTab,
            editingCategory = editingCategory,
            isSaving = isSaving,
            onDismiss = { showCategoryDialog = false },
            onSave = { editId, name, type, iconKey, colorHex ->
                onSaveCategory(editId, name, type, iconKey, colorHex)
                showCategoryDialog = false
            }
        )
    }

    confirmDeleteCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { confirmDeleteCategory = null },
            title = { Text("કેટેગરી કાઢી નાખવી છે?") },
            text = { Text("'${cat.name}' કેટેગરી કાઢી નાખવામાં આવશે.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat.id)
                        confirmDeleteCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = financeColors.expense)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCategory = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
