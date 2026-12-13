package io.github.feeeedebu.cambiopalla.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.ui.comuni.dataOraBreve
import io.github.feeeedebu.cambiopalla.ui.scouting.ReteDallAlto
import io.github.feeeedebu.cambiopalla.ui.theme.LocalScouting
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante

// La schermata principale nei temi Campo e Referto: le stesse voci della grafica Giovanile, disposte in un altro modo.

/** Dove portano le voci della schermata principale. */
internal class AzioniHome(
    val stagioni: () -> Unit,
    val rosa: () -> Unit,
    val calendario: () -> Unit,
    val statistiche: () -> Unit,
    val scouting: () -> Unit,
)

@Composable
internal fun PulsanteScouting(s: HomeStato.ConStagione, onClick: () -> Unit) {
    Button(
        shape = formaPulsante(),
        onClick = onClick,
        enabled = s.prossima != null,
        modifier = Modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(if (s.prossima?.partita?.stato == StatoPartita.IN_CORSO) "Riprendi scouting" else "Inizia scouting")
    }
}

// --- Campo ---

/** La prossima partita su un campo intero visto dall'alto: loro di là dalla rete, noi di qua. */
@Composable
internal fun RiepilogoCampo(s: HomeStato.ConStagione, padding: PaddingValues, azioni: AzioniHome) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
        // Il campo prende lo spazio che resta sopra il pulsante e le tre voci; se è troppo poco si scorre.
        val campo = (maxHeight - 212.dp).coerceAtLeast(250.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampoIntero(s, Modifier.height(campo), azioni.calendario)
            PulsanteScouting(s, azioni.scouting)
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoceCampo("Rosa", s.giocatori.toString(), dettaglioRosa(s), azioni.rosa)
                VoceCampo("Stagione", s.stagione.nome, "Cambia", azioni.stagioni)
                VoceCampo("Statistiche", "Numeri", "Confronti", azioni.statistiche)
            }
        }
    }
}

@Composable
private fun CampoIntero(s: HomeStato.ConStagione, modifier: Modifier, onClick: () -> Unit) {
    val colori = LocalScouting.current
    val prossima = s.prossima
    Surface(onClick = onClick, color = colori.campo, contentColor = colori.suCampo, modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier.drawBehind {
                val riga = 4.dp.toPx()
                drawRect(Color.White, Offset(riga / 2, riga / 2), Size(size.width - riga, size.height - riga), style = Stroke(riga))
                // Le linee dei tre metri, a un terzo di ogni metà campo dalla rete.
                listOf(1f / 3, 2f / 3).forEach { y -> drawLine(Color.White, Offset(0f, size.height * y), Offset(size.width, size.height * y), riga) }
            },
        ) {
            Column(Modifier.weight(1f).padding(16.dp)) {
                Text(etichettaCalendario(s), style = MaterialTheme.typography.labelLarge)
                Text(
                    titoloCalendario(s),
                    style = MaterialTheme.typography.displaySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(Modifier.background(colori.scuro)) {
                ReteDallAlto()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    val stile = MaterialTheme.typography.titleLarge
                    if (prossima != null) {
                        Text(prossima.partita.inizio.dataOraBreve(), style = stile, color = Color.White, modifier = Modifier.weight(1f))
                        Text(if (prossima.partita.inCasa) "in casa" else "in trasferta", style = stile, color = Color.White)
                    } else {
                        Text(dettaglioCalendario(s), style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
            Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.Bottom) {
                if (prossima != null) {
                    Text("Noi", style = MaterialTheme.typography.displaySmall)
                    Text(
                        if (prossima.convocati > 0) "${prossima.convocati} convocati" else "Convocati da preparare",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.VoceCampo(titolo: String, valore: String, dettaglio: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.weight(1f).fillMaxHeight(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titolo, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                valore,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(dettaglio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// --- Referto ---

/** Un modulo da compilare, come l'intestazione del referto di gara. */
@Composable
internal fun RiepilogoReferto(s: HomeStato.ConStagione, padding: PaddingValues, azioni: AzioniHome) {
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface)) {
            Text(
                etichettaCalendario(s),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 12.dp, vertical = 8.dp),
            )
            ModuloPartita(s, azioni.calendario)
            PulsanteScouting(s, azioni.scouting)
        }
        Row(Modifier.height(IntrinsicSize.Min)) {
            Casella("Stagione", s.stagione.nome, "Tocca per cambiarla", Modifier.weight(1f), azioni.stagioni)
            Casella("Rosa", s.giocatori.toString(), dettaglioRosa(s), Modifier.weight(1f), azioni.rosa)
        }
        Casella("Statistiche", "La stagione in numeri", "Partita dopo partita, giocatori, precedenti e confronti", Modifier.fillMaxWidth(), azioni.statistiche)
    }
}

@Composable
private fun ModuloPartita(s: HomeStato.ConStagione, onClick: () -> Unit) {
    val prossima = s.prossima
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column {
            Campo(if (prossima != null) "Avversario" else "Partite", Modifier.fillMaxWidth().heightIn(min = 150.dp)) {
                Spacer(Modifier.weight(1f))
                Text(
                    titoloCalendario(s),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (prossima == null) Text(dettaglioCalendario(s), style = MaterialTheme.typography.bodyMedium)
            }
            if (prossima != null) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Campo("Data e ora", Modifier.weight(1.5f).fillMaxHeight()) { Valore(prossima.partita.inizio.dataOraBreve()) }
                    Campo("Campo", Modifier.weight(1f).fillMaxHeight()) { Valore(if (prossima.partita.inCasa) "in casa" else "in trasferta") }
                }
                Campo(if (prossima.convocati > 0) "Convocati: ${prossima.convocati}" else "Convocati da preparare", Modifier.fillMaxWidth()) {
                    // Una casella per giocatore della rosa, sbarrata per ogni convocato; con rose molto ampie basta il numero.
                    if (s.giocatori in prossima.convocati..MAX_CASELLE) Sbarrate(prossima.convocati, s.giocatori)
                }
            }
        }
    }
}

private const val MAX_CASELLE = 20

@Composable
private fun Campo(etichetta: String, modifier: Modifier, contenuto: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.border(0.5.dp, MaterialTheme.colorScheme.outlineVariant).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(etichetta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        contenuto()
    }
}

@Composable
private fun Valore(testo: String) =
    Text(testo, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

@Composable
private fun Sbarrate(quante: Int, totale: Int) {
    val riga = MaterialTheme.colorScheme.outlineVariant
    val penna = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
        repeat(totale) { i ->
            Box(
                Modifier.weight(1f).height(22.dp).border(0.5.dp, riga).drawWithContent {
                    drawContent()
                    if (i < quante) {
                        drawLine(penna, Offset(size.width * 0.15f, size.height * 0.85f), Offset(size.width * 0.85f, size.height * 0.15f), 2.dp.toPx())
                    }
                },
            )
        }
    }
}

@Composable
private fun Casella(etichetta: String, valore: String, dettaglio: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(etichetta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valore, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(dettaglio, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
