package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.LocalFinanceColors
import com.example.util.AppUpdateCheckState
import com.example.util.AppUpdateHelper

@Composable
fun AppUpdateDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val financeColors = LocalFinanceColors.current
    var state by remember { mutableStateOf<AppUpdateCheckState>(AppUpdateCheckState.Checking) }

    LaunchedEffect(Unit) {
        state = AppUpdateCheckState.Checking
        state = AppUpdateHelper.checkForUpdate(context)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            val iconTint = when (state) {
                is AppUpdateCheckState.UpdateAvailable -> financeColors.income
                is AppUpdateCheckState.UpToDate -> MaterialTheme.colorScheme.primary
                else -> financeColors.heroStart
            }
            val iconVector = when (state) {
                is AppUpdateCheckState.UpToDate -> Icons.Filled.CheckCircle
                is AppUpdateCheckState.UpdateAvailable -> Icons.Filled.CloudDownload
                is AppUpdateCheckState.Fallback -> Icons.Filled.Info
                else -> Icons.Filled.SystemUpdate
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = when (state) {
                    is AppUpdateCheckState.Checking -> "અપડેટ તપાસાઈ રહ્યું છે…"
                    is AppUpdateCheckState.UpdateAvailable -> stringResource(R.string.update_available_title)
                    is AppUpdateCheckState.UpToDate -> stringResource(R.string.update_up_to_date_title)
                    is AppUpdateCheckState.Fallback -> stringResource(R.string.update_title)
                    AppUpdateCheckState.Idle -> stringResource(R.string.update_title)
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (val current = state) {
                    AppUpdateCheckState.Idle,
                    AppUpdateCheckState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "GitHub પરથી નવીનતમ APK ચકાસાઈ રહી છે…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is AppUpdateCheckState.UpdateAvailable -> {
                        Surface(
                            color = financeColors.incomeContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "નવી APK તૈયાર છે${if (current.remote.sizeMb.isNotBlank()) " (${current.remote.sizeMb})" else ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = financeColors.income
                                )
                                Text(
                                    text = "GitHub અપલોડ: ${current.remote.updatedAtFormatted}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ફોનમાં ઇન્સ્ટોલ: ${current.installedAtFormatted}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "નીચેના બટન પર ક્લિક કરી APK ડાઉનલોડ કરીને Install કરો. તમારો બધો હિસાબ અને ડેટા Google એકાઉન્ટમાં 100% સુરક્ષિત રહેશે.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    is AppUpdateCheckState.UpToDate -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "તમારા ફોનમાં નવીનતમ APK ઇન્સ્ટોલ છે (v${BuildConfig.VERSION_NAME})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "GitHub અપલોડ: ${current.remote.updatedAtFormatted}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "ફોનમાં ઇન્સ્ટોલ: ${current.installedAtFormatted}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "જો તમારે ફરીથી તાજી APK ડાઉનલોડ કરવી હોય, તો નીચેના બટનથી સીધી મેળવી શકો છો.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    is AppUpdateCheckState.Fallback -> {
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "હાલનું વર્ઝન: v${BuildConfig.VERSION_NAME} • ઇન્સ્ટોલ: ${current.installedAtFormatted}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "નોંધ: અપડેટ Install કરવાથી તમારો Google એકાઉન્ટ ડેટા સુરક્ષિત રહે છે.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state !is AppUpdateCheckState.Checking && state !is AppUpdateCheckState.Idle) {
                    val downloadUrl = when (val current = state) {
                        is AppUpdateCheckState.UpdateAvailable -> current.remote.downloadUrl
                        is AppUpdateCheckState.UpToDate -> current.remote.downloadUrl
                        else -> AppUpdateHelper.LATEST_APK_URL
                    }
                    val pageUrl = when (val current = state) {
                        is AppUpdateCheckState.UpdateAvailable -> current.remote.htmlUrl
                        is AppUpdateCheckState.UpToDate -> current.remote.htmlUrl
                        else -> AppUpdateHelper.RELEASES_PAGE_URL
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = {
                            AppUpdateHelper.openDownloadUrl(context, downloadUrl)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("update_dialog_download_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.update_download_apk))
                    }

                    if (state !is AppUpdateCheckState.UpdateAvailable) {
                        OutlinedButton(
                            onClick = {
                                AppUpdateHelper.openDownloadUrl(context, pageUrl)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_dialog_open_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.update_open_github))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_dialog_close_btn")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
