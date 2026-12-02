package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Evento
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.Squadra
import io.github.feeeedebu.cambiopalla.data.TipoEvento
import io.github.feeeedebu.cambiopalla.data.esito
import io.github.feeeedebu.cambiopalla.ui.comuni.NumeroMaglia

private enum class Dialogo { CAMBIO, TIMEOUT }

@Composable
internal fun Live(
    vm: ScoutingViewModel,
    f: FaseScouting.Live,
    convocati: List<ConvocatoInCampo>,
    perId: Map<Long, ConvocatoInCampo>,
    onIndietro: () -> Unit,
    onApriAzioni: (setId: Long) -> Unit,
) {
    val s = f.stato
    val giocatore = vm.giocatoreScelto ?: s.giocatoreProposto
    val fondamentale = vm.fondamentaleScelto ?: s.fondamentaleProposto
    var dialogo by rememberSaveable { mutableStateOf<Dialogo?>(null) }

    // In palestra lo schermo non deve spegnersi durante il set.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Tabellone(
            avversario = vm.avversario,
            f = f,
            onIndietro = onIndietro,
            onCambio = { dialogo = Dialogo.CAMBIO },
            onTimeout = { dialogo = Dialogo.TIMEOUT },
        )
        // Scorre solo se lo schermo è molto basso: i pulsanti dei punti in fondo restano sempre visibili.
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Rete()
            listOf(ZONE_AVANTI, ZONE_DIETRO).forEach { riga ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    riga.forEach { i ->
                        val id = s.inCampo[i]
                        val g = perId[id]
                        Casella(
                            alto = null,
                            numero = g?.numero?.toString() ?: "?",
                            basso = (if (i == 0 && s.battiamoNoi) "● " else "") + (g?.cognome ?: ""),
                            evidenziata = true,
                            selezionata = id == giocatore,
                            altezza = 62,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.scegliGiocatore(id) },
                        )
                    }
                }
            }
            val liberi = f.set.liberi.mapNotNull { perId[it] }
            if (liberi.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    liberi.forEach { g ->
                        Casella(
                            alto = null,
                            numero = g.numero.toString(),
                            basso = "${g.cognome} (L)",
                            evidenziata = false,
                            selezionata = g.giocatoreId == giocatore,
                            altezza = 54,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.scegliGiocatore(g.giocatoreId) },
                        )
                    }
                    if (liberi.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Fondamentale.entries.forEach { fo ->
                    Scelta(fo.breve, selezionata = fo == fondamentale, modifier = Modifier.weight(1f)) { vm.scegliFondamentale(fo) }
                }
            }

            fondamentale.valutazioni().chunked(3).forEach { riga ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    riga.forEach { v ->
                        val chi = esito(fondamentale, v)
                        Surface(
                            onClick = { giocatore?.let { vm.azione(f.set, it, fondamentale, v) } },
                            enabled = giocatore != null,
                            shape = RoundedCornerShape(12.dp),
                            color = when (chi) {
                                Squadra.NOI -> MaterialTheme.colorScheme.primary
                                Squadra.LORO -> MaterialTheme.colorScheme.errorContainer
                                null -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = when (chi) {
                                Squadra.NOI -> MaterialTheme.colorScheme.onPrimary
                                Squadra.LORO -> MaterialTheme.colorScheme.onErrorContainer
                                null -> MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.weight(1f).height(54.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(v.simbolo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    fondamentale.descrizione(v).orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    repeat(3 - riga.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (f.ultimo == null) "Tocca un giocatore, poi la valutazione." else "Ultima: " + descrivi(f.ultimo, perId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                // Correzioni: modificare un'azione passata o allineare il punteggio al referto.
                TextButton(onClick = { onApriAzioni(f.set.id) }) { Text("Azioni e correzioni") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                OutlinedButton(onClick = { vm.annulla(f.set) }, enabled = f.ultimo != null, modifier = Modifier.weight(1f).height(52.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("Annulla")
                }
                Button(
                    onClick = { vm.punto(f.set, Squadra.NOI) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Punto noi") }
                Button(
                    onClick = { vm.punto(f.set, Squadra.LORO) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Punto loro") }
        }
    }

    when (dialogo) {
        Dialogo.CAMBIO -> DialogoCambio(
            inCampo = s.inCampo.mapNotNull { perId[it] },
            panchina = convocati.filter { it.giocatoreId !in s.inCampo && it.giocatoreId !in f.set.liberi },
            onCambio = { esce, entra -> vm.sostituzione(f.set, esce, entra); dialogo = null },
            onAnnulla = { dialogo = null },
        )
        Dialogo.TIMEOUT -> AlertDialog(
            onDismissRequest = { dialogo = null },
            title = { Text("Timeout") },
            text = { Text("Chiamati finora: noi ${s.timeoutNoi}, loro ${s.timeoutLoro}.") },
            confirmButton = { TextButton(onClick = { vm.timeout(f.set, true); dialogo = null }) { Text("Nostro") } },
            dismissButton = { TextButton(onClick = { vm.timeout(f.set, false); dialogo = null }) { Text("Loro") } },
        )
        null -> {}
    }

    s.vincitore?.let { chi ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(if (chi == Squadra.NOI) "Set vinto" else "Set perso") },
            text = { Text("Set ${f.set.numero} finito ${s.puntiNoi} – ${s.puntiLoro}. Chiudere il set?") },
            confirmButton = { TextButton(onClick = { vm.chiudiSet(f) }) { Text("Chiudi set") } },
            dismissButton = { TextButton(onClick = { vm.annulla(f.set) }) { Text("Annulla ultimo punto") } },
        )
    }
}

@Composable
private fun Tabellone(
    avversario: String,
    f: FaseScouting.Live,
    onIndietro: () -> Unit,
    onCambio: () -> Unit,
    onTimeout: () -> Unit,
) {
    val s = f.stato
    val (vinti, persi) = f.setGiocati.risultato()
    val chiaro = MaterialTheme.colorScheme.onPrimary
    Surface(color = MaterialTheme.colorScheme.primary, contentColor = chiaro) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Esci dallo scouting") }
                Text(
                    "Set ${f.set.numero} (set $vinti–$persi) · $avversario",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCambio) { Text("Cambio ${s.sostituzioni}", color = chiaro) }
                TextButton(onClick = onTimeout) { Text("T.O. ${s.timeoutNoi}–${s.timeoutLoro}", color = chiaro) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Punteggio("NOI", s.puntiNoi, alServizio = s.battiamoNoi, Modifier.weight(1f), Alignment.Start)
                Text("–", style = MaterialTheme.typography.headlineMedium)
                Punteggio("LORO", s.puntiLoro, alServizio = !s.battiamoNoi, Modifier.weight(1f), Alignment.End)
            }
        }
    }
}

@Composable
private fun Punteggio(nome: String, punti: Int, alServizio: Boolean, modifier: Modifier, allineamento: Alignment.Horizontal) {
    Row(modifier, horizontalArrangement = if (allineamento == Alignment.Start) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        val etichetta = @Composable { Text(if (alServizio) "● $nome" else nome, style = MaterialTheme.typography.labelLarge) }
        val numero = @Composable {
            Text(punti.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
        }
        if (allineamento == Alignment.Start) { etichetta(); numero() } else { numero(); etichetta() }
    }
}

@Composable
private fun Scelta(testo: String, selezionata: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selezionata) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selezionata) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.height(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(testo, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
    }
}

@Composable
private fun DialogoCambio(
    inCampo: List<ConvocatoInCampo>,
    panchina: List<ConvocatoInCampo>,
    onCambio: (esce: Long, entra: Long) -> Unit,
    onAnnulla: () -> Unit,
) {
    var esce by rememberSaveable { mutableStateOf<Long?>(null) }
    val elenco = if (esce == null) inCampo else panchina
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text(if (esce == null) "Chi esce?" else "Chi entra?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (elenco.isEmpty()) Text("Nessun giocatore in panchina.")
                elenco.forEach { g ->
                    ListItem(
                        modifier = Modifier.clickable {
                            val fuori = esce
                            if (fuori == null) esce = g.giocatoreId else onCambio(fuori, g.giocatoreId)
                        },
                        leadingContent = { NumeroMaglia(g.numero) },
                        supportingContent = { Text(g.ruolo.etichetta) },
                    ) { Text(g.cognome) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAnnulla) { Text("Annulla") } },
    )
}

internal fun descrivi(e: Evento?, perId: Map<Long, ConvocatoInCampo>): String {
    fun nome(id: Long?) = id?.let { perId[it] }?.let { "${it.numero} ${it.cognome}" } ?: "?"
    return when (e?.tipo) {
        null -> "nessuna azione nel set"
        TipoEvento.AZIONE -> {
            val f = e.fondamentale!!
            val v = e.valutazione!!
            "${nome(e.giocatoreId)} · ${f.etichetta} ${v.simbolo} ${f.descrizione(v).orEmpty()}"
        }
        TipoEvento.PUNTO_NOSTRO -> "punto nostro"
        TipoEvento.PUNTO_AVVERSARIO -> "punto avversario"
        TipoEvento.SOSTITUZIONE -> "cambio, esce ${nome(e.giocatoreId)}, entra ${nome(e.entraId)}"
        TipoEvento.TIMEOUT -> if (e.nostro == true) "timeout nostro" else "timeout avversario"
        TipoEvento.CORREZIONE -> "correzione: ${e.puntiNoi}–${e.puntiLoro}, " + (if (e.nostro == true) "battiamo noi" else "battono loro") +
            (e.rotazioni ?: 0).let { giri ->
                if (giri == 0) "" else ", ruotato di ${kotlin.math.abs(giri)} " + if (giri > 0) "avanti" else "indietro"
            }
    }
}
