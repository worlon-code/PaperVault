package com.worloncode.papervault.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Colours and type from Artefact's ClearTheme.kt (MIT or Apache-2.0), see NOTICE.

/** One accent per meaning, the same in both themes. */
object Candy {
    val Tomato = Color(0xFFFF5B4F)
    val Tangerine = Color(0xFFFF9F0A)
    val Lemon = Color(0xFFFFC21A)
    val Lime = Color(0xFF34C759)
    val Mint = Color(0xFF00BFB3)
    val Sky = Color(0xFF0A84FF)
    val Grape = Color(0xFF5E5CE6)
    val Bubblegum = Color(0xFFFF4F8B)
    val Chip = Color(0xFFEEF27E)
}

/** A card's paint: a soft vertical gradient, the ink on it and its own accent. */
@Immutable
data class CardTone(val top: Color, val bottom: Color, val ink: Color, val accent: Color)

enum class Tone { Sage, Paper, Lavender, Butter, Orchid, Blush, Sky, Peach }

@Immutable
data class VaultColors(
    val dark: Boolean,
    val wall: List<Color>,
    val blooms: List<Pair<Color, Float>>,
    val ink: Color,
    val inkSoft: Color,
    val line: Color,
    val glass: Color,
    val rim: Color,
    /** The heavier fill of menus, sheets and dialogs, so their words stay readable. */
    val frost: Color,
    val accent: Color,
    val tones: Map<Tone, CardTone>,
)

private val InkLight = Color(0xFF17203A)
private val InkDark = Color(0xFFEEF1FF)

private fun light(accent: Color) = VaultColors(
    dark = false,
    wall = listOf(Color(0xFF9AB4DC), Color(0xFFB3C5E8), Color(0xFFA8BEE3)),
    blooms = listOf(Color(0xFFCDF2F3) to 0.62f, Color(0xFFD9C3F4) to 0.58f, Color(0xFFF7BEDD) to 0.36f),
    ink = InkLight,
    inkSoft = InkLight.copy(alpha = 0.64f),
    line = InkLight.copy(alpha = 0.08f),
    glass = Color.White.copy(alpha = 0.34f),
    rim = Color.White.copy(alpha = 0.70f),
    frost = Color(0xFFF3F6FC).copy(alpha = 0.94f),
    accent = accent,
    tones = mapOf(
        Tone.Sage to CardTone(Color(0xFF8ED0C1), Color(0xFFB2DFD6), Color(0xFF12302B), Color(0xFF1B6E60)),
        Tone.Paper to CardTone(Color.White.copy(alpha = 0.88f), Color(0xFFF1F5FC).copy(alpha = 0.82f), InkLight, Color(0xFF2C6DB5)),
        Tone.Lavender to CardTone(Color(0xFF9FA5EA), Color(0xFFBABDF5), Color.White, Color.White),
        Tone.Butter to CardTone(Color(0xFFEAE5BC), Color(0xFFF4F1DA), Color(0xFF3A3420), Color(0xFFB0862C)),
        Tone.Orchid to CardTone(Color(0xFFE9C1EC), Color(0xFFD8AEE7), Color(0xFF3B1E3F), Color(0xFFC0258A)),
        Tone.Blush to CardTone(Color(0xFFF5AFBF), Color(0xFFF7C3CF), Color(0xFF4A1824), Color(0xFFD23B5F)),
        Tone.Sky to CardTone(Color(0xFFA8D0F5), Color(0xFFC9E3FA), Color(0xFF13304F), Color(0xFF1C6FD1)),
        Tone.Peach to CardTone(Color(0xFFF8C6A3), Color(0xFFFBDCC5), Color(0xFF4A2512), Color(0xFFD9541C)),
    ),
)

