package io.github.feeeedebu.cambiopalla.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.R

// Grafica "Referto": la carta del referto di gara, penna blu per noi e rossa per loro, riquadri senza angoli tondi.
private val Carta = Color(0xFFFBFCFE)
private val Inchiostro = Color(0xFF101A33)
private val Blu = Color(0xFF17357F)
private val Rosso = Color(0xFFB3202A)
private val Riga = Color(0xFFA9B8DA)
private val Casella = Color(0xFFE7ECF8)

private val CartaNotte = Color(0xFF0F1424)
private val TestoNotte = Color(0xFFE6EBF8)
private val BluNotte = Color(0xFF9DB4F2)
private val SuBluNotte = Color(0xFF0C1B45)
private val RossoNotte = Color(0xFFE5727A)
private val SuRossoNotte = Color(0xFF2E0508)

internal val RefertoChiaro = lightColorScheme(
    primary = Blu,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9D4EE),
    onPrimaryContainer = Inchiostro,
    secondary = Blu,
    onSecondary = Color.White,
    secondaryContainer = Casella,
    onSecondaryContainer = Inchiostro,
    tertiary = Blu,
    onTertiary = Color.White,
    tertiaryContainer = Casella,
    onTertiaryContainer = Inchiostro,
    error = Rosso,
    onError = Color.White,
    errorContainer = Rosso,
    onErrorContainer = Color.White,
    background = Carta,
    onBackground = Inchiostro,
    surface = Carta,
    onSurface = Inchiostro,
    surfaceVariant = Casella,
    onSurfaceVariant = Color(0xFF3C4A70),
    outline = Color(0xFF5B6A94),
    outlineVariant = Riga,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F6FC),
    surfaceContainer = Casella,
    surfaceContainerHigh = Color(0xFFF3F6FC),
    surfaceContainerHighest = Color(0xFFDFE6F5),
)

internal val RefertoScuro = darkColorScheme(
    primary = BluNotte,
    onPrimary = SuBluNotte,
    primaryContainer = Color(0xFF2A3A6B),
    onPrimaryContainer = TestoNotte,
    secondary = BluNotte,
    onSecondary = SuBluNotte,
    secondaryContainer = Color(0xFF222C4B),
    onSecondaryContainer = TestoNotte,
    tertiary = BluNotte,
    onTertiary = SuBluNotte,
    tertiaryContainer = Color(0xFF222C4B),
    onTertiaryContainer = TestoNotte,
    error = Color(0xFFFF9AA0),
    onError = SuRossoNotte,
    errorContainer = RossoNotte,
    onErrorContainer = SuRossoNotte,
    background = CartaNotte,
    onBackground = TestoNotte,
    surface = CartaNotte,
    onSurface = TestoNotte,
    surfaceVariant = Color(0xFF222C4B),
    onSurfaceVariant = Color(0xFFB8C3E2),
    outline = Color(0xFF8793B8),
    outlineVariant = Color(0xFF36426A),
    surfaceContainerLowest = Color(0xFF0B0F1C),
    surfaceContainerLow = Color(0xFF151B2F),
    surfaceContainer = Color(0xFF1A2138),
    surfaceContainerHigh = Color(0xFF212A46),
    surfaceContainerHighest = Color(0xFF2A3453),
)

internal val TabelloneRefertoChiaro = ColoriTabellone(sfondo = Casella, testo = Inchiostro, numeri = Blu, numeriLoro = Rosso)
internal val TabelloneRefertoScuro = ColoriTabellone(sfondo = Color(0xFF1A2138), testo = TestoNotte, numeri = BluNotte, numeriLoro = RossoNotte)

/** IBM Plex Sans Condensed: testo, etichette e titoli. */
private val PlexCondensed = FontFamily(
    Font(R.font.plex_condensed_medium, FontWeight.Medium),
    Font(R.font.plex_condensed_bold, FontWeight.Bold),
)

/** IBM Plex Mono: punteggi e numeri, incolonnati come sul referto. */
private val PlexMono = FontFamily(
    Font(R.font.plex_mono_medium, FontWeight.Medium),
    Font(R.font.plex_mono_bold, FontWeight.Bold),
)

internal val TipografiaReferto = tipografia(titoli = PlexCondensed, numeri = PlexMono, testo = PlexCondensed, pesoTitoli = FontWeight.Bold)

private val Dritto = RoundedCornerShape(0.dp)
internal val FormeReferto = Shapes(extraSmall = Dritto, small = Dritto, medium = Dritto, large = Dritto, extraLarge = Dritto)
