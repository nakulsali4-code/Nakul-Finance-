package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoogleSheetSyncConfig
import com.example.data.GoogleSheetsSyncManager
import com.example.ui.theme.LocalFinanceColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleSheetsSettingsSheet(
    config: GoogleSheetSyncConfig,
    isSyncing: Boolean,
    totalItemsCount: Int,
    onDismiss: () -> Unit,
    onSaveAndTest: (url: String, autoSync: Boolean) -> Unit,
    onSyncAllNow: (url: String) -> Unit,
    onDisconnect: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var urlText by rememberSaveable(config.webhookUrl) { mutableStateOf(config.webhookUrl) }
    var autoSyncEnabled by rememberSaveable(config.autoSyncEnabled) {
        mutableStateOf(config.autoSyncEnabled)
    }
    var showScriptPreview by rememberSaveable { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    WallpaperModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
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
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = null,
                        tint = financeColors.income,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.sheets_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sheets_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_cancel)
                    )
                }
            }

            // Status summary pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (config.isConfigured) {
                    financeColors.incomeContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (config.isConfigured) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = if (config.isConfigured) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                config.isConfigured && config.autoSyncEnabled -> "કનેક્ટેડ • ઓટો-સિંક ચાલુ છે"
                                config.isConfigured -> "કનેક્ટેડ • ઓટો-સિંક બંધ છે"
                                else -> "હજુ Google Sheet કનેક્ટ કરેલી નથી"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (config.isConfigured) {
                                financeColors.income
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (config.pendingCount > 0) {
                            Text(
                                text = "ઓફલાઇન ક્યૂ: ${config.pendingCount} એન્ટ્રી નેટ આવતા જ આપમેળે Sheet માં જશે",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (config.lastSyncStatus.isNotBlank()) {
                            val timeLabel = if (config.lastSyncMillis > 0L) {
                                SimpleDateFormat("dd/MM hh:mm a", Locale.getDefault())
                                    .format(Date(config.lastSyncMillis))
                            } else ""
                            Text(
                                text = if (timeLabel.isNotBlank()) "${config.lastSyncStatus} ($timeLabel)" else config.lastSyncStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Setup Steps Guide
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Google Sheet કનેક્ટ કરવાની ૪ સરળ રીત:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "૧. Google Sheet ખોલો → ઉપર Extensions → Apps Script માં જાઓ.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "૨. નીચેના 'કોડ કોપી કરો' બટનથી કોડ કોપી કરી Apps Script નો જૂનો કોડ હટાવી પેસ્ટ કરો અને Save (💾) કરો.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "૩. Deploy → New deployment → Type: Web app પસંદ કરો, 'Who has access' માં Anyone રાખી Deploy કરો.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "૪. મળેલી Web App લિંક નીચે પેસ્ટ કરી 'સેવ અને ટેસ્ટ કરો' દબાવો.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(
                                    AnnotatedString(GoogleSheetsSyncManager.APPS_SCRIPT_CODE)
                                )
                                copiedNotice = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sheets_copy_script_btn")
                        ) {
                            Icon(
                                imageVector = if (copiedNotice) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (copiedNotice) "કોડ કોપી થયો!" else "સ્ક્રિપ્ટ કોડ કોપી કરો",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        TextButton(
                            onClick = { showScriptPreview = !showScriptPreview },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sheets_toggle_script_btn")
                        ) {
                            Text(if (showScriptPreview) "છુપાવો" else "કોડ જુઓ")
                            Icon(
                                imageVector = if (showScriptPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }
                    }

                    AnimatedVisibility(visible = showScriptPreview) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Text(
                                text = GoogleSheetsSyncManager.APPS_SCRIPT_CODE,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = urlText,
                onValueChange = {
                    urlText = it
                    validationError = null
                },
                label = { Text(stringResource(R.string.sheets_url_label)) },
                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                singleLine = true,
                isError = validationError != null,
                supportingText = if (validationError != null) {
                    { Text(validationError ?: "") }
                } else {
                    { Text("તમારી Google Sheet ના Apps Script Web App ની લિંક") }
                },
                trailingIcon = if (urlText.isNotEmpty()) {
                    {
                        IconButton(onClick = { urlText = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "લિંક સાફ કરો"
                            )
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheets_url_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.sheets_auto_sync),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "આવક, ખર્ચ, ટ્રાન્સફર, દેવું-લેણું અને બચત તરત જ Sheet માં સેવ થશે",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoSyncEnabled,
                    onCheckedChange = { autoSyncEnabled = it },
                    modifier = Modifier.testTag("sheets_auto_sync_switch")
                )
            }

            Button(
                onClick = {
                    val trimmed = urlText.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "પહેલા Google Apps Script લિંક દાખલ કરો."
                    } else if (!trimmed.startsWith("https://")) {
                        validationError = "માન્ય https:// લિંક દાખલ કરો."
                    } else {
                        onSaveAndTest(trimmed, autoSyncEnabled)
                    }
                },
                enabled = !isSyncing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = financeColors.income
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sheets_save_test_btn")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("તપાસ થઈ રહી છે…")
                } else {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("સેવ અને ટેસ્ટ કરો")
                }
            }

            if (urlText.trim().startsWith("https://")) {
                OutlinedButton(
                    onClick = { onSyncAllNow(urlText.trim()) },
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sheets_sync_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudSync,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("બધો જૂનો ડેટા Sheet માં મોકલો ($totalItemsCount)")
                }
            }

            if (config.isConfigured) {
                HorizontalDivider()
                TextButton(
                    onClick = {
                        urlText = ""
                        onDisconnect()
                    },
                    enabled = !isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheets_disconnect_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Google Sheet લિંક હટાવો",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