private fun dark(accent: Color) = VaultColors(
    dark = true,
    wall = listOf(Color(0xFF0A0B1E), Color(0xFF14123A), Color(0xFF0B1030)),
    blooms = listOf(Color(0xFF1E6FD9) to 0.46f, Color(0xFF7C3AED) to 0.52f, Color(0xFFD62C86) to 0.26f),
    ink = InkDark,
    inkSoft = InkDark.copy(alpha = 0.68f),
    line = InkDark.copy(alpha = 0.10f),
    glass = Color(0xFFC9D2FF).copy(alpha = 0.11f),
    rim = Color.White.copy(alpha = 0.26f),
    frost = Color(0xFF1A1B3C).copy(alpha = 0.95f),
    accent = accent,
    tones = mapOf(
        Tone.Sage to CardTone(Color(0xFF22877A), Color(0xFF15605A), Color(0xFFEAFBF6), Color(0xFF7CE3CF)),
        Tone.Paper to CardTone(Color(0xFFCBD5FF).copy(alpha = 0.16f), Color(0xFFCBD5FF).copy(alpha = 0.09f), InkDark, Color(0xFF9DB8FF)),
        Tone.Lavender to CardTone(Color(0xFF5B4FD6), Color(0xFF3F34A6), Color.White, Color(0xFFD9D4FF)),
        Tone.Butter to CardTone(Color(0xFFB38A1F), Color(0xFF7C5C12), Color(0xFFFFF6DA), Color(0xFFFFD66B)),
        Tone.Orchid to CardTone(Color(0xFF9A3FB5), Color(0xFF66257F), Color(0xFFFBE9FF), Color(0xFFF0A6FF)),
        Tone.Blush to CardTone(Color(0xFFC7415F), Color(0xFF8F2644), Color(0xFFFFE9EE), Color(0xFFFF9DB5)),
        Tone.Sky to CardTone(Color(0xFF2D79D6), Color(0xFF1A4FA0), Color(0xFFE8F3FF), Color(0xFF9CCBFF)),
        Tone.Peach to CardTone(Color(0xFFD2723B), Color(0xFF9C4A22), Color(0xFFFFF0E4), Color(0xFFFFBE91)),
    ),
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun jakarta(weight: Int) =
    Font(R.font.jakarta, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val Jakarta = FontFamily(jakarta(400), jakarta(600), jakarta(700), jakarta(800))
val DisplaySerif = FontFamily(Font(R.font.dm_serif))

/** The named text styles. Screens pick one and never set a size of their own. */
@Immutable
data class VaultType(
    val hero: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val bodyStrong: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val card: TextStyle,
)

private fun style(size: Int, weight: Int, family: FontFamily = Jakarta) =
    TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight(weight))

/** [adjust] is the "text size" setting, -7 to 0 with -4 the designed size. */
private fun type(adjust: Int): VaultType {
    val d = (adjust + 4).coerceIn(-3, 4)
    return VaultType(
        hero = style(34 + d, 800),
        headline = style(28 + d, 800),
        title = style(18 + d, 700),
        bodyStrong = style(15 + d, 700),
        body = style(15 + d, 400),
        label = style(13 + d, 600),
        caption = style(12 + d, 400),
        card = style(22 + d, 400, DisplaySerif),
    )
}

private val LocalColors = staticCompositionLocalOf { light(Candy.Sky) }
private val LocalType = staticCompositionLocalOf { type(-4) }

object Vault {
    val colors: VaultColors @Composable get() = LocalColors.current
    val type: VaultType @Composable get() = LocalType.current
}

@Composable
fun VaultTheme(
    dark: Boolean = isSystemInDarkTheme(),
    accent: Color = Candy.Sky,
    textAdjust: Int = -4,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) dark(accent) else light(accent)
    val type = type(textAdjust)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    CompositionLocalProvider(LocalColors provides colors, LocalType provides type) {
        MaterialTheme(
            colorScheme = base.copy(primary = accent, onPrimary = Color.White, onSurface = colors.ink, onBackground = colors.ink, error = Candy.Tomato),
            typography = Typography(bodyLarge = type.body, bodyMedium = type.body, labelLarge = type.bodyStrong),
            content = content,
        )
    }
}
