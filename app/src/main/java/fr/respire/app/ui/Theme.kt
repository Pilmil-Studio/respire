package fr.respire.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import fr.respire.app.R

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

@Immutable
data class CalmePalette(
    val ground: Color,
    val card: Color,
    val chip: Color,
    val divider: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val sage: Color,
    val onSage: Color,
    val sageDark: Color,
    val sageTint: Color,
    val ring1: Color,
    val ring2: Color,
    val ring3: Color,
    val clay: Color,
    val clayText: Color,
)

private val LightCalmePalette = CalmePalette(
    ground = Color(0xFFEDEEE6),
    card = Color(0xFFF8F8F3),
    chip = Color(0xFFE1E4D9),
    divider = Color(0xFFE5E7DF),
    ink = Color(0xFF26332C),
    inkSoft = Color(0xFF3E4C44),
    muted = Color(0xFF5D6B63),
    sage = Color(0xFF4E7363),
    onSage = Color.White,
    sageDark = Color(0xFF3A584B),
    sageTint = Color(0xFFDCE6DC),
    ring1 = Color(0xFFD8DFD3),
    ring2 = Color(0xFFC3D1C4),
    ring3 = Color(0xFFA9C0AF),
    clay = Color(0xFFA0613E),
    clayText = Color(0xFF8A4A2B),
)

private val DarkCalmePalette = CalmePalette(
    ground = Color(0xFF0F1612),
    card = Color(0xFF17211C),
    chip = Color(0xFF212E28),
    divider = Color(0xFF2A3831),
    ink = Color(0xFFE6EFEA),
    inkSoft = Color(0xFFC2D1C8),
    muted = Color(0xFF8FA69A),
    sage = Color(0xFF7CB59B),
    onSage = Color(0xFF0F1612),
    sageDark = Color(0xFFB4DEC9),
    sageTint = Color(0xFF1F362C),
    ring1 = Color(0xFF23332B),
    ring2 = Color(0xFF527364),
    ring3 = Color(0xFF668C7B),
    clay = Color(0xFFD98C64),
    clayText = Color(0xFFEDAC8A),
)

private val LocalCalmePalette = staticCompositionLocalOf { LightCalmePalette }
private val LocalIsDarkTheme = staticCompositionLocalOf { false }

/** Palette « Calme » : sauge et sable (clair) ou forêt et sauge douce (sombre). */
object Calme {
    val isDark: Boolean @Composable get() = LocalIsDarkTheme.current
    val Ground: Color @Composable get() = LocalCalmePalette.current.ground
    val Card: Color @Composable get() = LocalCalmePalette.current.card
    val Chip: Color @Composable get() = LocalCalmePalette.current.chip
    val Divider: Color @Composable get() = LocalCalmePalette.current.divider
    val Ink: Color @Composable get() = LocalCalmePalette.current.ink
    val InkSoft: Color @Composable get() = LocalCalmePalette.current.inkSoft
    val Muted: Color @Composable get() = LocalCalmePalette.current.muted
    val Sage: Color @Composable get() = LocalCalmePalette.current.sage
    val OnSage: Color @Composable get() = LocalCalmePalette.current.onSage
    val SageDark: Color @Composable get() = LocalCalmePalette.current.sageDark
    val SageTint: Color @Composable get() = LocalCalmePalette.current.sageTint
    val Ring1: Color @Composable get() = LocalCalmePalette.current.ring1
    val Ring2: Color @Composable get() = LocalCalmePalette.current.ring2
    val Ring3: Color @Composable get() = LocalCalmePalette.current.ring3
    val Clay: Color @Composable get() = LocalCalmePalette.current.clay
    val ClayText: Color @Composable get() = LocalCalmePalette.current.clayText
}

val Fraunces = FontFamily(
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
)

val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

private val lightScheme = lightColorScheme(
    primary = LightCalmePalette.sage,
    onPrimary = LightCalmePalette.onSage,
    primaryContainer = LightCalmePalette.sageTint,
    onPrimaryContainer = LightCalmePalette.ink,
    secondary = LightCalmePalette.muted,
    background = LightCalmePalette.ground,
    onBackground = LightCalmePalette.ink,
    surface = LightCalmePalette.card,
    onSurface = LightCalmePalette.ink,
    surfaceVariant = LightCalmePalette.chip,
    onSurfaceVariant = LightCalmePalette.muted,
    surfaceContainerHigh = LightCalmePalette.card,
    outline = LightCalmePalette.muted,
)

private val darkScheme = darkColorScheme(
    primary = DarkCalmePalette.sage,
    onPrimary = DarkCalmePalette.onSage,
    primaryContainer = DarkCalmePalette.sageTint,
    onPrimaryContainer = DarkCalmePalette.ink,
    secondary = DarkCalmePalette.muted,
    background = DarkCalmePalette.ground,
    onBackground = DarkCalmePalette.ink,
    surface = DarkCalmePalette.card,
    onSurface = DarkCalmePalette.ink,
    surfaceVariant = DarkCalmePalette.chip,
    onSurfaceVariant = DarkCalmePalette.muted,
    surfaceContainerHigh = DarkCalmePalette.card,
    outline = DarkCalmePalette.muted,
)

@Composable
fun RespireTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkCalmePalette else LightCalmePalette
    val scheme = if (darkTheme) darkScheme else lightScheme
    CompositionLocalProvider(
        LocalCalmePalette provides palette,
        LocalIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
