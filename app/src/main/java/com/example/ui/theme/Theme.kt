package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val cardBorder: Color,
)

private val LightSemanticColors = SemanticColors(
    income = Emerald500,
    incomeContainer = Emerald100,
    expense = ExpenseRed,
    expenseContainer = ExpenseRedContainer,
    pending = PendingOrange,
    pendingContainer = PendingOrangeContainer,
    info = InfoBlue,
    infoContainer = InfoBlueContainer,
    heroStart = Navy900,
    heroEnd = Navy700,
    onHero = Color.White,
    onHeroMuted = Color(0xFFB8C7E0),
    cardBorder = LightOutlineVariant,
)

private val DarkSemanticColors = SemanticColors(
    income = Emerald400,
    incomeContainer = IncomeGreenContainerDark,
    expense = ExpenseRedDark,
    expenseContainer = ExpenseRedContainerDark,
    pending = PendingOrangeDark,
    pendingContainer = PendingOrangeContainerDark,
    info = InfoBlueDark,
    infoContainer = InfoBlueContainerDark,
    heroStart = Color(0xFF102344),
    heroEnd = Color(0xFF0A4A3E),
    onHero = Color(0xFFF8FAFC),
    onHeroMuted = Color(0xFF9EB4D4),
    cardBorder = DarkOutlineVariant,
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColors = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Emerald500,
    onSecondary = Color.White,
    secondaryContainer = Emerald100,
    onSecondaryContainer = Emerald700,
    tertiary = InfoBlue,
    onTertiary = Color.White,
    tertiaryContainer = InfoBlueContainer,
    onTertiaryContainer = Navy900,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ExpenseRed,
    onError = Color.White,
    errorContainer = ExpenseRedContainer,
    onErrorContainer = ExpenseRed,
)

private val DarkColors = darkColorScheme(
    primary = Emerald400,
    onPrimary = Navy950,
    primaryContainer = Navy700,
    onPrimaryContainer = DarkTextPrimary,
    secondary = Emerald400,
    onSecondary = Navy950,
    secondaryContainer = IncomeGreenContainerDark,
    onSecondaryContainer = Emerald400,
    tertiary = InfoBlueDark,
    onTertiary = Navy950,
    tertiaryContainer = InfoBlueContainerDark,
    onTertiaryContainer = InfoBlueDark,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ExpenseRedDark,
    onError = Navy950,
    errorContainer = ExpenseRedContainerDark,
    onErrorContainer = ExpenseRedDark,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SiteLedgerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object SiteLedgerColors {
    val semantic: SemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSemanticColors.current
}
