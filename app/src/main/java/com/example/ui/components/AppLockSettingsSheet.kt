package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.util.WallpaperModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.BiometricAvailability
import com.example.auth.BiometricHelper
import com.example.data.AppLockConfig
import com.example.data.AppLockManager
import com.example.ui.theme.LocalFinanceColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockSettingsSheet(
    lockConfig: AppLockConfig,
    onDismiss: () -> Unit,
    onVerifyCurrentPassword: suspend (String) -> Boolean,
    onSetOrChangePassword: suspend (String) -> Unit,
    onDisablePassword: suspend () -> Unit,
    onUpdateGreetingName: suspend (String) -> Unit,
    onUpdateBiometricEnabled: suspend (Boolean) -> Unit,
    onLockNow: () -> Unit
) {
    val context = LocalContext.current
    val biometricStatus = remember(context) { BiometricHelper.checkAvailability(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val financeColors = LocalFinanceColors.current

    var greetingInput by remember(lockConfig.greetingName) { mutableStateOf(lockConfig.greetingName) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    WallpaperModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (lockConfig.isLockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = null,
                        tint = if (lockConfig.isLockEnabled) financeColors.income else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.lock_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (lockConfig.isLockEnabled) {
                        financeColors.incomeContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (lockConfig.isLockEnabled) "ચાલુ" else "બંધ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lockConfig.isLockEnabled) {
                            financeColors.income
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            if (lockConfig.isLockEnabled) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onLockNow()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lock_settings_lock_now_btn")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.lock_now))
                }
            }

            // Fingerprint / Face Unlock toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            tint = financeColors.heroStart,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "ફિંગરપ્રિન્ટ / ફેસ લોક",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when (biometricStatus) {
                                    BiometricAvailability.AVAILABLE -> "ફિંગરપ્રિન્ટ કે ફેસથી સીધું ઍપ ખોલો"
                                    BiometricAvailability.NONE_ENROLLED -> "પહેલા ફોનના Settings માં ફિંગરપ્રિન્ટ/ફેસ સેટ કરો"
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
                            scope.launch { onUpdateBiometricEnabled(enabled) }
                        },
                        modifier = Modifier.testTag("lock_settings_biometric_switch")
                    )
                }
            }

            HorizontalDivider()

            // Greeting name customization
            Text(
                text = "ઍપ ખોલતી વખતનું નામ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = greetingInput,
                onValueChange = {
                    greetingInput = it
                    errorMessage = null
                    successMessage = null
                },
                label = { Text(stringResource(R.string.lock_greeting_label)) },
                supportingText = {
                    val previewName = greetingInput.trim().ifBlank { AppLockConfig.DEFAULT_GREETING_NAME }
                    Text("દેખાશે: Welcome $previewName")
                },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lock_settings_greeting_input")
            )
            OutlinedButton(
                onClick = {
                    scope.launch {
                        isWorking = true
                        onUpdateGreetingName(greetingInput)
                        isWorking = false
                        successMessage = "વેલકમ નામ સાચવી લેવામાં આવ્યું છે."
                    }
                },
                enabled = !isWorking,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("lock_settings_save_greeting_btn")
            ) {
                Text("નામ સાચવો")
            }

            HorizontalDivider()

            // Password management
            Text(
                text = if (lockConfig.isLockEnabled) "પાસવર્ડ બદલો અથવા બંધ કરો" else "નવો પાસવર્ડ સેટ કરો",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            if (lockConfig.isLockEnabled) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        errorMessage = null
                        successMessage = null
                    },
                    label = { Text(stringResource(R.string.lock_current_password)) },
                    leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPasswords = !showPasswords }) {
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_settings_current_password_input")
                )
            }

            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    errorMessage = null
                    successMessage = null
                },
                label = { Text(stringResource(R.string.lock_new_password)) },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                trailingIcon = if (!lockConfig.isLockEnabled) {
                    {
                        IconButton(onClick = { showPasswords = !showPasswords }) {
                            Icon(
                                imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPasswords) {
                                    stringResource(R.string.cd_hide_password)
                                } else {
                                    stringResource(R.string.cd_show_password)
                                }
                            )
                        }
                    }
                } else null,
                singleLine = true,
                visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lock_settings_new_password_input")
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    errorMessage = null
                    successMessage = null
                },
                label = { Text(stringResource(R.string.lock_confirm_password)) },
                leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                singleLine = true,
                visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lock_settings_confirm_password_input")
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
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (successMessage != null) {
                Surface(
                    color = financeColors.incomeContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = successMessage.orEmpty(),
                        color = financeColors.income,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val np = newPassword.trim()
                    val cp = confirmPassword.trim()
                    val cur = currentPassword.trim()
                    when {
                        lockConfig.isLockEnabled && cur.isEmpty() -> {
                            errorMessage = "પહેલા હાલનો પાસવર્ડ દાખલ કરો."
                        }
                        np.length < AppLockManager.MIN_PASSWORD_LENGTH -> {
                            errorMessage = "નવો પાસવર્ડ ઓછામાં ઓછા ${AppLockManager.MIN_PASSWORD_LENGTH} અક્ષર/અંકનો રાખો."
                        }
                        np != cp -> {
                            errorMessage = "નવા બંને પાસવર્ડ સરખા નથી."
                        }
                        else -> {
                            scope.launch {
                                isWorking = true
                                errorMessage = null
                                val validCurrent = if (lockConfig.isLockEnabled) {
                                    onVerifyCurrentPassword(cur)
                                } else {
                                    true
                                }
                                if (!validCurrent) {
                                    errorMessage = "હાલનો પાસવર્ડ ખોટો છે."
                                } else {
                                    onSetOrChangePassword(np)
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                    successMessage = "પાસવર્ડ સફળતાપૂર્વક સેટ થઈ ગયો છે."
                                }
                                isWorking = false
                            }
                        }
                    }
                },
                enabled = !isWorking,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lock_settings_save_password_btn")
            ) {
                Text(
                    if (lockConfig.isLockEnabled) {
                        stringResource(R.string.lock_change_password)
                    } else {
                        stringResource(R.string.lock_set_password)
                    }
                )
            }

            if (lockConfig.isLockEnabled) {
                OutlinedButton(
                    onClick = {
                        val cur = currentPassword.trim()
                        if (cur.isEmpty()) {
                            errorMessage = "પાસવર્ડ બંધ કરવા માટે હાલનો પાસવર્ડ દાખલ કરો."
                            return@OutlinedButton
                        }
                        scope.launch {
                            isWorking = true
                            errorMessage = null
                            if (onVerifyCurrentPassword(cur)) {
                                onDisablePassword()
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                                successMessage = "ઍપ લોક બંધ કરી દેવામાં આવ્યું છે."
                            } else {
                                errorMessage = "હાલનો પાસવર્ડ ખોટો છે."
                            }
                            isWorking = false
                        }
                    },
                    enabled = !isWorking,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = financeColors.expense
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lock_settings_disable_btn")
                ) {
                    Text(stringResource(R.string.lock_disable_password))
                }
            }
        }
    }
}
