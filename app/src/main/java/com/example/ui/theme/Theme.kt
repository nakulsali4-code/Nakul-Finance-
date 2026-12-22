package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class FinanceColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val balancePink: Color,
    val balancePinkContainer: Color,
    val savingsTeal: Color,
    val savingsTealContainer: Color,
    val debtAmber: Color,
    val debtAmberContainer: Color,
    val creditBlue: Color,
    val creditBlueContainer: Color
)

private val LightFinanceColors = FinanceColors(
    income = IncomeGreen,
    incomeContainer = IncomeGreenContainerLight,
    expense = ExpenseRed,
    expenseContainer = ExpenseRedContainerLight,
    balancePink = BalancePink,
    balancePinkContainer = BalancePinkContainerLight,
    savingsTeal = SavingsTeal,
    savingsTealContainer = SavingsTealContainerLight,
    debtAmber = DebtAmber,
    debtAmberContainer = DebtAmberContainerLight,
    creditBlue = CreditBlue,
    creditBlueContainer = CreditBlueContainerLight
)

private val DarkFinanceColors = FinanceColors(
    income = IncomeGreenBright,
    incomeContainer = IncomeGreenContainerDark,
    expense = ExpenseRedBright,
    expenseContainer = ExpenseRedContainerDark,
    balancePink = BalancePinkBright,
    balancePinkContainer = BalancePinkContainerDark,
    savingsTeal = SavingsTealBright,
    savingsTealContainer = SavingsTealContainerDark,
    debtAmber = DebtAmberBright,
    debtAmberContainer = DebtAmberContainerDark,
    creditBlue = CreditBlueBright,
    creditBlueContainer = CreditBlueContainerDark
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = TealSecondaryContainer,
    onSecondary = TealOnSecondaryContainer,
    tertiary = GoldTertiaryContainer,
    onTertiary = GoldOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = TealOnSecondary,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = TealOnSecondaryContainer,
    tertiary = GoldTertiary,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = GoldTertiaryContainer,
    onTertiaryContainer = GoldOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PersonalFinanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
