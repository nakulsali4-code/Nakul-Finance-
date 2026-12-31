package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomSectionColors
import com.example.util.WallpaperModalBottomSheet
import kotlinx.coroutines.launch

enum class CustomizableColorSection(
    val titleGu: String,
    val subtitleGu: String,
    val swatches: List<Long>
) {
    APP_BACKGROUND(
        titleGu = "આખી ઍપનું બેકગ્રાઉન્ડ",
        subtitleGu = "હોમ અને બધા પેજની પાછળનો મુખ્ય રંગ",
        swatches = listOf(
            0xFFFFFFFFL, 0xFFF8FAFFL, 0xFFF0FDF4L, 0xFFFFFBEBL, 0xFFFFF1F2L, 0xFFF5F3FFL,
            0xFFECFEFFL, 0xFFF1F5F9L, 0xFF1E293BL, 0xFF111827L, 0xFF0F172AL, 0xFF17153BL
        )
    ),
    REPORTS_BACKGROUND(
        titleGu = "રિપોર્ટ બેકગ્રાઉન્ડ",
        subtitleGu = "રિપોર્ટ વિભાગ માટે લાઇટ અથવા મનપસંદ રંગ",
        swatches = listOf(
            0xFFFFFFFFL, 0xFFF4F7FFL, 0xFFEEF2FFL, 0xFFF0FDFAL, 0xFFF0FDF4L, 0xFFFFFBF0L,
            0xFFFFF1F2L, 0xFFF3E8FFL, 0xFFE2E8F0L, 0xFF1E293BL, 0xFF162033L, 0xFF0F172AL
        )
    ),
    CARD_SURFACE(
        titleGu = "કાર્ડ / બોક્સનો રંગ",
        subtitleGu = "હિસાબ, ટાસ્ક અને રિપોર્ટના કાર્ડનો રંગ",
        swatches = listOf(
            0xFFFFFFFFL, 0xFFF8FAFFL, 0xFFFDF2F8L, 0xFFF0FDF4L, 0xFFFEFCE8L, 0xFFEFF6FFL,
            0xFFF5F3FFL, 0xFFECEFF4L, 0xFF1F2937L, 0xFF1E1B4BL, 0xFF172554L, 0xFF134E4AL
        )
    ),
    PRIMARY_ACCENT(
        titleGu = "બટન અને મુખ્ય રંગ",
        subtitleGu = "બટન, પસંદ કરેલા ટેબ અને આઇકોનનો રંગ",
        swatches = listOf(
            0xFF4F46E5L, 0xFF2563EBL, 0xFF0284C7L, 0xFF0D9488L, 0xFF16A34AL, 0xFFCA8A04L,
            0xFFEA580CL, 0xFFDC2626L, 0xFFDB2777L, 0xFF9333EAL, 0xFF7C3AEDL, 0xFF334155L
        )
    ),
    INCOME_COLOR(
        titleGu = "આવકનો રંગ",
        subtitleGu = "આવકની રકમ અને કાર્ડનો રંગ",
        swatches = listOf(
            0xFF16A34AL, 0xFF15803DL, 0xFF059669L, 0xFF0D9488L, 0xFF22C55EL, 0xFF65A30DL,
            0xFF0284C7L, 0xFF2563EBL, 0xFF4F46E5L, 0xFF0891B2L, 0xFF10B981L, 0xFF14B8A6L
        )
    ),
    EXPENSE_COLOR(
        titleGu = "ખર્ચનો રંગ",
        subtitleGu = "ખર્ચની રકમ અને કાર્ડનો રંગ",
        swatches = listOf(
            0xFFDC2626L, 0xFFE11D48L, 0xFFEA580CL, 0xFFD97706L, 0xFFDB2777L, 0xFFEF4444L,
            0xFFF97316L, 0xFFBE123CL, 0xFF9333EAL, 0xFFB91C1CL, 0xFFEC4899L, 0xFF9F1239L
        )
    ),
    DEBT_COLOR(
        titleGu = "દેવું / લેણું રંગ",
        subtitleGu = "દેવું અને લેણું વિભાગનો રંગ",
        swatches = listOf(
            0xFFD97706L, 0xFFEA580CL, 0xFFB45309L, 0xFFCA8A04L, 0xFF2563EBL, 0xFF0284C7L,
            0xFF7C3AEDL, 0xFFDB2777L, 0xFF0D9488L, 0xFFF59E0BL, 0xFF4F46E5L, 0xFF475569L
        )
    ),
    SUVICHAR_BG(
        titleGu = "સુવિચાર કાર્ડનો રંગ",
        subtitleGu = "હોમ પર દેખાતા સુવિચાર કાર્ડનો બેકગ્રાઉન્ડ રંગ",
        swatches = listOf(
            0xFF1E1B4BL, 0xFF0F766EL, 0xFF1E3A8AL, 0xFF4C1D95L, 0xFF831843L, 0xFF7C2D12L,
            0xFF14532DL, 0xFF334155L, 0xFFFEF3C7L, 0xFFE0F2FEL, 0xFFFCE7F3L, 0xFFDCFCE7L
        )
    );

    fun currentValue(colors: CustomSectionColors): Long = when (this) {
        APP_BACKGROUND -> colors.appBackground
        REPORTS_BACKGROUND -> colors.reportsBackground
        CARD_SURFACE -> colors.cardSurface
        PRIMARY_ACCENT -> colors.primaryAccent
        INCOME_COLOR -> colors.incomeColor
        EXPENSE_COLOR -> colors.expenseColor
        DEBT_COLOR -> colors.debtColor
        SUVICHAR_BG -> colors.suvicharBg
    }

    fun applyValue(colors: CustomSectionColors, hex: Long): CustomSectionColors = when (this) {
        APP_BACKGROUND -> colors.copy(appBackground = hex)
        REPORTS_BACKGROUND -> colors.copy(reportsBackground = hex)
        CARD_SURFACE -> colors.copy(cardSurface = hex)
        PRIMARY_ACCENT -> colors.copy(primaryAccent = hex)
        INCOME_COLOR -> colors.copy(incomeColor = hex)
        EXPENSE_COLOR -> colors.copy(expenseColor = hex)
        DEBT_COLOR -> colors.copy(debtColor = hex)
        SUVICHAR_BG -> colors.copy(suvicharBg = hex)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionColorsSheet(
    customColors: CustomSectionColors,
    onUpdateColors: suspend (CustomSectionColors) -> Unit,
    onResetColors: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    WallpaperModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("section_colors_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "બંધ કરો")
                }
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "વિભાગ મુજબ રંગ પસંદ કરો",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { scope.launch { onResetColors() } },
                    enabled = customColors.hasAnyCustomColor,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("section_colors_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("મૂળ રંગ", maxLines = 1)
                }
            }

            HorizontalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "તમને ગમે તે રંગ પર ટેપ કરો — આખી ઍપમાં તરત જ બદલાઈ જશે.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                CustomizableColorSection.entries.forEach { section ->
                    val selectedHex = section.currentValue(customColors)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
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
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selectedHex != 0L) Color(selectedHex)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        )
                                        .border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                            CircleShape
                                        )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = section.titleGu,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = section.subtitleGu,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selectedHex != 0L) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                onUpdateColors(section.applyValue(customColors, 0L))
                                            }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("મૂળ", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                section.swatches.forEach { hex ->
                                    val isSelected = selectedHex == hex
                                    val swatchColor = Color(hex)
                                    val checkTint = if (swatchColor.luminance() > 0.55f) {
                                        Color(0xFF0F172A)
                                    } else {
                                        Color.White
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                scope.launch {
                                                    onUpdateColors(section.applyValue(customColors, hex))
                                                }
                                            }
                                            .testTag("color_swatch_${section.name.lowercase()}_${hex.toString(16)}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(if (isSelected) 40.dp else 36.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = if (isSelected) 3.dp else 1.2.dp,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                    },
                                                    shape = CircleShape
                                                )
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "પસંદ કરેલ રંગ",
                                                    tint = checkTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
