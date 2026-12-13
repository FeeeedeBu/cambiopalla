package io.github.feeeedebu.cambiopalla.ui.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.feeeedebu.cambiopalla.R
import io.github.feeeedebu.cambiopalla.data.Tema

// Grafica "Giovanile": viola, giallo sole e menta, forme morbide, caratteri tondi.
// Colori fissi ad alto contrasto: in palestra la luce è forte, niente colori dinamici di sistema.
private val Viola = Color(0xFF5B3FD9)
private val Lilla = Color(0xFFE4DEFF)
private val Notte = Color(0xFF23194D)
private val Sole = Color(0xFFFFC83D)
private val Menta = Color(0xFF3DDBB0)
private val Corallo = Color(0xFFFF7A59)
private val SuCorallo = Color(0xFF3B0D00)

private val LightColors = lightColorScheme(
    primary = Viola,
    onPrimary = Color.White,
    primaryContainer = Lilla,
    onPrimaryContainer = Notte,
    secondary = Menta,
    onSecondary = Color(0xFF0E3B2E),
    secondaryContainer = Color(0xFFD7F7EC),
    onSecondaryContainer = Color(0xFF0E4D3B),
    tertiary = Sole,
    onTertiary = Notte,
    tertiaryContainer = Color(0xFFFFF0C2),
    onTertiaryContainer = Color(0xFF3D2E00),
    // Il punto degli avversari è corallo; error resta un rosso scuro per i testi di avviso.
    errorContainer = Corallo,
    onErrorContainer = SuCorallo,
    background = Color(0xFFF7F5FF),
    onBackground = Notte,
    surface = Color(0xFFF7F5FF),
    onSurface = Notte,
    surfaceVariant = Color(0xFFECE8FF),
    onSurfaceVariant = Color(0xFF544D7A),
    outline = Color(0xFF7A72A6),
    outlineVariant = Color(0xFFD6D0F2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1EEFF),
    surfaceContainer = Color(0xFFECE8FF),
    surfaceContainerHigh = Color(0xFFE6E1FF),
    surfaceContainerHighest = Color(0xFFE0DAFC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC9BFFF),
    onPrimary = Color(0xFF2B1A84),
    primaryContainer = Color(0xFF4328B8),
    onPrimaryContainer = Lilla,
    secondary = Menta,
    onSecondary = Color(0xFF003828),
    secondaryContainer = Color(0xFF005140),
    onSecondaryContainer = Color(0xFFA6F5DA),
    tertiary = Sole,
    onTertiary = Notte,
    tertiaryContainer = Color(0xFF5C4500),
    onTertiaryContainer = Color(0xFFFFF0C2),
    errorContainer = Corallo,
    onErrorContainer = SuCorallo,
    background = Color(0xFF14112A),
    onBackground = Color(0xFFE7E2FF),
    surface = Color(0xFF14112A),
    onSurface = Color(0xFFE7E2FF),
    surfaceVariant = Color(0xFF3A3557),
    onSurfaceVariant = Color(0xFFCBC4EA),
    outline = Color(0xFF948DB5),
    outlineVariant = Color(0xFF3A3557),
    surfaceContainerLowest = Color(0xFF0F0C22),
    surfaceContainerLow = Color(0xFF1C1834),
    surfaceContainer = Color(0xFF211C3B),
    surfaceContainerHigh = Color(0xFF2B2646),
    surfaceContainerHighest = Color(0xFF363052),
)

/** Colori del tabellone dello scouting live e dell'intestazione dei report. */
@Immutable
data class ColoriTabellone(val sfondo: Color, val testo: Color, val numeri: Color, val numeriLoro: Color = numeri)

/**
 * Colori dei comandi dello scouting live: ciò che dà punto a noi, ciò che dà punto a loro e le valutazioni
 * che lasciano continuare lo scambio. [campo], [suCampo] e [scuro] servono solo al campo visto dall'alto.
 */
@Immutable
data class ColoriScouting(
    val noi: Color,
    val suNoi: Color,
    val loro: Color,
    val suLoro: Color,
    val neutro: Color,
    val suNeutro: Color,
    val campo: Color = Color.Unspecified,
    val suCampo: Color = Color.Unspecified,
    val scuro: Color = Color.Unspecified,
)

/** Dove il tema non ha colori suoi per lo scouting si usano quelli di Material. */
private fun ColorScheme.perScouting() = ColoriScouting(
    noi = primary, suNoi = onPrimary,
    loro = errorContainer, suLoro = onErrorContainer,
    neutro = surfaceContainerHigh, suNeutro = onSurface,
)

private val TabelloneChiaro = ColoriTabellone(sfondo = Viola, testo = Color.White, numeri = Sole)
private val TabelloneScuro = ColoriTabellone(sfondo = Color(0xFF3A2A9E), testo = Color(0xFFE7E2FF), numeri = Sole)

val LocalTema = staticCompositionLocalOf { Tema.GIOVANILE }
val LocalTabellone = staticCompositionLocalOf { TabelloneChiaro }
val LocalScouting = staticCompositionLocalOf { LightColors.perScouting() }

/** Angoli arrotondati di [raggio]; dritti nel tema Referto, fatto di riquadri. */
@Composable
@ReadOnlyComposable
fun angoli(raggio: Dp): Shape = if (LocalTema.current == Tema.REFERTO) RectangleShape else RoundedCornerShape(raggio)

/** La forma a pillola di etichette e parziali; dritta nel tema Referto. */
@Composable
@ReadOnlyComposable
fun pillola(): Shape = if (LocalTema.current == Tema.REFERTO) RectangleShape else CircleShape

