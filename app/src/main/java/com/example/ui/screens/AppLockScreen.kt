package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.BiometricHelper
import com.example.data.AppLockManager
import com.example.ui.components.AppUpdateDialog
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericFontFamily
import com.example.util.CustomWallpaperBackground
import com.example.util.RemoteApkInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeSplashScreen(
    greetingName: String,
    onFinished: () -> Unit,
    wallpaperPath: String = "",
    wallpaperVersion: Long = 0L,
    wallpaperDimAlpha: Float = 0.62f,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val heroStart = financeColors.heroStart
    val heroMid = financeColors.heroMid
    val heroEnd = financeColors.heroEnd

    val badgeScale = remember { Animatable(0.65f) }
    var contentVisible by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "welcome_pulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        contentVisible = true
        delay(1750L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        heroStart.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.background,
                        heroMid.copy(alpha = 0.16f),
                        heroEnd.copy(alpha = 0.20f)
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            heroStart.copy(alpha = glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.28f),
                        radius = size.minDimension * 0.65f
                    ),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.25f, size.height * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            heroEnd.copy(alpha = glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.80f, size.height * 0.72f),
                        radius = size.minDimension * 0.60f
                    ),
                    radius = size.minDimension * 0.60f,
                    center = Offset(size.width * 0.80f, size.height * 0.72f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            financeColors.debtAmber.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                        radius = size.minDimension * 0.45f
                    ),
                    radius = size.minDimension * 0.45f,
                    center = Offset(size.width * 0.85f, size.height * 0.18f)
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .safeDrawingPadding()
            .testTag("welcome_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        if (wallpaperPath.isNotBlank()) {
            CustomWallpaperBackground(
                wallpaperPath = wallpaperPath,
                wallpaperVersion = wallpaperVersion,
                dimAlpha = wallpaperDimAlpha
            )
        }
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(136.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().scale(ringScale)) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                heroStart.copy(alpha = 0.28f),
                                heroEnd.copy(alpha = 0.28f)
                            )
                        ),
                        radius = size.minDimension / 2f
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(98.dp)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(heroStart, heroMid, heroEnd)
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = stringResource(R.string.app_title_gu),
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 3 }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = financeColors.debtAmberContainer,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = financeColors.debtAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_title_gu),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    Text(
                        text = "${stringResource(R.string.lock_welcome_prefix)} $greetingName",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = NumericFontFamily,
                            fontSize = 32.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("welcome_greeting_text")
                    )

                    Text(
                        text = stringResource(R.string.lock_subtitle_gu),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LinearProgressIndicator(
                        color = primaryColor,
                        trackColor = primaryColor.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .width(120.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun AppLockUnlockScreen(
    greetingName: String,
    isSignedIn: Boolean,
    biometricEnabled: Boolean = true,
    onVerifyPassword: suspend (String) -> Boolean,
    onForgotPasswordReset: suspend () -> Unit,
    onUnlocked: () -> Unit,
    wallpaperPath: String = "",
    wallpaperVersion: Long = 0L,
    wallpaperDimAlpha: Float = 0.62f,
    availableUpdate: RemoteApkInfo? = null,
    onInstallUpdate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val financeColors = LocalFinanceColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val canUseBiometric = remember(context) { BiometricHelper.canAuthenticate(context) }

    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isChecking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    fun triggerBiometric() {
        val activity = BiometricHelper.findFragmentActivity(context) ?: return
        BiometricHelper.promptBiometric(
            activity = activity,
            title = "${context.getString(R.string.lock_welcome_prefix)} $greetingName",
            subtitle = "ફિંગરપ્રિન્ટ અથવા ફેસ લોક વડે ઍપ ખોલો",
            negativeButtonText = "પાસવર્ડ વાપરો",
            onSuccess = {
                errorMessage = null
                onUnlocked()
            },
            onError = { msg, cancelled ->
                if (!cancelled && msg.isNotBlank()) {
                    errorMessage = msg
                }
            }
        )
    }

    LaunchedEffect(biometricEnabled, canUseBiometric) {
        if (biometricEnabled && canUseBiometric) {
            delay(250L)
            triggerBiometric()
        }
    }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds -= 1
            if (cooldownSeconds == 0) {
                errorMessage = null
            }
        }
    }

    fun submitUnlock() {
        if (isChecking || cooldownSeconds > 0) return
        val input = password.trim()
        if (input.isEmpty()) {
            errorMessage = "કૃપા કરીને પાસવર્ડ દાખલ કરો."
            return
        }
        keyboard?.hide()
        scope.launch {
            isChecking = true
            val ok = onVerifyPassword(input)
            isChecking = false
            if (ok) {
                failedAttempts = 0
                errorMessage = null
                password = ""
                onUnlocked()
            } else {
                failedAttempts += 1
                password = ""
                if (failedAttempts >= 5) {
                    failedAttempts = 0
                    cooldownSeconds = 15
                    errorMessage = "ઘણા ખોટા પ્રયાસો! 15 સેકન્ડ પછી ફરી પ્રયાસ કરો."
                } else {
                    val left = 5 - failedAttempts
                    errorMessage = "ખોટો પાસવર્ડ! ફરી પ્રયાસ કરો. ($left પ્રયાસ બાકી)"
                }
            }
        }
    }

    LockScreenBackdrop(
        wallpaperPath = wallpaperPath,
        wallpaperVersion = wallpaperVersion,
        wallpaperDimAlpha = wallpaperDimAlpha,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = primaryColor.copy(alpha = 0.14f),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.lock_title),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.lock_welcome_prefix)} $greetingName",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("lock_unlock_greeting")
                )
                Text(
                    text = "ઍપ ખોલવા માટે તમારો પાસવર્ડ દાખલ કરો",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (errorMessage != null && cooldownSeconds == 0) {
                                errorMessage = null
                            }
                        },
                        label = { Text(stringResource(R.string.lock_enter_password)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("lock_toggle_visibility_btn")
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) {
                                        stringResource(R.string.cd_hide_password)
                                    } else {
                                        stringResource(R.string.cd_show_password)
                                    }
                                )
                            }
                        },
                        singleLine = true,
                        enabled = !isChecking && cooldownSeconds == 0,
                        isError = errorMessage != null,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitUnlock() }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_password_input")
                    )

                    if (errorMessage != null) {
                        Surface(
                            color = financeColors.expenseContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (cooldownSeconds > 0) {
                                    "ઘણા ખોટા પ્રયાસો! $cooldownSeconds સેકન્ડ પછી ફરી પ્રયાસ કરો."
                                } else {
                                    errorMessage.orEmpty()
                                },
                                color = financeColors.expense,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (biometricEnabled && canUseBiometric) {
                        OutlinedButton(
                            onClick = { triggerBiometric() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("lock_biometric_unlock_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = "ફિંગરપ્રિન્ટ / ફેસ લોક",
                                tint = financeColors.heroStart,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ફિંગરપ્રિન્ટ / ફેસ લોક વડે ખોલો",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Button(
                        onClick = { submitUnlock() },
                        enabled = !isChecking && cooldownSeconds == 0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lock_unlock_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("ચકાસણી થઈ રહી છે…")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.lock_unlock),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            if (isSignedIn) {
                TextButton(
                    onClick = { showForgotDialog = true },
                    modifier = Modifier.testTag("lock_forgot_password_btn")
                ) {
                    Text(
                        text = stringResource(R.string.lock_forgot_password),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (availableUpdate != null) {
                Button(
                    onClick = onInstallUpdate,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = financeColors.income,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lock_unlock_update_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.update_download_apk),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                TextButton(
                    onClick = { showUpdateDialog = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("lock_unlock_update_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.update_check_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showUpdateDialog) {
        AppUpdateDialog(onDismiss = { showUpdateDialog = false })
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("પાસવર્ડ રીસેટ કરવો છે?") },
            text = {
                Text(
                    "સુરક્ષા માટે, લોક પાસવર્ડ રીસેટ કરવાથી તમારું Google એકાઉન્ટ સાઇન આઉટ થશે. ફરીથી Google વડે સાઇન ઇન કરીને તમે નવો પાસવર્ડ સેટ કરી શકો છો. તમારો બધો હિસાબ સુરક્ષિત રહેશે."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        scope.launch {
                            onForgotPasswordReset()
                        }
                    },
                    modifier = Modifier.testTag("lock_forgot_confirm_btn")
                ) {
                    Text("હા, રીસેટ કરો")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
fun AppLockSetupScreen(
    greetingName: String,
    onSetPassword: suspend (String) -> Unit,
    onSkip: suspend () -> Unit,
    wallpaperPath: String = "",
    wallpaperVersion: Long = 0L,
    wallpaperDimAlpha: Float = 0.62f,
    availableUpdate: RemoteApkInfo? = null,
    onInstallUpdate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val financeColors = LocalFinanceColors.current
    val primaryColor = MaterialTheme.colorScheme.primary

    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    fun submitSetup() {
        if (isSaving) return
        val first = newPassword.trim()
        val second = confirmPassword.trim()
        when {
            first.length < AppLockManager.MIN_PASSWORD_LENGTH -> {
                errorMessage = "પાસવર્ડ ઓછામાં ઓછા ${AppLockManager.MIN_PASSWORD_LENGTH} અક્ષર કે અંકનો રાખો."
            }
            first != second -> {
                errorMessage = "બંને પાસવર્ડ સરખા નથી. ફરીથી તપાસો."
            }
            else -> {
                keyboard?.hide()
                scope.launch {
                    isSaving = true
                    onSetPassword(first)
                    isSaving = false
                }
            }
        }
    }

    LockScreenBackdrop(
        wallpaperPath = wallpaperPath,
        wallpaperVersion = wallpaperVersion,
        wallpaperDimAlpha = wallpaperDimAlpha,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = primaryColor,
                shadowElevation = 6.dp,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = stringResource(R.string.lock_set_password),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.lock_welcome_prefix)} $greetingName",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "ઍપ ખોલતી વખતે સુરક્ષા માટે તમારો પાસવર્ડ સેટ કરો",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.lock_new_password)) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showPasswords = !showPasswords },
                                modifier = Modifier.testTag("lock_setup_toggle_visibility_btn")
                            ) {
                                Icon(
                                    imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPasswords) {
                                        stringResource(R.string.cd_hide_password)
                                    } else {
                                        stringResource(R.string.cd_show_password)
                                    }
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_setup_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.lock_confirm_password)) },
                        leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitSetup() }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_setup_confirm_input")
                    )

                    if (errorMessage != null) {
                        Surface(
                            color = financeColors.expenseContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = financeColors.expense,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { submitSetup() },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lock_setup_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.lock_set_password),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            scope.launch { onSkip() }
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("lock_setup_skip_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.lock_skip),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (availableUpdate != null) {
                Button(
                    onClick = onInstallUpdate,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = financeColors.income,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lock_setup_update_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = stringResource(R.string.update_title),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.update_download_apk),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { showUpdateDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lock_setup_update_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = stringResource(R.string.update_title),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.update_check_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showUpdateDialog) {
        AppUpdateDialog(onDismiss = { showUpdateDialog = false })
    }
}

@Composable
private fun LockScreenBackdrop(
    wallpaperPath: String = "",
    wallpaperVersion: Long = 0L,
    wallpaperDimAlpha: Float = 0.62f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        financeColors.heroStart.copy(alpha = 0.18f),
                        MaterialTheme.colorScheme.background,
                        financeColors.heroMid.copy(alpha = 0.12f),
                        financeColors.heroEnd.copy(alpha = 0.16f)
                    )
                )
            )
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        if (wallpaperPath.isNotBlank()) {
            CustomWallpaperBackground(
                wallpaperPath = wallpaperPath,
                wallpaperVersion = wallpaperVersion,
                dimAlpha = wallpaperDimAlpha
            )
        }
        content()
    }
}
