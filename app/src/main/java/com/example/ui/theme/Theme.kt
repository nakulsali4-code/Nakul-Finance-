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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.AppColorPalette
import com.example.data.CustomSectionColors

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
    val heroEnd: Color,
    val reportsBackground: Color = Color(0xFFF3F6FC),
    val suvicharCustomBg: Color? = null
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
            heroEnd = heroEnd,
            reportsBackground = Color(0xFF232C3F)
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
            heroEnd = heroEnd,
            reportsBackground = Color(0xFFF4F7FD)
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

private fun readableOnColor(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF0F172A) else Color(0xFFF8FAFC)

private fun readableVariantOnColor(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF475569) else Color(0xFFCBD5E1)

@Composable
fun PersonalFinanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorPalette: AppColorPalette = AppColorPalette.VIBRANT,
    customColors: CustomSectionColors = CustomSectionColors(),
    appFontScale: Float = 1.0f,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> buildColorScheme(darkTheme = darkTheme, palette = colorPalette)
    }

    val colorScheme = baseColorScheme.let { scheme ->
        var updated = scheme
        if (customColors.appBackground != 0L) {
            val bg = Color(customColors.appBackground)
            updated = updated.copy(
                background = bg,
                onBackground = readableOnColor(bg)
            )
        }
        if (customColors.cardSurface != 0L) {
            val surf = Color(customColors.cardSurface)
            val onSurf = readableOnColor(surf)
            val onSurfVar = readableVariantOnColor(surf)
            updated = updated.copy(
                surface = surf,
                onSurface = onSurf,
                onSurfaceVariant = onSurfVar,
                surfaceVariant = surf.copy(
                    red = (surf.red * 0.92f).coerceIn(0f, 1f),
                    green = (surf.green * 0.92f).coerceIn(0f, 1f),
                    blue = (surf.blue * 0.92f).coerceIn(0f, 1f)
                )
            )
        }
        if (customColors.primaryAccent != 0L) {
            val primary = Color(customColors.primaryAccent)
            updated = updated.copy(
                primary = primary,
                onPrimary = readableOnColor(primary),
                primaryContainer = primary.copy(alpha = if (darkTheme) 0.28f else 0.16f),
                onPrimaryContainer = if (darkTheme) Color.White else primary
            )
        }
        updated
    }

    val baseFinance = buildFinanceColors(darkTheme = darkTheme, palette = colorPalette)
    val financeColors = baseFinance.let { fc ->
        var updated = fc
        if (customColors.reportsBackground != 0L) {
            updated = updated.copy(reportsBackground = Color(customColors.reportsBackground))
        }
        if (customColors.incomeColor != 0L) {
            val c = Color(customColors.incomeColor)
            updated = updated.copy(
                income = c,
                incomeContainer = c.copy(alpha = if (darkTheme) 0.22f else 0.14f)
            )
        }
        if (customColors.expenseColor != 0L) {
            val c = Color(customColors.expenseColor)
            updated = updated.copy(
                expense = c,
                expenseContainer = c.copy(alpha = if (darkTheme) 0.22f else 0.14f)
            )
        }
        if (customColors.debtColor != 0L) {
            val c = Color(customColors.debtColor)
            updated = updated.copy(
                debtAmber = c,
                debtAmberContainer = c.copy(alpha = if (darkTheme) 0.22f else 0.14f)
            )
        }
        if (customColors.suvicharBg != 0L) {
            updated = updated.copy(suvicharCustomBg = Color(customColors.suvicharBg))
        }
        updated
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = (baseDensity.fontScale * appFontScale.coerceIn(0.85f, 1.35f))
    )

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalFinanceColors provides financeColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