/** La forma dei pulsanti: a pillola, appena arrotondata o dritta secondo il tema. */
@Composable
@ReadOnlyComposable
fun formaPulsante(): Shape = when (LocalTema.current) {
    Tema.GIOVANILE -> CircleShape
    Tema.CAMPO -> RoundedCornerShape(14.dp)
    Tema.REFERTO -> RectangleShape
}

// Font inclusi nell'APK (variabili, licenza OFL in assets/licenze): funzionano anche senza rete.
private fun variabile(res: Int, peso: Int) =
    Font(res, FontWeight(peso), variationSettings = FontVariation.Settings(FontVariation.weight(peso)))

/** Fredoka: titoli e numeri. */
val Fredoka = FontFamily(
    variabile(R.font.fredoka, 400),
    variabile(R.font.fredoka, 500),
    variabile(R.font.fredoka, 600),
    variabile(R.font.fredoka, 700),
)

/** Nunito: testo, etichette e pulsanti. */
val Nunito = FontFamily(
    variabile(R.font.nunito, 400),
    variabile(R.font.nunito, 500),
    variabile(R.font.nunito, 600),
    variabile(R.font.nunito, 700),
    variabile(R.font.nunito, 800),
)

private val Base = Typography()

/**
 * I caratteri di un tema: [numeri] per i valori grandi (punteggi e indicatori), [titoli] per i titoli,
 * [testo] per tutto il resto.
 */
internal fun tipografia(
    titoli: FontFamily,
    numeri: FontFamily,
    testo: FontFamily,
    pesoTitoli: FontWeight,
    pesoTitoliPiccoli: FontWeight = pesoTitoli,
): Typography {
    fun TextStyle.con(famiglia: FontFamily, peso: FontWeight? = null) = copy(fontFamily = famiglia, fontWeight = peso ?: fontWeight)
    return Typography(
        displayLarge = Base.displayLarge.con(numeri, pesoTitoli),
        displayMedium = Base.displayMedium.con(numeri, pesoTitoli),
        displaySmall = Base.displaySmall.con(numeri, pesoTitoli),
        headlineLarge = Base.headlineLarge.con(titoli, pesoTitoli),
        headlineMedium = Base.headlineMedium.con(titoli, pesoTitoli),
        headlineSmall = Base.headlineSmall.con(titoli, pesoTitoli),
        titleLarge = Base.titleLarge.con(titoli, pesoTitoli),
        titleMedium = Base.titleMedium.con(titoli, pesoTitoliPiccoli),
        titleSmall = Base.titleSmall.con(titoli, pesoTitoliPiccoli),
        bodyLarge = Base.bodyLarge.con(testo),
        bodyMedium = Base.bodyMedium.con(testo),
        bodySmall = Base.bodySmall.con(testo),
        labelLarge = Base.labelLarge.con(testo, FontWeight.Bold),
        labelMedium = Base.labelMedium.con(testo, FontWeight.Bold),
        labelSmall = Base.labelSmall.con(testo, FontWeight.Bold),
    )
}

private val Tipografia =
    tipografia(titoli = Fredoka, numeri = Fredoka, testo = Nunito, pesoTitoli = FontWeight.SemiBold, pesoTitoliPiccoli = FontWeight.Medium)

private val Forme = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CambioPallaTheme(
    tema: Tema = Tema.GIOVANILE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colori = when (tema) {
        Tema.GIOVANILE -> if (darkTheme) DarkColors else LightColors
        Tema.CAMPO -> if (darkTheme) CampoScuro else CampoChiaro
        Tema.REFERTO -> if (darkTheme) RefertoScuro else RefertoChiaro
    }
    val tabellone = when (tema) {
        Tema.GIOVANILE -> if (darkTheme) TabelloneScuro else TabelloneChiaro
        Tema.CAMPO -> TabelloneDelCampo
        Tema.REFERTO -> if (darkTheme) TabelloneRefertoScuro else TabelloneRefertoChiaro
    }
    val scouting = if (tema == Tema.CAMPO) {
        if (darkTheme) ScoutingCampoScuro else ScoutingCampoChiaro
    } else {
        colori.perScouting()
    }
    IconeDiSistema(chiare = colori.background.luminance() < 0.5f)
    CompositionLocalProvider(LocalTema provides tema, LocalTabellone provides tabellone, LocalScouting provides scouting) {
        MaterialTheme(
            colorScheme = colori,
            typography = when (tema) {
                Tema.GIOVANILE -> Tipografia
                Tema.CAMPO -> TipografiaCampo
                Tema.REFERTO -> TipografiaReferto
            },
            shapes = when (tema) {
                Tema.GIOVANILE -> Forme
                Tema.CAMPO -> FormeCampo
                Tema.REFERTO -> FormeReferto
            },
        ) {
            // Lo sfondo del tema sta sotto a tutto: lo scouting live non ne dipinge uno suo.
            Surface(color = colori.background, contentColor = colori.onBackground, modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

/**
 * Ora, batteria e barra di navigazione si devono leggere sullo sfondo del tema, che non sempre è chiaro
 * quando il telefono è in tema chiaro (Campo è sempre scuro).
 */
@Composable
private fun IconeDiSistema(chiare: Boolean) {
    val view = LocalView.current
    val finestra = (LocalActivity.current ?: return).window
    SideEffect {
        WindowCompat.getInsetsController(finestra, view).apply {
            isAppearanceLightStatusBars = !chiare
            isAppearanceLightNavigationBars = !chiare
        }
    }
}
