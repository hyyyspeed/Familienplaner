package de.familienplaner.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import de.familienplaner.app.R

/** Stil A „Klar“: light grey ground, white cards, one blue accent. */
object Ui {
    val Bg = Color(0xFFF4F5F7)
    val Card = Color.White
    val Ink = Color(0xFF1B1F24)
    val Muted = Color(0xFF5B6470)
    val Soft = Color(0xFF4A525D)
    val Line = Color(0xFFE4E7EB)
    val Divider = Color(0xFFEEF0F3)
    val InputLine = Color(0xFFD5D9DF)
    val Segment = Color(0xFFE8EBEF)
    val Accent = Color(0xFF2F5BD3)
    val AccentSoft = Color(0xFFE3EAFC)
    val Alert = Color(0xFF9E2F17)
    val Scrim = Color(0x7314181E)
    val CloseBg = Color(0xFFF0F2F5)
    val Quick = Color(0xFFFAFBFC)
}

/** Background / foreground pairs used for icons and person tags. */
data class Duo(val bg: Color, val fg: Color)

object Duos {
    val Blau = Duo(Color(0xFFE3EAFC), Color(0xFF2448A8))
    val Orange = Duo(Color(0xFFFCEBD3), Color(0xFF844600))
    val Rose = Duo(Color(0xFFFBE3E6), Color(0xFF9B2236))
    val Gruen = Duo(Color(0xFFE5F4E2), Color(0xFF2E6624))
    val Lila = Duo(Color(0xFFEEE6FB), Color(0xFF5B2C99))
    val Petrol = Duo(Color(0xFFDDF0F3), Color(0xFF0E5A69))
    val Gelb = Duo(Color(0xFFFBF1CC), Color(0xFF6A5000))

    // Persons
    val Parent1 = Duo(Color(0xFFDDF2EE), Color(0xFF0B5F55))
    val Parent2 = Duo(Color(0xFFE3EAFC), Color(0xFF2448A8))
    val Kid1 = Duo(Color(0xFFFCEBD3), Color(0xFF844600))
    val Kid2 = Duo(Color(0xFFF6E2F2), Color(0xFF842A70))
    val Kid3 = Duo(Color(0xFFEEE6FB), Color(0xFF5B2C99))
    val Family = Duo(Color(0xFFECEEF1), Color(0xFF3D4651))
    val Open = Duo(Color(0xFFFDE6DF), Color(0xFF9E2F17))
    val Ok = Duo(Color(0xFFE5F4E2), Color(0xFF2E6624))
}

val Jakarta = FontFamily(
    Font(R.font.jakarta_400, FontWeight.Normal),
    Font(R.font.jakarta_500, FontWeight.Medium),
    Font(R.font.jakarta_600, FontWeight.SemiBold),
    Font(R.font.jakarta_700, FontWeight.Bold),
    Font(R.font.jakarta_800, FontWeight.ExtraBold),
)

private val Light = lightColorScheme(
    primary = Ui.Accent,
    onPrimary = Color.White,
    primaryContainer = Ui.AccentSoft,
    onPrimaryContainer = Color(0xFF1E3F99),
    secondary = Color(0xFF4A525D),
    secondaryContainer = Ui.AccentSoft,
    onSecondaryContainer = Color(0xFF1E3F99),
    tertiary = Color(0xFF0B6E63),
    background = Ui.Bg,
    onBackground = Ui.Ink,
    surface = Ui.Bg,
    onSurface = Ui.Ink,
    surfaceVariant = Ui.Segment,
    onSurfaceVariant = Ui.Muted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Ui.Segment,
    outline = Color(0xFFAEB5BF),
    outlineVariant = Ui.Line,
    error = Ui.Alert,
)

private fun TextStyle.j() = copy(fontFamily = Jakarta)

private val Base = Typography()
private val Type = Typography(
    displayLarge = Base.displayLarge.j(), displayMedium = Base.displayMedium.j(), displaySmall = Base.displaySmall.j(),
    headlineLarge = Base.headlineLarge.j().copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = Base.headlineMedium.j().copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = Base.headlineSmall.j().copy(fontWeight = FontWeight.ExtraBold),
    titleLarge = Base.titleLarge.j().copy(fontWeight = FontWeight.ExtraBold),
    titleMedium = Base.titleMedium.j().copy(fontWeight = FontWeight.Bold),
    titleSmall = Base.titleSmall.j().copy(fontWeight = FontWeight.Bold),
    bodyLarge = Base.bodyLarge.j(), bodyMedium = Base.bodyMedium.j(), bodySmall = Base.bodySmall.j(),
    labelLarge = Base.labelLarge.j().copy(fontWeight = FontWeight.Bold),
    labelMedium = Base.labelMedium.j().copy(fontWeight = FontWeight.SemiBold),
    labelSmall = Base.labelSmall.j(),
)

@Composable
fun FamilyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Light, typography = Type, content = content)
}
