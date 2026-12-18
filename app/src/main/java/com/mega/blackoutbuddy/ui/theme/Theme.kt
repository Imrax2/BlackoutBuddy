package com.mega.blackoutbuddy.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Colors = darkColorScheme(
    primary = BB.amber,
    onPrimary = Color.Black,
    secondary = BB.amber,
    onSecondary = Color.Black,
    background = BB.bg,
    onBackground = BB.text,
    surface = BB.surface,
    onSurface = BB.text,
    surfaceVariant = BB.surfaceHigh,
    onSurfaceVariant = BB.textDim,
    surfaceContainer = BB.surface,
    surfaceContainerHigh = BB.surfaceHigh,
    surfaceContainerHighest = BB.surfaceHigh,
    outline = BB.line,
    outlineVariant = BB.line,
    error = BB.critical,
)

private val headline = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp, color = BB.text)
private val title = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, color = BB.text)
private val body = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, color = BB.text)
private val label = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, color = BB.text)

private val Type = Typography(
    headlineLarge = headline,
    headlineMedium = headline,
    headlineSmall = headline,
    titleLarge = title,
    titleMedium = title,
    titleSmall = title.copy(fontSize = 15.sp),
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = body.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = label.copy(fontSize = 14.sp),
    labelMedium = label,
    labelSmall = label.copy(fontSize = 11.sp),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12),
    medium = RoundedCornerShape(Radius.card),
    large = RoundedCornerShape(Radius.card),
)

/** True when the system animator scale is 0 ("Remove animations"). */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun BlackoutTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reduced = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(LocalReducedMotion provides reduced) {
        MaterialTheme(colorScheme = Colors, typography = Type, shapes = AppShapes, content = content)
    }
}
