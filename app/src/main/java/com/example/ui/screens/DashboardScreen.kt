package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GoogleSheetSyncConfig
import com.example.model.DebtType
import com.example.model.FinanceTransaction
import com.example.ui.components.UnifiedEntryKind
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.SuvicharSerifFontFamily
import com.example.util.DailyThought
import com.example.util.IndianCurrencyFormatter
import com.example.util.RemoteApkInfo
import com.example.util.WallpaperModalBottomSheet
import com.example.util.rememberCustomAppIcon
import com.example.viewmodel.FinanceHomeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: FinanceHomeState,
    userDisplayName: String?,
    sheetSyncConfig: GoogleSheetSyncConfig,
    customIconPath: String = "",
    customIconVersion: Long = 0L,
    suvicharProgressText: String = "",
    onOpenUnifiedEntry: (UnifiedEntryKind) -> Unit,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onAddTransfer: () -> Unit,
    onOpenCashHistory: () -> Unit,
    onOpenBankHistory: () -> Unit,
    onOpenDebts: (DebtType?) -> Unit,
    onAddDebt: (DebtType) -> Unit,
    onOpenNotes: () -> Unit,
    onAddNote: () -> Unit,
    onOpenTasks: () -> Unit,
    onAddTask: () -> Unit,
    onOpenSheetSettings: () -> Unit,
    isAppLockEnabled: Boolean,
    hasWallpaper: Boolean = false,
    onPickWallpaper: () -> Unit = {},
    availableUpdate: RemoteApkInfo? = null,
    onInstallUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    dailyThought: DailyThought? = null,
    onNextThought: () -> Unit = {},
    onRestartApp: () -> Unit = {},
    onOpenLockSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditTransaction: (FinanceTransaction) -> Unit,
    onViewAllHistory: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val dash = state.dashboard
    var showToolsSheet by remember { mutableStateOf(false) }
    val customIconBitmap = rememberCustomAppIcon(customIconPath, customIconVersion)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (availableUpdate != null) {
                item(key = "auto_update_banner") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        financeColors.heroStart,
                                        financeColors.heroMid,
                                        financeColors.heroEnd
                                    )
                                )
                            )
                            .testTag("dashboard_auto_update_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_available_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismissUpdate) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
                                }
                            }
                            Button(
                                onClick = onInstallUpdate,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(stringResource(R.string.update_download_apk), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Minimal Clean Header with optional Custom Gallery Icon
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (customIconBitmap != null) {
                            Image(
                                bitmap = customIconBitmap,
                                contentDescription = stringResource(R.string.app_title_gu),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenSettings() }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "નમસ્તે${if (!userDisplayName.isNullOrBlank()) ", $userDisplayName" else ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.app_title_gu),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRestartApp,
                            modifier = Modifier.testTag("dashboard_restart_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "રિફ્રેશ અને અપડેટ તપાસો",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showToolsSheet = true },
                            modifier = Modifier.testTag("dashboard_tools_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = "વધુ ટૂલ્સ",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_header_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Expressive Gujarati Suvichar Hero Card (Noto Serif Gujarati)
            if (dailyThought != null) {
                item(key = "suvichar_hero") {
                    val customBg = financeColors.suvicharCustomBg
                    val isLightSuvichar = customBg != null &&
                        (0.2126f * customBg.red + 0.7152f * customBg.green + 0.0722f * customBg.blue) > 0.55f
                    val titleAccent = if (isLightSuvichar) Color(0xFFB45309) else Color(0xFFFDE68A)
                    val quoteTextColor = if (isLightSuvichar) Color(0xFF0F172A) else Color.White
                    val subHintColor = if (isLightSuvichar) Color(0xFF475569) else Color.White.copy(alpha = 0.62f)
                    val cardGradient = if (customBg != null) {
                        Brush.linearGradient(
                            colors = listOf(
                                customBg,
                                customBg.copy(
                                    red = (customBg.red * 0.90f).coerceIn(0f, 1f),
                                    green = (customBg.green * 0.90f).coerceIn(0f, 1f),
                                    blue = (customBg.blue * 0.90f).coerceIn(0f, 1f)
                                )
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1E1B4B),
                                Color(0xFF312E81),
                                Color(0xFF0F766E)
                            )
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, titleAccent.copy(alpha = 0.42f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(cardGradient)
                            .clickable { onNextThought() }
                            .testTag("dashboard_daily_thought_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(titleAccent.copy(alpha = 0.2f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = titleAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "આજનો સુવિચાર",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = titleAccent,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                IconButton(
                                    onClick = onNextThought,
                                    modifier = Modifier.testTag("dashboard_next_thought_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "નવો સુવિચાર",
                                        tint = titleAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            AnimatedContent(
                                targetState = dailyThought,
                                transitionSpec = {
                                    (fadeIn() togetherWith fadeOut()) using SizeTransform(clip = false)
                                },
                                label = "suvichar_serif_anim"
                            ) { thought ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "“${thought.text}”",
                                        fontFamily = SuvicharSerifFontFamily,
                                        fontSize = 19.sp,
                                        lineHeight = 30.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = quoteTextColor,
                                        softWrap = true,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (thought.author.isNotBlank()) {
                                        Text(
                                            text = "— ${thought.author}",
                                            fontFamily = SuvicharSerifFontFamily,
                                            fontSize = 13.sp,
                                            fontStyle = FontStyle.Italic,
                                            color = titleAccent.copy(alpha = 0.92f),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "નવો સુવિચાર વાંચવા કાર્ડ પર ટેપ કરો",
                                style = MaterialTheme.typography.labelSmall,
                                color = subHintColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // ONLY Requested Core KPIs: Total Income & Total Expense
            item(key = "income_expense_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CleanKpiCard(
                        title = stringResource(R.string.dashboard_total_income),
                        amountPaise = dash.totalIncomePaise,
                        accentColor = financeColors.income,
                        containerColor = financeColors.incomeContainer,
                        icon = Icons.Filled.ArrowDownward,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_income_card")
                    )
                    CleanKpiCard(
                        title = stringResource(R.string.dashboard_total_expense),
                        amountPaise = dash.totalExpensePaise,
                        accentColor = financeColors.expense,
                        containerColor = financeColors.expenseContainer,
                        icon = Icons.Filled.ArrowUpward,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_expense_card")
                    )
                }
            }

            // Total Cash (રોકડ) & Total Bank/UPI (કુલ બેલેન્સ ભાગ)
            item(key = "cash_bank_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CleanKpiCard(
                        title = "કુલ રોકડ (Cash)",
                        amountPaise = dash.cashBalancePaise,
                        accentColor = financeColors.debtAmber,
                        containerColor = financeColors.debtAmberContainer,
                        icon = Icons.Filled.Payments,
                        onClick = onOpenCashHistory,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_cash_tile")
                    )
                    CleanKpiCard(
                        title = "કુલ બેંક / UPI",
                        amountPaise = dash.bankBalancePaise,
                        accentColor = financeColors.creditBlue,
                        containerColor = financeColors.creditBlueContainer,
                        icon = Icons.Filled.AccountBalance,
                        onClick = onOpenBankHistory,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_bank_tile")
                    )
                }
            }

            // Total Savings (કુલ બચત)
            item(key = "savings_card") {
                CleanKpiCard(
                    title = stringResource(R.string.dashboard_total_savings),
                    subtitle = if (dash.dedicatedSavingsPaise > 0L) "જમા બચત" else "ચોખ્ખી બચત",
                    amountPaise = dash.totalSavingsPaise,
                    accentColor = financeColors.savingsTeal,
                    containerColor = financeColors.savingsTealContainer,
                    icon = Icons.Filled.Savings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_savings_card")
                )
            }

            // Dedicated Unified Entry Button (આવક / ખર્ચ / દેવું / લેણું)
            item(key = "unified_entry_cta") {
                Button(
                    onClick = { onOpenUnifiedEntry(UnifiedEntryKind.EXPENSE) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("dashboard_unified_entry_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "આવક / ખર્ચ / દેવું / લેણું એન્ટ્રી કરો",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Direct One-Tap My Tasks Button (મારા ટાસ્ક)
            item(key = "direct_my_tasks_btn") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, financeColors.accentPurple.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenTasks() }
                        .testTag("dashboard_my_tasks_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(financeColors.accentPurple.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TaskAlt,
                                contentDescription = "મારા ટાસ્ક",
                                tint = financeColors.accentPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "મારા ટાસ્ક",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    dash.overdueTasksCount > 0 ->
                                        "${dash.pendingTasksCount} બાકી • ${dash.overdueTasksCount} સમય પૂર્ણ"
                                    dash.pendingTasksCount > 0 ->
                                        "${dash.pendingTasksCount} બાકી ટાસ્ક • ખોલવા ટેપ કરો"
                                    else -> "નવો ટાસ્ક ઉમેરો અને રિમાઇન્ડર સેટ કરો"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (dash.overdueTasksCount > 0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (dash.pendingTasksCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = financeColors.accentPurple.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${dash.pendingTasksCount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = financeColors.accentPurple,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = financeColors.accentPurple
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        WallpaperModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "વધુ સુવિધાઓ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                ToolRowItem(
                    title = "દેવું અને લેણું",
                    subtitle = "${dash.pendingPayableCount + dash.pendingReceivableCount} બાકી ખાતા",
                    icon = Icons.Filled.ReceiptLong,
                    tint = financeColors.debtAmber,
                    onClick = {
                        showToolsSheet = false
                        onOpenDebts(null)
                    }
                )
                ToolRowItem(
                    title = "રોકડ ↔ બેંક ટ્રાન્સફર",
                    subtitle = "ખાતા વચ્ચે રકમ ફેરબદલ કરો",
                    icon = Icons.Filled.SwapHoriz,
                    tint = financeColors.creditBlue,
                    onClick = {
                        showToolsSheet = false
                        onAddTransfer()
                    }
                )
                ToolRowItem(
                    title = "મારા ટાસ્ક",
                    subtitle = "${dash.pendingTasksCount} બાકી ટાસ્ક",
                    icon = Icons.Filled.TaskAlt,
                    tint = financeColors.accentPurple,
                    onClick = {
                        showToolsSheet = false
                        onOpenTasks()
                    }
                )
                ToolRowItem(
                    title = "મારી નોંધ",
                    subtitle = "${dash.activeNotesCount} સક્રિય નોંધ",
                    icon = Icons.Filled.StickyNote2,
                    tint = financeColors.savingsTeal,
                    onClick = {
                        showToolsSheet = false
                        onOpenNotes()
                    }
                )
                ToolRowItem(
                    title = "Google Sheet સિંક",
                    subtitle = when {
                        sheetSyncConfig.isConfigured && sheetSyncConfig.pendingCount > 0 ->
                            "કનેક્ટેડ • ${sheetSyncConfig.pendingCount} ઓફલાઇન બાકી"
                        sheetSyncConfig.isConfigured -> "કનેક્ટેડ"
                        else -> "સેટઅપ કરો"
                    },
                    icon = Icons.Filled.TableChart,
                    tint = financeColors.income,
                    onClick = {
                        showToolsSheet = false
                        onOpenSheetSettings()
                    }
                )
                ToolRowItem(
                    title = "વોલપેપર બદલો",
                    subtitle = if (hasWallpaper) "કસ્ટમ ફોટો ચાલુ છે" else "ગેલેરીમાંથી ફોટો પસંદ કરો",
                    icon = Icons.Filled.Wallpaper,
                    tint = financeColors.balancePink,
                    onClick = {
                        showToolsSheet = false
                        onPickWallpaper()
                    }
                )
                ToolRowItem(
                    title = if (isAppLockEnabled) "ઍપ લોક (ચાલુ)" else "ઍપ લોક સેટ કરો",
                    subtitle = "પાસવર્ડ અને ફિંગરપ્રિન્ટ સુરક્ષા",
                    icon = if (isAppLockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    tint = if (isAppLockEnabled) financeColors.income else MaterialTheme.colorScheme.primary,
                    onClick = {
                        showToolsSheet = false
                        onOpenLockSettings()
                    }
                )
                ToolRowItem(
                    title = stringResource(R.string.auth_sign_out),
                    subtitle = "એકાઉન્ટમાંથી બહાર નીકળો",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    tint = financeColors.expense,
                    onClick = {
                        showToolsSheet = false
                        onSignOut()
                    }
                )
            }
        }
    }
}

@Composable
private fun CleanKpiCard(
    title: String,
    amountPaise: Long,
    accentColor: Color,
    containerColor: Color,
    icon: ImageVector,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
            Text(
                text = IndianCurrencyFormatter.formatPaise(amountPaise),
                style = MaterialTheme.typography.headlineSmall,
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
private fun ToolRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f))
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
