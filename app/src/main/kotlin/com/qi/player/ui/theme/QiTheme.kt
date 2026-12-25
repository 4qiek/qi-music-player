package com.qi.player.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 黑白灰基底，强调色由用户自定义。 */
data class QiColors(
    val bg: Color,
    val surface: Color,
    val textMain: Color,
    val textSub: Color,
    val shadowDark: Color,
    val shadowLight: Color,
    val accent: Color,
    val gold: Color,
    val isLight: Boolean,
) {
    val inset: Color get() = if (isLight) Color(0xFFEAEAEA) else Color(0xFF0B0B0B)
    val hairline: Color get() = if (isLight) Color(0xFFE6E6E6) else Color(0xFF2A2A2A)

    companion object {
        fun dark(accent: Color) = QiColors(
            bg = Color(0xFF101010),
            surface = Color(0xFF1B1B1B),
            textMain = Color(0xFFF5F5F5),
            textSub = Color(0xFF999999),
            shadowDark = Color(0xFF080808),
            shadowLight = Color(0xFF242424),
            accent = accent,
            gold = Color(0xFFD8B466),
            isLight = false,
        )

        fun light(accent: Color) = QiColors(
            bg = Color(0xFFF4F4F4),
            surface = Color(0xFFFFFFFF),
            textMain = Color(0xFF181818),
            textSub = Color(0xFF6E6E6E),
            shadowDark = Color(0xFFD8D8D8),
            shadowLight = Color(0xFFFFFFFF),
            accent = accent,
            gold = Color(0xFFA87516),
            isLight = true,
        )
    }
}

object QiType {
    val brand = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = 0.sp)
    val songTitle = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp)
    val artist = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp)
    val lyric = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 28.sp)
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 0.4.sp)
    val monoSmall = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 0.2.sp)
    val sectionLabel = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.8.sp)
    val body = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp)
    val listTitle = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp)
}

private val LocalQiColors = staticCompositionLocalOf { QiColors.dark(Color(0xFF8A919E)) }

object QiTheme {
    val colors: QiColors
        @Composable @ReadOnlyComposable get() = LocalQiColors.current
}

@Composable
fun QiTheme(
    light: Boolean = isSystemInDarkTheme().not(),
    accent: Color = Color(0xFF8A919E),
    content: @Composable () -> Unit,
) {
    val colors = if (light) QiColors.light(accent) else QiColors.dark(accent)
    val scheme = if (light) {
        lightColorScheme(
            primary = accent, background = colors.bg, surface = colors.surface,
            onPrimary = Color.White, onBackground = colors.textMain, onSurface = colors.textMain,
            onSurfaceVariant = colors.textSub, outline = colors.hairline,
        )
    } else {
        darkColorScheme(
            primary = accent, background = colors.bg, surface = colors.surface,
            onPrimary = Color.White, onBackground = colors.textMain, onSurface = colors.textMain,
            onSurfaceVariant = colors.textSub, outline = colors.hairline,
        )
    }
    CompositionLocalProvider(LocalQiColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}
