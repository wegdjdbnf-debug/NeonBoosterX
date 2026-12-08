package com.neonbooster.x.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.neonbooster.x.core.Status
import com.neonbooster.x.domain.ThemeId

val TextPrimary = Color(0xFFEDEBFF)
val TextMuted = Color(0xFF9A98B8)
val OkGreen = Color(0xFF3DFFA0)
val WarnAmber = Color(0xFFFFB020)
val NeutralGray = Color(0xFF7C7A96)
val InkBlack = Color(0xFF05050C)
val SurfaceDark = Color(0xFF0C0C18)

fun statusColor(status: Status): Color = when (status) {
    Status.NORMAL -> OkGreen
    Status.WARNING -> WarnAmber
    Status.UNAVAILABLE -> NeutralGray
}

@Immutable
data class NeonPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val bgTop: Color,
    val bgBottom: Color
)

fun paletteFor(id: ThemeId): NeonPalette = when (id) {
    ThemeId.VIOLET -> NeonPalette(Color(0xFFB14DFF), Color(0xFF22E5FF), Color(0xFF3D5AFE), InkBlack, Color(0xFF140A2A))
    ThemeId.CYAN -> NeonPalette(Color(0xFF22E5FF), Color(0xFFB14DFF), Color(0xFF2979FF), InkBlack, Color(0xFF04161C))
    ThemeId.BLUE -> NeonPalette(Color(0xFF3D8BFF), Color(0xFF22E5FF), Color(0xFFB14DFF), InkBlack, Color(0xFF07112B))
    ThemeId.MAGENTA -> NeonPalette(Color(0xFFFF3DCB), Color(0xFF22E5FF), Color(0xFF8A4DFF), InkBlack, Color(0xFF220A1E))
}

/** animate = animasi berat boleh jalan; lowPower = mode hemat baterai UI (tanpa partikel, glow minimal). */
@Immutable
data class NeonEnv(val palette: NeonPalette, val animate: Boolean, val lowPower: Boolean)

val LocalNeon = compositionLocalOf<NeonEnv> { error("NeonTheme belum dipasang") }

private val baseType = Typography()

// Font sistem dengan bobot/spasi tegas. Untuk Orbitron/Rajdhani: taruh .ttf di res/font lalu
// ganti fontFamily di sini (lihat README).
val NeonTypography = Typography(
    displayMedium = baseType.displayMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
    headlineMedium = baseType.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    headlineSmall = baseType.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = baseType.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
    titleMedium = baseType.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
    labelLarge = baseType.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
    labelMedium = baseType.labelMedium.copy(letterSpacing = 0.6.sp)
)

@Composable
fun NeonTheme(themeId: ThemeId, animate: Boolean, lowPower: Boolean, content: @Composable () -> Unit) {
    val target = paletteFor(themeId)
    val spec = if (animate) tween<Color>(650) else snap<Color>()
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "tertiary")
    val bgBottom by animateColorAsState(target.bgBottom, spec, label = "bgBottom")
    val palette = NeonPalette(primary, secondary, tertiary, target.bgTop, bgBottom)
    val scheme = darkColorScheme(
        primary = primary,
        onPrimary = InkBlack,
        secondary = secondary,
        onSecondary = InkBlack,
        tertiary = tertiary,
        onTertiary = InkBlack,
        background = InkBlack,
        onBackground = TextPrimary,
        surface = SurfaceDark,
        onSurface = TextPrimary,
        surfaceVariant = Color(0xFF15152A),
        onSurfaceVariant = TextMuted,
        outline = Color(0xFF3A3A5C),
        error = Color(0xFFFF5470)
    )
    CompositionLocalProvider(LocalNeon provides NeonEnv(palette, animate, lowPower)) {
        MaterialTheme(colorScheme = scheme, typography = NeonTypography, content = content)
    }
}
