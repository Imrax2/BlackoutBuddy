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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import com.mega.blackoutbuddy.R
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

/** Words: Plus Jakarta Sans. */
val Jakarta = FontFamily(
    Font(R.font.jakarta_400, FontWeight.Normal),
    Font(R.font.jakarta_500, FontWeight.Medium),
    Font(R.font.jakarta_600, FontWeight.SemiBold),
    Font(R.font.jakarta_700, FontWeight.Bold),
    Font(R.font.jakarta_800, FontWeight.ExtraBold),
)

/** Numbers, times, distances, IDs, evidence: JetBrains Mono. */
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_400, FontWeight.Normal),
    Font(R.font.jetbrains_mono_500, FontWeight.Medium),
    Font(R.font.jetbrains_mono_700, FontWeight.Bold),
)

private fun words(size: Int, weight: FontWeight, lineHeight: Float, tracking: Float = 0f) = TextStyle(
    fontFamily = Jakarta,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = (size * lineHeight).sp,
    letterSpacing = tracking.em,
    color = BB.text,
)

/**
 * DESIGN_v2 scale. display 28-30/800 (-2%), title 19-21/700, body 17, secondary 15,
 * label 13/600, never below 12.
 */
private val Type = Typography(
    displayLarge = words(30, FontWeight.ExtraBold, 1.1f, -0.02f),
    displayMedium = words(28, FontWeight.ExtraBold, 1.1f, -0.02f),
    displaySmall = words(26, FontWeight.ExtraBold, 1.1f, -0.02f),
    headlineLarge = words(30, FontWeight.ExtraBold, 1.1f, -0.02f),
    headlineMedium = words(28, FontWeight.ExtraBold, 1.12f, -0.02f),
    headlineSmall = words(26, FontWeight.ExtraBold, 1.15f, -0.02f),
    titleLarge = words(21, FontWeight.Bold, 1.25f),
    titleMedium = words(19, FontWeight.Bold, 1.25f),
    titleSmall = words(17, FontWeight.Bold, 1.3f),
    bodyLarge = words(17, FontWeight.Normal, 1.45f),
    bodyMedium = words(17, FontWeight.Normal, 1.45f),
    bodySmall = words(15, FontWeight.Normal, 1.4f),
    labelLarge = words(16, FontWeight.Bold, 1.25f),
    labelMedium = words(13, FontWeight.SemiBold, 1.3f),
    labelSmall = words(12, FontWeight.SemiBold, 1.3f),
)

/** Mono text for numbers. Use these, never a sans for figures. */
object MonoStyle {
    fun of(size: Int, weight: FontWeight = FontWeight.Medium, color: Color = BB.text) = TextStyle(
        fontFamily = JetBrainsMono,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = (size * 1.3f).sp,
        color = color,
    )
    /** 112sp hero number. */
    val hero = TextStyle(fontFamily = JetBrainsMono, fontSize = 112.sp, fontWeight = FontWeight.Bold, lineHeight = 112.sp)
    /** 30sp stat tile number. */
    val stat = of(30, FontWeight.Bold)
    /** 13sp meta: ages, times, distances. */
    val meta = of(13, FontWeight.Medium, BB.textDim)
    /** 12sp evidence chip text. */
    val chip = of(12, FontWeight.Normal)
}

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
        ProvideTextScale {
            MaterialTheme(colorScheme = Colors, typography = Type, shapes = AppShapes, content = content)
        }
    }
}
