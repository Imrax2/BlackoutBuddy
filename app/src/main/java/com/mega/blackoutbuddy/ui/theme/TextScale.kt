package com.mega.blackoutbuddy.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * The app's own text size on top of the system font scale: 1.0x or 1.15x ("Aa").
 * Saved in SharedPreferences, applied by scaling fontScale in LocalDensity.
 */
class TextScale(private val context: Context) {
    var value by mutableFloatStateOf(read())
        private set

    val isLarge: Boolean get() = value > 1f

    fun toggle() {
        value = if (isLarge) NORMAL else LARGE
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat(KEY, value).apply()
    }

    private fun read(): Float = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY, NORMAL)

    companion object {
        const val NORMAL = 1f
        const val LARGE = 1.15f
        private const val PREFS = "blackoutbuddy"
        private const val KEY = "text_scale"
    }
}

val LocalTextScale = staticCompositionLocalOf<TextScale> { error("TextScale not provided") }

/** Wraps content so every sp grows with the app's own text size. Respects the system scale too. */
@Composable
fun ProvideTextScale(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scale = remember { TextScale(context.applicationContext) }
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalTextScale provides scale,
        LocalDensity provides Density(base.density, base.fontScale * scale.value),
        content = content,
    )
}
