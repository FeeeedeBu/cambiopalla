package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.feeeedebu.cambiopalla.R
import io.github.feeeedebu.cambiopalla.data.TIMEOUT_PER_SET
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTabellone

// I tabelloni dei temi Campo e Referto. Set vinti e time-out sono lucine, come sul segnapunti in palestra.

/** I dati di una squadra sul tabellone. */
private class LatoTabellone(val nome: String, val punti: Int, val alServizio: Boolean, val set: Int, val timeout: Int, val colore: Color)

@Composable
private fun lati(f: FaseScouting.Live): Pair<LatoTabellone, LatoTabellone> {
    val s = f.stato
    val (vinti, persi) = f.setGiocati.risultato()
    val colori = LocalTabellone.current
    return LatoTabellone("NOI", s.puntiNoi, s.battiamoNoi, vinti, s.timeoutNoi, colori.numeri) to
        LatoTabellone("LORO", s.puntiLoro, !s.battiamoNoi, persi, s.timeoutLoro, colori.numeriLoro)
}

@Composable
private fun Titolo(avversario: String, f: FaseScouting.Live, grande: Boolean, onIndietro: () -> Unit) {
    Row(Modifier.height(if (grande) 48.dp else 40.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Esci dallo scouting") }
        Text(
            "Set ${f.set.numero} · $avversario",
            style = if (grande) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Una fila di lucine: [accese] su [totale]. Quelle spente restano vuote, così non conta solo il colore. */
@Composable
private fun Lucine(etichetta: String, descrizione: String, accese: Int, totale: Int, colore: Color, perEtichetta: Modifier = Modifier) {
    val misura = if (totale > 3) 9.dp else 12.dp
    val spente = LocalContentColor.current.copy(alpha = 0.6f)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "$descrizione: $accese su $totale" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(etichetta, style = MaterialTheme.typography.labelMedium, modifier = perEtichetta)
        // Un time-out in più del regolamento si registra lo stesso: la lucina si aggiunge.
        repeat(maxOf(totale, accese)) { i ->
            Box(
                Modifier.size(misura).then(
                    if (i < accese) Modifier.background(colore, CircleShape) else Modifier.border(1.5.dp, spente, CircleShape),
                ),
            )
        }
    }
}

@Composable
private fun LucineSetETimeout(l: LatoTabellone, setPerVincere: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Lucine("Set", "Set vinti", l.set, setPerVincere, l.colore)
        Lucine("T.O.", "Time-out chiamati", l.timeout, TIMEOUT_PER_SET, l.colore)
    }
}

/** Su uno schermo basso: il nome e le due file di lucine una sotto l'altra, accanto al punteggio invece che sotto. */
@Composable
private fun NomeELucine(l: LatoTabellone, setPerVincere: Int, servizio: @Composable () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(l.nome, style = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp))
            if (l.alServizio) servizio()
        }
        // Etichette larghe uguali, così le lucine stanno in colonna.
        val etichetta = Modifier.widthIn(min = 26.dp)
        Lucine("Set", "Set vinti", l.set, setPerVincere, l.colore, etichetta)
        Lucine("T.O.", "Time-out chiamati", l.timeout, TIMEOUT_PER_SET, l.colore, etichetta)
    }
}

// --- Campo ---

