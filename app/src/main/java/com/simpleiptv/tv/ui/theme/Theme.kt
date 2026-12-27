package com.simpleiptv.tv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/**
 * Paleta tonal oscura Material You (M3) — "Cian TV"
 * Pensada para dispositivos Android TV ARMv7 (minSdk 26) con alto contraste (> 4.5:1).
 */
object TvColors {
    val Primary = Color(0xFF7CE8FF)
    val OnPrimary = Color(0xFF00363F)
    val PrimaryContainer = Color(0xFF004E5A)
    val OnPrimaryContainer = Color(0xFFA8F2FF)

    val SecondaryContainer = Color(0xFF334B50)
    val OnSecondaryContainer = Color(0xFFCDE7EE)

    val Background = Color(0xFF0F1417)
    val SurfaceLowest = Color(0xFF0A0E10)
    val SurfaceLow = Color(0xFF171C1F)
    val Surface = Color(0xFF1B2023)
    val SurfaceHigh = Color(0xFF252B2E)
    val SurfaceHighest = Color(0xFF303639)

    val OnSurface = Color(0xFFE0E3E6)
    val OnSurfaceVariant = Color(0xFFBEC8CC)
    val OutlineVariant = Color(0xFF3F484B)

    val Live = Color(0xFFFFB4AB)
    val LiveBg = Color(0xFF690005)
    val Paused = Color(0xFFFFE08A)
    val PausedBg = Color(0xFF544300)
    val Hw = Color(0xFF7EF7C2)
    val HwBg = Color(0xFF00513A)
}

object TvShapes {
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(20.dp)
    val Large = RoundedCornerShape(28.dp)
    val ExtraLarge = RoundedCornerShape(32.dp)
    val Pill = RoundedCornerShape(999.dp)
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val SimpleIptvColorScheme = darkColorScheme(
    primary = TvColors.Primary,
    onPrimary = TvColors.OnPrimary,
    primaryContainer = TvColors.PrimaryContainer,
    onPrimaryContainer = TvColors.OnPrimaryContainer,
    secondary = TvColors.SecondaryContainer,
    onSecondary = TvColors.OnSecondaryContainer,
    background = TvColors.Background,
    onBackground = TvColors.OnSurface,
    surface = TvColors.Surface,
    onSurface = TvColors.OnSurface,
    surfaceVariant = TvColors.SurfaceHigh,
    onSurfaceVariant = TvColors.OnSurfaceVariant,
    error = TvColors.Live,
    onError = TvColors.LiveBg
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SimpleIptvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SimpleIptvColorScheme,
        content = content
    )
}
