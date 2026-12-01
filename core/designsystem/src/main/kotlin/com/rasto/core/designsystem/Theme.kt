package com.rasto.core.designsystem

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object RastoColors {
    val Background = Color(0xFF0A0B14)
    val Surface = Color(0xFF141627)
    val SurfaceHigh = Color(0xFF1D2036)
    val Outline = Color(0xFF2A2E4A)
    val Primary = Color(0xFF7C5CFF)
    val PrimaryDeep = Color(0xFF5B3DF0)
    val Accent = Color(0xFF22D3EE)
    val Hot = Color(0xFFFF4D8D)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFF87171)
    val TextPrimary = Color(0xFFF4F5FF)
    val TextSecondary = Color(0xFF9EA3C7)
    val Online = Color(0xFF22C55E)

    val BrandGradient = Brush.linearGradient(listOf(Primary, Hot))
    val CoolGradient = Brush.linearGradient(listOf(PrimaryDeep, Accent))
}

private val scheme = darkColorScheme(
    primary = RastoColors.Primary,
    onPrimary = Color.White,
    secondary = RastoColors.Accent,
    onSecondary = Color(0xFF00222A),
    tertiary = RastoColors.Hot,
    background = RastoColors.Background,
    onBackground = RastoColors.TextPrimary,
    surface = RastoColors.Surface,
    onSurface = RastoColors.TextPrimary,
    surfaceVariant = RastoColors.SurfaceHigh,
    onSurfaceVariant = RastoColors.TextSecondary,
    surfaceContainer = RastoColors.Surface,
    surfaceContainerHigh = RastoColors.SurfaceHigh,
    outline = RastoColors.Outline,
    error = RastoColors.Error,
)

private val typography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

private val shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun RastoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes) {
        // Renk verilmeyen tüm yazılar koyu zeminde açık renkte görünsün (varsayılan siyahtı).
        CompositionLocalProvider(LocalContentColor provides RastoColors.TextPrimary, content = content)
    }
}
