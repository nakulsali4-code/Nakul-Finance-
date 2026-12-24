package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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
import com.example.data.AppColorPalette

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
    val creditBlueContainer: Color,
    val accentPurple: Color,
    val accentPurpleContainer: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color
)

private fun buildFinanceColors(darkTheme: Boolean, palette: AppColorPalette): FinanceColors {
    val (heroStart, heroMid, heroEnd) = when (palette) {
        AppColorPalette.VIBRANT -> Triple(BalancePink, AccentPurple, IndigoPrimary)
        AppColorPalette.OCEAN -> Triple(OceanPrimary, IndigoPrimary, SavingsTeal)
        AppColorPalette.SUNSET -> Triple(SunsetPrimary, CoralTertiary, DebtAmber)
        AppColorPalette.EMERALD -> Triple(BalancePink, EmeraldPrimary, SavingsTeal)
    }
    return if (darkTheme) {
        FinanceColors(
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
            creditBlueContainer = CreditBlueContainerDark,
            accentPurple = AccentPurpleBright,
            accentPurpleContainer = AccentPurpleContainerDark,
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd
        )
    } else {
        FinanceColors(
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
            creditBlueContainer = CreditBlueContainerLight,
            accentPurple = AccentPurple,
            accentPurpleContainer = AccentPurpleContainerLight,
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd
        )
    }
}

