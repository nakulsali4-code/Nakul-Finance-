package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.auth.BiometricAvailability
import com.example.auth.BiometricHelper
import com.example.data.AppColorPalette
import com.example.data.AppLockConfig
import com.example.data.AppThemeMode
import com.example.data.GoogleSheetSyncConfig
import com.example.ui.theme.BalancePink
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.OceanPrimary
import com.example.ui.theme.SavingsTeal
import com.example.ui.theme.SunsetPrimary
import com.example.util.DailyThoughts
import com.example.util.rememberCustomAppIcon
import com.example.util.rememberWallpaperImage
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Image
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    lockConfig: AppLockConfig,
    sheetSyncConfig: GoogleSheetSyncConfig,
    userDisplayName: String?,
    userEmail: String?,
    onBack: () -> Unit,
    onOpenLockSettings: () -> Unit,
    onLockNow: () -> Unit,
    onBiometricToggled: suspend (Boolean) -> Unit,
    onThemeModeChanged: suspend (AppThemeMode) -> Unit,
    onColorPaletteChanged: suspend (AppColorPalette) -> Unit,
    onOpenSectionColors: () -> Unit = {},
    onFontScaleChanged: suspend (Float) -> Unit = {},
    onPickWallpaper: () -> Unit,
    onRemoveWallpaper: suspend () -> Unit,
    onWallpaperDimChanged: suspend (Float) -> Unit,
    onPickCustomIcon: () -> Unit = {},
    onRemoveCustomIcon: suspend () -> Unit = {},
    onPinCustomIconShortcut: () -> Unit = {},
    isSuvichar10mEnabled: Boolean = false,
    onSuvichar10mToggled: (Boolean) -> Unit = {},
    onSendSuvicharNow: () -> Unit = {},
    onPinSuvicharWidget: () -> Unit = {},
    onNotificationsToggled: suspend (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenSheetSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val biometricStatus = remember(context) { BiometricHelper.checkAvailability(context) }
    val scope = rememberCoroutineScope()
    val financeColors = LocalFinanceColors.current
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { onNotificationsToggled(true) }
            onSendTestNotification()
        }
    }

    var pendingSuvicharActionEnable by remember { mutableStateOf(false) }
    val suvicharPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingSuvicharActionEnable) {
                onSuvichar10mToggled(true)
            }
            onSendSuvicharNow()
        }
        pendingSuvicharActionEnable = false
    }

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
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "પાછા જાઓ"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Welcome ${lockConfig.greetingName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Security & App Password Section (Top Priority)
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_security_section),
                    icon = Icons.Filled.Security
                )
                Spacer(Modifier.height(6.dp))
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    icon = if (lockConfig.isLockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    tint = if (lockConfig.isLockEnabled) financeColors.income else MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "ઍપ પાસવર્ડ લોક",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (lockConfig.isLockEnabled) {
                                            "ચાલુ છે — ખોલતી વખતે પાસવર્ડ પૂછશે"
                                        } else {
                                            "બંધ છે — હમણાં પાસવર્ડ સેટ કરો"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (lockConfig.isLockEnabled) {
                                    financeColors.incomeContainer
                                } else {
                                    financeColors.debtAmberContainer
                                }
                            ) {
                                Text(
                                    text = if (lockConfig.isLockEnabled) "ચાલુ" else "બંધ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (lockConfig.isLockEnabled) financeColors.income else financeColors.debtAmber,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "વેલકમ મેસેજ: Welcome ${lockConfig.greetingName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Fingerprint,
                                    tint = financeColors.heroStart
                                )
                                Column {
                                    Text(
                                        text = "ફિંગરપ્રિન્ટ / ફેસ લોક",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = when (biometricStatus) {
                                            BiometricAvailability.AVAILABLE -> "ફિંગરપ્રિન્ટ કે ફેસથી ઍપ ખોલો"
                                            BiometricAvailability.NONE_ENROLLED -> "પહેલા ફોનમાં ફિંગરપ્રિન્ટ/ફેસ ઉમેરો"
                                            BiometricAvailability.UNAVAILABLE -> "આ ફોનમાં બાયોમેટ્રિક ઉપલબ્ધ નથી"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = lockConfig.biometricEnabled && biometricStatus == BiometricAvailability.AVAILABLE,
                                enabled = biometricStatus == BiometricAvailability.AVAILABLE,
                                onCheckedChange = { enabled ->
                                    scope.launch { onBiometricToggled(enabled) }
                                },
                                modifier = Modifier.testTag("settings_biometric_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenLockSettings,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_manage_password_btn")
                            ) {
                                Icon(
                                    imageVector = if (lockConfig.isLockEnabled) Icons.Filled.Security else Icons.Filled.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (lockConfig.isLockEnabled) "પાસવર્ડ / નામ બદલો" else "પાસવર્ડ સેટ કરો",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (lockConfig.isLockEnabled) {
                                OutlinedButton(
                                    onClick = onLockNow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_lock_now_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = stringResource(R.string.lock_now),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("લોક કરો", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Color & Theme Section
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_theme_section),
                    icon = Icons.Filled.Palette
                )
                Spacer(Modifier.height(6.dp))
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
                        Text(
                            text = "ઍપનો રંગ (કલર થીમ) પસંદ કરો",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppColorPalette.entries.forEach { palette ->
                                val selected = lockConfig.colorPalette == palette
                                val swatchColors = when (palette) {
                                    AppColorPalette.VIBRANT -> listOf(BalancePink, IndigoPrimary)
                                    AppColorPalette.OCEAN -> listOf(OceanPrimary, SavingsTeal)
                                    AppColorPalette.SUNSET -> listOf(SunsetPrimary, CoralTertiary)
                                    AppColorPalette.EMERALD -> listOf(EmeraldPrimary, BalancePink)
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            scope.launch { onColorPaletteChanged(palette) }
                                        }
                                        .padding(vertical = 6.dp)
                                        .testTag("settings_palette_${palette.name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(swatchColors))
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = palette.labelGu,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = palette.labelGu,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val customColors = lockConfig.customColors
                        val previewDots = listOf(
                            customColors.appBackground?.let(::Color) ?: MaterialTheme.colorScheme.background,
                            customColors.reportsBackground?.let(::Color) ?: financeColors.reportsBackground,
                            customColors.cardSurface?.let(::Color) ?: MaterialTheme.colorScheme.surface,
                            customColors.primaryAccent?.let(::Color) ?: MaterialTheme.colorScheme.primary,
                            customColors.incomeColor?.let(::Color) ?: financeColors.income,
                            customColors.expenseColor?.let(::Color) ?: financeColors.expense
                        )
                        Surface(
                            onClick = onOpenSectionColors,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_section_colors_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "દરેક વિભાગનો રંગ જાતે પસંદ કરો",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        previewDots.forEach { dotColor ->
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                                    .border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "ખોલો",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "લાઇટ / ડાર્ક મોડ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = lockConfig.themeMode == mode
                                val modeIcon = when (mode) {
                                    AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                    AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                    AppThemeMode.DARK -> Icons.Filled.DarkMode
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        scope.launch { onThemeModeChanged(mode) }
                                    },
                                    label = {
                                        Text(
                                            text = mode.labelGu,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_theme_${mode.name.lowercase()}")
                                )
                            }
                        }

                        HorizontalDivider()

                        // Persisted App Font Size (word small/large)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val fontPct = (lockConfig.appFontScale * 100f).toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "અક્ષરની સાઇઝ (નાના / મોટા)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "$fontPct%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val presets = listOf(
                                    "નાના" to 0.90f,
                                    "સામાન્ય" to 1.00f,
                                    "મોટા" to 1.12f,
                                    "બહુ મોટા" to 1.25f
                                )
                                presets.forEach { (label, value) ->
                                    val selected = kotlin.math.abs(lockConfig.appFontScale - value) < 0.03f
                                    FilterChip(
                                        selected = selected,
                                        onClick = { scope.launch { onFontScaleChanged(value) } },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_font_preset_${(value * 100).toInt()}")
                                    )
                                }
                            }
                            Slider(
                                value = lockConfig.appFontScale.coerceIn(
                                    AppLockConfig.MIN_FONT_SCALE,
                                    AppLockConfig.MAX_FONT_SCALE
                                ),
                                onValueChange = { scale ->
                                    scope.launch { onFontScaleChanged(scale) }
                                },
                                valueRange = AppLockConfig.MIN_FONT_SCALE..AppLockConfig.MAX_FONT_SCALE,
                                modifier = Modifier.testTag("settings_font_scale_slider")
                            )
                            Text(
                                text = "નમૂનો: ₹12,500 આવક — તમારી સેટ કરેલી સાઇઝ, વોલપેપર અને રંગો નવી અપડેટ પછી પણ એવા જ સાચવાયેલા રહેશે.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider()

                        // Custom Photo Wallpaper / Theme
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.Wallpaper,
                                tint = financeColors.balancePink
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.wallpaper_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (lockConfig.hasWallpaper) {
                                        "તમારો પસંદ કરેલો ફોટો બેકગ્રાઉન્ડમાં ચાલુ છે"
                                    } else {
                                        "ગેલેરીમાંથી તમારો મનપસંદ ફોટો ઍપના બેકગ્રાઉન્ડમાં મૂકો"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (lockConfig.hasWallpaper) {
                            val previewBitmap = rememberWallpaperImage(
                                lockConfig.wallpaperPath,
                                lockConfig.wallpaperVersion
                            )
                            if (previewBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                ) {
                                    Image(
                                        bitmap = previewBitmap,
                                        contentDescription = stringResource(R.string.wallpaper_title),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    val safeAlpha = lockConfig.wallpaperDimAlpha.coerceIn(0.45f, 0.92f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                MaterialTheme.colorScheme.background.copy(
                                                    alpha = safeAlpha
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(horizontal = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "મારું પર્સનલ ફાઇનાન્સ",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "₹1,25,000 • સ્પષ્ટ વાંચન પ્રીવ્યૂ",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val dimPercent = (lockConfig.wallpaperDimAlpha.coerceIn(0.45f, 0.90f) * 100).toInt()
                                Text(
                                    text = "${stringResource(R.string.wallpaper_dim_label)}: $dimPercent%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = lockConfig.wallpaperDimAlpha.coerceIn(0.45f, 0.90f),
                                    onValueChange = { value ->
                                        scope.launch { onWallpaperDimChanged(value) }
                                    },
                                    valueRange = 0.45f..0.90f,
                                    modifier = Modifier.testTag("settings_wallpaper_dim_slider")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPickWallpaper,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_pick_wallpaper_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Wallpaper,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (lockConfig.hasWallpaper) {
                                        stringResource(R.string.wallpaper_change_button)
                                    } else {
                                        stringResource(R.string.wallpaper_pick_button)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (lockConfig.hasWallpaper) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { onRemoveWallpaper() }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = financeColors.expense
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_remove_wallpaper_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.wallpaper_remove_button),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "હટાવો",
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom Gallery App Icon & Home Shortcut Section
            item {
                val customIconBitmap = rememberCustomAppIcon(
                    lockConfig.customIconPath,
                    lockConfig.customIconVersion
                )
                SettingsSectionHeader(
                    title = "કસ્ટમ ઍપ આઇકોન (ગેલેરીમાંથી)",
                    icon = Icons.Filled.Image
                )
                Spacer(Modifier.height(6.dp))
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (customIconBitmap != null) {
                                Image(
                                    bitmap = customIconBitmap,
                                    contentDescription = "કસ્ટમ ઍપ આઇકોન",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            } else {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Image,
                                    tint = financeColors.heroMid
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lockConfig.hasCustomIcon) "તમારો કસ્ટમ ફોટો આઇકોન સેટ છે" else "તમારો ફોટો ઍપ આઇકોન તરીકે મૂકો",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "આ ફોટો ઍપની અંદર અને હોમ સ્ક્રીન શોર્ટકટ આઇકોન તરીકે દેખાશે.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPickCustomIcon,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_pick_custom_icon_btn")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (lockConfig.hasCustomIcon) "ફોટો બદલો" else "ગેલેરીમાંથી ફોટો લો", maxLines = 1)
                            }
                            if (lockConfig.hasCustomIcon) {
                                OutlinedButton(
                                    onClick = { scope.launch { onRemoveCustomIcon() } },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = financeColors.expense),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_remove_custom_icon_btn")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "હટાવો", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (lockConfig.hasCustomIcon) {
                            OutlinedButton(
                                onClick = onPinCustomIconShortcut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_pin_custom_icon_btn")
                            ) {
                                Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("હોમ સ્ક્રીન પર આ ફોટો આઇકોન મૂકો")
                            }
                        }

                        Text(
                            text = "નોંધ: Android સુરક્ષા નિયમ મુજબ મૂળ APK આઇકોન રનટાઇમમાં બદલાતો નથી, એટલે આ બટનથી તમારા ફોટાનો અસલી આઇકોન સીધો હોમ સ્ક્રીન પર ઉમેરાશે.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Suvichar Widget & 10-minute Alert Section
            item {
                SettingsSectionHeader(
                    title = "સુવિચાર (${DailyThoughts.totalCount}+) અને વિજેટ",
                    icon = Icons.Filled.AutoAwesome
                )
                Spacer(Modifier.height(6.dp))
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.AutoAwesome,
                                    tint = financeColors.debtAmber
                                )
                                Column {
                                    Text(
                                        text = "સ્ક્રીન ઓન થતા નવો સુવિચાર",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${DailyThoughts.totalCount} સુવિચારોમાંથી મોબાઇલની સ્ક્રીન ઓન થતા તરત આવશે",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isSuvichar10mEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        pendingSuvicharActionEnable = true
                                        suvicharPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSuvichar10mToggled(enabled)
                                    }
                                },
                                modifier = Modifier.testTag("settings_suvichar_screen_on_switch")
                            )
                        }

                        Text(
                            text = "દર 10 મિનિટવાળું એલર્ટ બંધ કરાયું છે. સ્ક્રીન ઓન થતા જ સુવિચાર આપવા માટે એક નાની શાંત સેવા બેકગ્રાઉન્ડમાં ચાલુ રહેશે.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPinSuvicharWidget,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_pin_suvichar_widget_btn")
                            ) {
                                Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("હોમ વિજેટ મૂકો", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        pendingSuvicharActionEnable = false
                                        suvicharPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSendSuvicharNow()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_send_suvichar_now_btn")
                            ) {
                                Text("ટેસ્ટ સુવિચાર", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Notifications Section
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_notifications_section),
                    icon = Icons.Filled.NotificationsActive
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.NotificationsActive,
                                    tint = financeColors.savingsTeal
                                )
                                Column {
                                    Text(
                                        text = "રિમાઇન્ડર નોટિફિકેશન",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "ટાસ્ક અને નોંધ માટે સ્ક્રીન પર એલર્ટ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = lockConfig.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    scope.launch { onNotificationsToggled(enabled) }
                                },
                                modifier = Modifier.testTag("settings_notifications_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestNotification()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_test_notification_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("ટેસ્ટ નોટિફિકેશન મોકલી ચકાસો")
                        }
                    }
                }
            }

            // Google Sheet Sync Section
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_sync_section),
                    icon = Icons.Filled.TableChart
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    onClick = onOpenSheetSettings,
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sheets_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.TableChart,
                                tint = if (sheetSyncConfig.isConfigured) {
                                    financeColors.income
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.sheets_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when {
                                        sheetSyncConfig.isConfigured && sheetSyncConfig.pendingCount > 0 ->
                                            "જોડાયેલ છે • ${sheetSyncConfig.pendingCount} ઓફલાઇન એન્ટ્રી બાકી"
                                        sheetSyncConfig.isConfigured && sheetSyncConfig.autoSyncEnabled ->
                                            "જોડાયેલ છે • ઓટો-સિંક (લોગ આઉટ વખતે પણ)"
                                        sheetSyncConfig.isConfigured ->
                                            "જોડાયેલ છે • મેન્યુઅલ"
                                        else ->
                                            "હજુ જોડાયેલ નથી — એક વાર સેટ કરવા ક્લિક કરો"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Account Section
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_account_section),
                    icon = Icons.Filled.Person
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.Person,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userDisplayName?.ifBlank { null } ?: lockConfig.greetingName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showSignOutConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = financeColors.expense
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sign_out_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.auth_sign_out))
                        }

                        Text(
                            text = "${stringResource(R.string.app_name)} • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("સાઇન આઉટ કરવું છે?") },
            text = { Text("તમારો બધો હિસાબ Google એકાઉન્ટમાં સુરક્ષિત રહેશે.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("settings_sign_out_confirm_btn")
                ) {
                    Text(stringResource(R.string.auth_sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
