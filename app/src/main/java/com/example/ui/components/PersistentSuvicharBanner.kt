package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SuvicharSerifFontFamily
import com.example.util.DailyThought

/**
 * Compact, expressive Gujarati suvichar strip pinned at the top across all
 * secondary screens so an inspiring full quote is always visible anywhere in the app.
 */
@Composable
fun PersistentSuvicharBanner(
    thought: DailyThought,
    progressText: String = "",
    onNextThought: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customBg = LocalFinanceColors.current.suvicharCustomBg
    val isLightBg = customBg != null &&
        (0.2126f * customBg.red + 0.7152f * customBg.green + 0.0722f * customBg.blue) > 0.55f
    val accentColor = if (isLightBg) Color(0xFFB45309) else Color(0xFFFDE68A)
    val quoteColor = if (isLightBg) Color(0xFF0F172A) else Color.White
    val bgBrush = if (customBg != null) {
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(bgBrush)
                .clickable { onNextThought() }
                .testTag("persistent_suvichar_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.2f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "આજનો સુવિચાર",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )

                    AnimatedContent(
                        targetState = thought,
                        transitionSpec = {
                            (fadeIn() togetherWith fadeOut()) using SizeTransform(clip = false)
                        },
                        label = "persistent_suvichar_anim"
                    ) { current ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "“${current.text}”",
                                fontFamily = SuvicharSerifFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = quoteColor,
                                softWrap = true
                            )
                            if (current.author.isNotBlank()) {
                                Text(
                                    text = "— ${current.author}",
                                    fontFamily = SuvicharSerifFontFamily,
                                    fontSize = 11.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = accentColor.copy(alpha = 0.9f),
                                    softWrap = true
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onNextThought,
                    modifier = Modifier.testTag("persistent_suvichar_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "નવો સુવિચાર",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