private fun buildColorScheme(darkTheme: Boolean, palette: AppColorPalette): ColorScheme {
    return when (palette) {
        AppColorPalette.VIBRANT -> if (darkTheme) {
            darkColorScheme(
                primary = IndigoPrimaryBright,
                onPrimary = Color(0xFF17144D),
                primaryContainer = IndigoContainerDark,
                onPrimaryContainer = IndigoContainerLight,
                secondary = VioletSecondaryBright,
                onSecondary = Color(0xFF211047),
                secondaryContainer = VioletContainerDark,
                onSecondaryContainer = VioletContainerLight,
                tertiary = BalancePinkBright,
                onTertiary = Color(0xFF470B2A),
                tertiaryContainer = BalancePinkContainerDark,
                onTertiaryContainer = BalancePinkContainerLight,
                background = DarkBackgroundVibrant,
                onBackground = DarkOnBackground,
                surface = DarkSurfaceVibrant,
                onSurface = DarkOnSurface,
                surfaceVariant = DarkSurfaceVariantVibrant,
                onSurfaceVariant = DarkOnSurfaceVariant,
                outline = DarkOutlineVibrant
            )
        } else {
            lightColorScheme(
                primary = IndigoPrimary,
                onPrimary = Color.White,
                primaryContainer = IndigoContainerLight,
                onPrimaryContainer = Color(0xFF1A1464),
                secondary = VioletSecondary,
                onSecondary = Color.White,
                secondaryContainer = VioletContainerLight,
                onSecondaryContainer = Color(0xFF2A1263),
                tertiary = BalancePink,
                onTertiary = Color.White,
                tertiaryContainer = BalancePinkContainerLight,
                onTertiaryContainer = Color(0xFF4D0928),
                background = LightBackgroundVibrant,
                onBackground = LightOnBackground,
                surface = LightSurface,
                onSurface = LightOnSurface,
                surfaceVariant = LightSurfaceVariantVibrant,
                onSurfaceVariant = LightOnSurfaceVariant,
                outline = LightOutlineVibrant
            )
        }

        AppColorPalette.OCEAN -> if (darkTheme) {
            darkColorScheme(
                primary = OceanPrimaryBright,
                onPrimary = Color(0xFF00314D),
                primaryContainer = OceanContainerDark,
                onPrimaryContainer = OceanContainerLight,
                secondary = SavingsTealBright,
                onSecondary = Color(0xFF003833),
                secondaryContainer = SavingsTealContainerDark,
                onSecondaryContainer = SavingsTealContainerLight,
                tertiary = DebtAmberBright,
                onTertiary = Color(0xFF422100),
                tertiaryContainer = DebtAmberContainerDark,
                onTertiaryContainer = DebtAmberContainerLight,
                background = DarkBackgroundOcean,
                onBackground = DarkOnBackground,
                surface = DarkSurfaceOcean,
                onSurface = DarkOnSurface,
                surfaceVariant = DarkSurfaceVariantOcean,
                onSurfaceVariant = DarkOnSurfaceVariant,
                outline = Color(0xFF2B4663)
            )
        } else {
            lightColorScheme(
                primary = OceanPrimary,
                onPrimary = Color.White,
                primaryContainer = OceanContainerLight,
                onPrimaryContainer = Color(0xFF052E4A),
                secondary = SavingsTeal,
                onSecondary = Color.White,
                secondaryContainer = SavingsTealContainerLight,
                onSecondaryContainer = Color(0xFF06322E),
                tertiary = DebtAmber,
                onTertiary = Color.White,
                tertiaryContainer = DebtAmberContainerLight,
                onTertiaryContainer = Color(0xFF3E1C00),
                background = LightBackgroundOcean,
                onBackground = LightOnBackground,
                surface = LightSurface,
                onSurface = LightOnSurface,
                surfaceVariant = LightSurfaceVariantOcean,
                onSurfaceVariant = LightOnSurfaceVariant,
                outline = Color(0xFFC5DAF0)
            )
        }

        AppColorPalette.SUNSET -> if (darkTheme) {
            darkColorScheme(
                primary = SunsetPrimaryBright,
                onPrimary = Color(0xFF4D0B1D),
                primaryContainer = SunsetContainerDark,
                onPrimaryContainer = SunsetContainerLight,
                secondary = CoralTertiaryBright,
                onSecondary = Color(0xFF4D1E00),
                secondaryContainer = CoralContainerDark,
                onSecondaryContainer = CoralContainerLight,
                tertiary = VioletSecondaryBright,
                onTertiary = Color(0xFF211047),
                tertiaryContainer = VioletContainerDark,
                onTertiaryContainer = VioletContainerLight,
                background = DarkBackgroundSunset,
                onBackground = DarkOnBackground,
                surface = DarkSurfaceSunset,
                onSurface = DarkOnSurface,
                surfaceVariant = DarkSurfaceVariantSunset,
                onSurfaceVariant = DarkOnSurfaceVariant,
                outline = Color(0xFF53333E)
            )
        } else {
            lightColorScheme(
                primary = SunsetPrimary,
                onPrimary = Color.White,
                primaryContainer = SunsetContainerLight,
                onPrimaryContainer = Color(0xFF4D0619),
                secondary = CoralTertiary,
                onSecondary = Color.White,
                secondaryContainer = CoralContainerLight,
                onSecondaryContainer = Color(0xFF4D1C00),
                tertiary = VioletSecondary,
                onTertiary = Color.White,
                tertiaryContainer = VioletContainerLight,
                onTertiaryContainer = Color(0xFF281160),
                background = LightBackgroundSunset,
                onBackground = LightOnBackground,
                surface = LightSurface,
                onSurface = LightOnSurface,
                surfaceVariant = LightSurfaceVariantSunset,
                onSurfaceVariant = LightOnSurfaceVariant,
                outline = Color(0xFFEFD2CB)
            )
        }

        AppColorPalette.EMERALD -> if (darkTheme) {
            darkColorScheme(
                primary = DarkPrimaryEmerald,
                onPrimary = DarkOnPrimaryEmerald,
                primaryContainer = DarkPrimaryContainerEmerald,
                onPrimaryContainer = EmeraldPrimaryContainer,
                secondary = TealSecondaryContainer,
                onSecondary = TealOnSecondaryContainer,
                tertiary = GoldTertiaryContainer,
                onTertiary = GoldOnTertiaryContainer,
                background = DarkBackgroundEmerald,
                onBackground = DarkOnBackground,
                surface = DarkSurfaceEmerald,
                onSurface = DarkOnSurface,
                surfaceVariant = DarkSurfaceVariantEmerald,
                onSurfaceVariant = DarkOnSurfaceVariant,
                outline = DarkOutlineEmerald
            )
        } else {
            lightColorScheme(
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
                background = LightBackgroundEmerald,
                onBackground = LightOnBackground,
                surface = LightSurface,
                onSurface = LightOnSurface,
                surfaceVariant = LightSurfaceVariantEmerald,
                onSurfaceVariant = LightOnSurfaceVariant,
                outline = LightOutlineEmerald
            )
        }
    }
}

val LocalFinanceColors = staticCompositionLocalOf {
    buildFinanceColors(darkTheme = false, palette = AppColorPalette.VIBRANT)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PersonalFinanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorPalette: AppColorPalette = AppColorPalette.VIBRANT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> buildColorScheme(darkTheme = darkTheme, palette = colorPalette)
    }
    val financeColors = buildFinanceColors(darkTheme = darkTheme, palette = colorPalette)

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
