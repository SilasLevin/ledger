package com.workbuddy.ledger.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workbuddy.ledger.core.datastore.ThemeMode

val Jade = Color(0xFF345C51)
val JadeLight = Color(0xFF527A6C)
val Gold = Color(0xFFD9A441)
val IncomeGreen = Color(0xFF2E8B70)
val ExpenseRed = Color(0xFFD95F59)
val WarningAmber = Color(0xFFD69A2D)
val DangerRed = Color(0xFFC94545)

private val LightColors = lightColorScheme(
    primary = Jade,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9E2),
    onPrimaryContainer = Color(0xFF18382F),
    secondary = JadeLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EEE8),
    onSecondaryContainer = Color(0xFF213A32),
    tertiary = Gold,
    onTertiary = Color(0xFF302400),
    background = Color(0xFFF5F7F4),
    onBackground = Color(0xFF17201C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17201C),
    surfaceVariant = Color(0xFFEDF1ED),
    onSurfaceVariant = Color(0xFF66736D),
    outline = Color(0xFFD8E0DA),
    error = DangerRed,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CC7B7),
    onPrimary = Color(0xFF12352C),
    primaryContainer = Color(0xFF294C41),
    onPrimaryContainer = Color(0xFFD6E9E0),
    secondary = Color(0xFFAACBBB),
    onSecondary = Color(0xFF17352B),
    secondaryContainer = Color(0xFF263B33),
    onSecondaryContainer = Color(0xFFD7E7DE),
    tertiary = Color(0xFFE7BD68),
    onTertiary = Color(0xFF3F2E00),
    background = Color(0xFF101714),
    onBackground = Color(0xFFE7EEE9),
    surface = Color(0xFF19221E),
    onSurface = Color(0xFFE7EEE9),
    surfaceVariant = Color(0xFF222E28),
    onSurfaceVariant = Color(0xFFA8B6AE),
    outline = Color(0xFF3B4A42),
    error = Color(0xFFFFB4AB),
)

private val LedgerTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

private val LedgerShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = LedgerTypography,
        shapes = LedgerShapes,
        content = content,
    )
}