@Composable
internal fun TabelloneCampo(avversario: String, f: FaseScouting.Live, grande: Boolean, onIndietro: () -> Unit) {
    val (noi, loro) = lati(f)
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 4.dp)) {
        Titolo(avversario, f, grande, onIndietro)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            LatoCampo(noi, f.setPerVincere, grande, aSinistra = true, modifier = Modifier.weight(1f))
            Text("–", style = if (grande) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium)
            LatoCampo(loro, f.setPerVincere, grande, aSinistra = false, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LatoCampo(l: LatoTabellone, setPerVincere: Int, grande: Boolean, aSinistra: Boolean, modifier: Modifier) {
    val servizio = @Composable {
        Image(painterResource(R.drawable.pallone_campo), contentDescription = "al servizio", modifier = Modifier.size(if (grande) 22.dp else 16.dp))
    }
    Column(modifier, horizontalAlignment = if (aSinistra) Alignment.Start else Alignment.End) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val etichetta = @Composable {
                if (grande) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(l.nome, style = MaterialTheme.typography.headlineSmall)
                        if (l.alServizio) servizio()
                    }
                } else {
                    NomeELucine(l, setPerVincere, servizio)
                }
            }
            val numero = @Composable {
                Text(
                    l.punti.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (grande) 92.sp else 52.sp,
                        lineHeight = if (grande) 88.sp else 50.sp,
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = l.colore,
                )
            }
            if (aSinistra) { etichetta(); numero() } else { numero(); etichetta() }
        }
        if (grande) LucineSetETimeout(l, setPerVincere)
    }
}

// --- Referto ---

@Composable
internal fun TabelloneReferto(avversario: String, f: FaseScouting.Live, grande: Boolean, onIndietro: () -> Unit) {
    val (noi, loro) = lati(f)
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp)) {
        Titolo(avversario, f, grande, onIndietro)
        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface)
        Row(Modifier.fillMaxWidth().padding(top = if (grande) 6.dp else 3.dp).height(IntrinsicSize.Min)) {
            listOf(noi, loro).forEach { LatoReferto(it, f.puntiSet, f.setPerVincere, grande, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

/** Schermo alto abbastanza da mostrare anche le caselle dei punti senza togliere spazio ai comandi. */
private const val ALTEZZA_CON_CASELLE = 890

@Composable
private fun LatoReferto(l: LatoTabellone, puntiSet: Int, setPerVincere: Int, grande: Boolean, modifier: Modifier) {
    Column(
        modifier.border(0.5.dp, MaterialTheme.colorScheme.outline).padding(horizontal = 8.dp, vertical = if (grande) 8.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = if (grande) Alignment.Top else Alignment.CenterVertically) {
            val servizio = @Composable { Text("servizio", style = MaterialTheme.typography.labelMedium) }
            CompositionLocalProvider(LocalContentColor provides l.colore) {
                if (grande) {
                    Column {
                        Text(l.nome, style = MaterialTheme.typography.titleMedium)
                        if (l.alServizio) servizio()
                    }
                } else {
                    NomeELucine(l, setPerVincere, servizio)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                l.punti.toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (grande) 68.sp else 44.sp,
                    lineHeight = if (grande) 64.sp else 42.sp,
                    letterSpacing = (-3).sp,
                ),
                color = l.colore,
            )
        }
        if (grande) {
            LucineSetETimeout(l, setPerVincere)
            if (LocalConfiguration.current.screenHeightDp >= ALTEZZA_CON_CASELLE) PuntiSbarrati(l.punti, maxOf(puntiSet, l.punti), l.colore)
        }
    }
}

private const val PUNTI_PER_RIGA = 9

/** I punti del set in caselle, sbarrati man mano che si fanno. Ripete il punteggio: ai lettori di schermo non serve. */
@Composable
private fun PuntiSbarrati(punti: Int, totale: Int, colore: Color) {
    val riga = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.clearAndSetSemantics { }) {
        (1..totale).chunked(PUNTI_PER_RIGA).forEach { gruppo ->
            Row {
                gruppo.forEach { n ->
                    Box(
                        Modifier.weight(1f).height(20.dp).border(0.5.dp, riga).drawWithContent {
                            drawContent()
                            if (n <= punti) {
                                drawLine(
                                    colore,
                                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                                    strokeWidth = 2.dp.toPx(),
                                )
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(n.toString(), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 12.sp), maxLines = 1)
                    }
                }
                repeat(PUNTI_PER_RIGA - gruppo.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
