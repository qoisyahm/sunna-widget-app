package id.sunna.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import id.sunna.app.R
import id.sunna.app.data.ArabicFontChoice

// Cool charcoal monochrome, sampled from the design reference.
// Emerald is kept only for a few "now" markers (active tab, current prayer, today's ayah, tasbih round).
val Ink = Color(0xFF08090B)
val Paper = Color(0xFFF2F3F5)
private val Snow = Color(0xFFEDEEF0)
private val PanelDark = Color(0xFF111214)
private val HairlineDark = Color(0xFF1F2023)
private val MutedDark = Color(0xFF9A9DA3)
private val PanelLight = Color(0xFFFFFFFF)
private val HairlineLight = Color(0xFFE1E3E6)
private val MutedLight = Color(0xFF6B6E74)
private val EmeraldLight = Color(0xFF1F5C4A)
private val EmeraldDark = Color(0xFF8CC2AC)

private val LightColors = lightColorScheme(
    primary = Ink, onPrimary = Paper,
    secondary = Ink, onSecondary = Paper,
    tertiary = EmeraldLight, onTertiary = Paper,
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = PanelLight, onSurfaceVariant = MutedLight,
    outline = HairlineLight,
)

private val DarkColors = darkColorScheme(
    primary = Snow, onPrimary = Ink,
    secondary = Snow, onSecondary = Ink,
    tertiary = EmeraldDark, onTertiary = Ink,
    background = Ink, onBackground = Snow,
    surface = Ink, onSurface = Snow,
    surfaceVariant = PanelDark, onSurfaceVariant = MutedDark,
    outline = HairlineDark,
)

/** Geist (OFL), static instances cut from the variable font by fontTools (200–600). One family for the whole UI. */
val Geist = FontFamily(
    Font(R.font.geist_200, FontWeight.ExtraLight),
    Font(R.font.geist_300, FontWeight.Light),
    Font(R.font.geist_400, FontWeight.Normal),
    Font(R.font.geist_500, FontWeight.Medium),
    Font(R.font.geist_600, FontWeight.SemiBold),
)

/** The Arabic font family the user picked in Settings. Static regular instances, all OFL. */
fun ArabicFontChoice.family(): FontFamily = FontFamily(
    Font(
        when (this) {
            ArabicFontChoice.SCHEHERAZADE_NEW -> R.font.arabic_scheherazade_new
            ArabicFontChoice.AMIRI_QURAN -> R.font.arabic_amiri_quran
            ArabicFontChoice.NOTO_NASKH -> R.font.arabic_noto_naskh
            ArabicFontChoice.NOTO_KUFI -> R.font.arabic_noto_kufi
            ArabicFontChoice.IBM_PLEX_SANS -> R.font.arabic_ibm_plex_sans
            ArabicFontChoice.REEM_KUFI -> R.font.arabic_reem_kufi
        },
    ),
)

private val Base = Typography()
private fun TextStyle.g() = copy(fontFamily = Geist)
private val SunnaTypography = Typography(
    displayMedium = TextStyle(fontFamily = Geist, fontWeight = FontWeight.ExtraLight, fontSize = 56.sp, lineHeight = 60.sp, letterSpacing = (-1.5).sp, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Light, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp),
    titleMedium = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Light, fontSize = 19.sp, lineHeight = 29.sp, letterSpacing = (-0.2).sp),
    bodyLarge = Base.bodyLarge.g(),
    bodyMedium = Base.bodyMedium.g(),
    bodySmall = Base.bodySmall.g(),
    labelLarge = Base.labelLarge.g().copy(fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp),
    labelMedium = Base.labelMedium.g(),
    labelSmall = Base.labelSmall.g().copy(fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 2.5.sp),
    titleLarge = Base.titleLarge.g(),
    titleSmall = Base.titleSmall.g(),
    headlineSmall = Base.headlineSmall.g().copy(fontWeight = FontWeight.Light),
)

@Composable
fun SunnaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = SunnaTypography,
        content = content,
    )
}
