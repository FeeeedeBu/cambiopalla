package io.github.feeeedebu.cambiopalla.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.R

// Grafica "Campo": il petrolio della zona libera, l'arancio del campo, le righe bianche e il giallo del pallone.
// Lo sfondo è scuro anche di giorno, quindi si parte sempre da darkColorScheme; di notte si abbassa ancora.
private val Petrolio = Color(0xFF0E5A6B)
private val PetrolioScuro = Color(0xFF07333D)
private val Giallo = Color(0xFFFFD84A)
private val Arancio = Color(0xFFEC8240)
private val SuArancio = Color(0xFF2B1003)

internal val CampoChiaro = darkColorScheme(
    primary = Giallo,
    onPrimary = PetrolioScuro,
    primaryContainer = Color(0xFF1A7488),
    onPrimaryContainer = Color.White,
    secondary = Color.White,
    onSecondary = PetrolioScuro,
    secondaryContainer = PetrolioScuro,
    onSecondaryContainer = Color.White,
    tertiary = Giallo,
    onTertiary = PetrolioScuro,
    tertiaryContainer = Arancio,
    onTertiaryContainer = SuArancio,
    error = Color(0xFFFFC9BC),
    onError = Color(0xFF5A1200),
    errorContainer = Arancio,
    onErrorContainer = SuArancio,
    background = Petrolio,
    onBackground = Color.White,
    surface = Petrolio,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0A4452),
    onSurfaceVariant = Color(0xFFD3E6EA),
    outline = Color(0xFF9CC3CC),
    outlineVariant = Color(0xFF2C7A8B),
    surfaceContainerLowest = PetrolioScuro,
    surfaceContainerLow = Color(0xFF0A4452),
    surfaceContainer = Color(0xFF0B4957),
    surfaceContainerHigh = Color(0xFF083C48),
    surfaceContainerHighest = Color(0xFF0C5060),
)

internal val CampoScuro = CampoChiaro.copy(
    primaryContainer = Color(0xFF15515F),
    secondaryContainer = Color(0xFF123E49),
    background = Color(0xFF06232B),
    surface = Color(0xFF06232B),
    surfaceVariant = Color(0xFF0D333D),
    onSurfaceVariant = Color(0xFFBBD2D8),
    outline = Color(0xFF7FA6B0),
    outlineVariant = Color(0xFF1F4E5A),
    surfaceContainerLowest = Color(0xFF0B2F39),
    surfaceContainerLow = Color(0xFF0B2F39),
    surfaceContainer = Color(0xFF103A45),
    surfaceContainerHigh = Color(0xFF0F3742),
    surfaceContainerHighest = Color(0xFF16454F),
)

internal val TabelloneDelCampo = ColoriTabellone(sfondo = PetrolioScuro, testo = Color.White, numeri = Giallo, numeriLoro = Color.White)

internal val ScoutingCampoChiaro = ColoriScouting(
    noi = Giallo, suNoi = PetrolioScuro,
    loro = PetrolioScuro, suLoro = Color.White,
    neutro = Color.White, suNeutro = PetrolioScuro,
    campo = Arancio, suCampo = SuArancio,
    scuro = PetrolioScuro,
)

internal val ScoutingCampoScuro = ScoutingCampoChiaro.copy(
    loro = Color(0xFF17505E),
    neutro = Color(0xFFD5E3E6),
    campo = Color(0xFFC46A30), suCampo = Color(0xFF1A0800),
    scuro = Color(0xFF06232B),
)

/** Barlow: testo, etichette e pulsanti. */
private val Barlow = FontFamily(
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_bold, FontWeight.Bold),
)

/** Barlow Condensed: titoli e numeri, stretti e alti come quelli delle maglie. */
private val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)

internal val TipografiaCampo = tipografia(titoli = BarlowCondensed, numeri = BarlowCondensed, testo = Barlow, pesoTitoli = FontWeight.Bold)

internal val FormeCampo = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)
