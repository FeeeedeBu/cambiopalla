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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.feeeedebu.cambiopalla.data.CAMBI_PER_SET
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Evento
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.Irregolarita
import io.github.feeeedebu.cambiopalla.data.Squadra
import io.github.feeeedebu.cambiopalla.data.StatoSet
import io.github.feeeedebu.cambiopalla.data.TipoEvento
import io.github.feeeedebu.cambiopalla.data.esito
import io.github.feeeedebu.cambiopalla.data.etichettaRotazione
import io.github.feeeedebu.cambiopalla.data.postiDiGioco
import io.github.feeeedebu.cambiopalla.ui.comuni.impostazioni
import io.github.feeeedebu.cambiopalla.ui.comuni.NumeroMaglia
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTabellone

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
    var numeriAperti by rememberSaveable { mutableStateOf(false) }
    // I numeri si ricalcolano a ogni azione mentre il pannello è aperto.
    LaunchedEffect(numeriAperti, f.ultimo?.id) { if (numeriAperti) vm.aggiornaNumeri(f.set) }
    val inPosti by impostazioni().postiDiGioco.collectAsStateWithLifecycle()
    val ruoli = remember(perId) { perId.mapValues { it.value.ruolo } }
    // Nei posti di gioco ogni giocatore sta dove gioca il suo ruolo; altrimenti nella zona della rotazione.
    val campo = if (inPosti) postiDiGioco(s.inCampo, ruoli, inRicezione = !s.battiamoNoi) else s.inCampo

    // In palestra lo schermo non deve spegnersi durante il set.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        // Sui telefoni alti lo spazio c'è: il punteggio si legge meglio a colpo d'occhio.
        val grande = LocalConfiguration.current.screenHeightDp >= 800
        Tabellone(avversario = vm.avversario, f = f, grande = grande, onIndietro = onIndietro)
        // Uso a una mano: i comandi stanno in basso, vicino al pollice; lo spazio in più dei telefoni
        // alti resta sopra, sotto il tabellone, che si guarda soltanto.
        // Scorre solo se lo schermo è molto basso: i pulsanti dei punti in fondo restano sempre visibili.
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Bottom) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Rete(
                    rotazione = etichettaRotazione(s, ruoli),
                    fase = if (s.battiamoNoi) "al servizio" else "in ricezione",
                    nota = if (inPosti) "posti di gioco" else "zone",
                )
                listOf(ZONE_AVANTI, ZONE_DIETRO).forEach { riga ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        riga.forEach { i ->
                            val id = campo[i]
                            val g = perId[id]
                            Casella(
                                alto = null,
                                numero = g?.numero?.toString() ?: "?",
                                basso = (if (id == s.alServizio) "● " else "") + (g?.cognome ?: ""),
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
                                    null -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = when (chi) {
                                    Squadra.NOI -> MaterialTheme.colorScheme.onPrimary
                                    Squadra.LORO -> MaterialTheme.colorScheme.onErrorContainer
                                    null -> MaterialTheme.colorScheme.onSurface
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

                Text(
                    if (f.ultimo == null) "Tocca un giocatore, poi la valutazione." else "Ultima: " + descrivi(f.ultimo, perId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        // Comandi meno frequenti, sopra quelli dei punti ma sempre alla portata del pollice.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
            FilledTonalButton(onClick = { dialogo = Dialogo.CAMBIO }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Cambio ${s.sostituzioni}/$CAMBI_PER_SET", maxLines = 1)
            }
            FilledTonalButton(onClick = { dialogo = Dialogo.TIMEOUT }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Timeout ${s.timeoutNoi}–${s.timeoutLoro}", maxLines = 1)
            }
            // I numeri per il time-out, senza lasciare lo scouting.
            FilledTonalButton(onClick = { numeriAperti = true }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Numeri", maxLines = 1)
            }
            // Correzioni: modificare un'azione passata o allineare il punteggio al referto.
            FilledTonalButton(onClick = { onApriAzioni(f.set.id) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Correzioni", maxLines = 1)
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
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) { Text("Punto loro") }
        }
    }

    when (dialogo) {
        Dialogo.CAMBIO -> DialogoCambio(
            stato = s,
            perId = perId,
            inCampo = s.inCampo.mapNotNull { perId[it] },
            panchina = convocati.filter { it.giocatoreId !in s.inCampo && it.giocatoreId !in f.set.liberi },
            onCambio = { esce, entra -> vm.sostituzione(f.set, esce, entra); dialogo = null },
            onAnnulla = { dialogo = null },
        )
        Dialogo.TIMEOUT -> AlertDialog(
            onDismissRequest = { dialogo = null },
            title = { Text("Timeout") },
            text = { Text("Chiamati finora: noi ${s.timeoutNoi}, loro ${s.timeoutLoro}.") },
            // Durante il time-out servono i numeri: il pannello si apre da solo.
            confirmButton = { TextButton(onClick = { vm.timeout(f.set, true); dialogo = null; numeriAperti = true }) { Text("Nostro") } },
            dismissButton = { TextButton(onClick = { vm.timeout(f.set, false); dialogo = null; numeriAperti = true }) { Text("Loro") } },
        )
        null -> {}
    }

    if (numeriAperti) {
        PannelloNumeri(vm.numeri, f.set.numero, perId, onChiudi = { numeriAperti = false })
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
    grande: Boolean,
    onIndietro: () -> Unit,
) {
    val s = f.stato
    val (vinti, persi) = f.setGiocati.risultato()
    val colori = LocalTabellone.current
    val chiaro = colori.testo
    Surface(color = colori.sfondo, contentColor = chiaro, shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = if (grande) 16.dp else 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Esci dallo scouting") }
                Text(
                    "Set ${f.set.numero} (set $vinti–$persi) · $avversario",
                    style = if (grande) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Punteggio("NOI", s.puntiNoi, alServizio = s.battiamoNoi, grande, Modifier.weight(1f), Alignment.Start)
                Text("–", style = if (grande) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium)
                Punteggio("LORO", s.puntiLoro, alServizio = !s.battiamoNoi, grande, Modifier.weight(1f), Alignment.End)
            }
        }
    }
}

@Composable
private fun Punteggio(nome: String, punti: Int, alServizio: Boolean, grande: Boolean, modifier: Modifier, allineamento: Alignment.Horizontal) {
    Row(modifier, horizontalArrangement = if (allineamento == Alignment.Start) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        val etichetta = @Composable { Text(if (alServizio) "● $nome" else nome, style = if (grande) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge) }
        val numero = @Composable {
            Text(
                punti.toString(),
                style = if (grande) MaterialTheme.typography.displayLarge.copy(fontSize = 76.sp, lineHeight = 84.sp)
                else MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = LocalTabellone.current.numeri,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        if (allineamento == Alignment.Start) { etichetta(); numero() } else { numero(); etichetta() }
    }
}

@Composable
private fun Scelta(testo: String, selezionata: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selezionata) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selezionata) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.height(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(testo, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
    }
}

@Composable
private fun DialogoCambio(
    stato: StatoSet,
    inCampo: List<ConvocatoInCampo>,
    panchina: List<ConvocatoInCampo>,
    perId: Map<Long, ConvocatoInCampo>,
    onCambio: (esce: Long, entra: Long) -> Unit,
    onAnnulla: () -> Unit,
) {
    var esce by rememberSaveable { mutableStateOf<Long?>(null) }
    var daConfermare by rememberSaveable { mutableStateOf<Long?>(null) }
    fun nome(id: Long) = perId[id]?.let { "${it.numero} ${it.cognome}" } ?: "?"
    val fuori = esce
    val irregolare = daConfermare

    if (fuori != null && irregolare != null) {
        val motivo = stato.irregolarita(fuori, irregolare)
        AlertDialog(
            onDismissRequest = { daConfermare = null },
            title = { Text("Cambio non regolare") },
            text = {
                Text(
                    "${motivo?.let { spiega(it, fuori, irregolare, ::nome) }.orEmpty()}\n\n" +
                        "Registralo comunque se è un cambio eccezionale (per infortunio) o se nel vostro campionato " +
                        "valgono regole diverse.",
                )
            },
            confirmButton = { TextButton(onClick = { onCambio(fuori, irregolare) }) { Text("Registra comunque") } },
            dismissButton = { TextButton(onClick = { daConfermare = null }) { Text("Indietro") } },
        )
        return
    }

    val finiti = stato.sostituzioni >= CAMBI_PER_SET
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text(if (fuori == null) "Chi esce?" else "Chi entra al posto di ${nome(fuori)}?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    if (finiti) "Avete già fatto tutti i $CAMBI_PER_SET cambi del set." else "Cambi fatti: ${stato.sostituzioni} di $CAMBI_PER_SET.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (finiti) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (fuori == null) {
                    inCampo.forEach { g ->
                        val compagno = stato.compagno(g.giocatoreId)
                        val rientrato = compagno != null && stato.scambi(g.giocatoreId, compagno) >= 2
                        val nota = when {
                            compagno == null -> null
                            rientrato -> "cambio e rientro già fatti"
                            else -> "può uscire solo per ${nome(compagno)}"
                        }
                        RigaCambio(g, nota, regolare = !rientrato) { esce = g.giocatoreId }
                    }
                } else {
                    stato.compagno(fuori)?.let { c ->
                        Text(
                            if (stato.scambi(fuori, c) >= 2) "${nome(fuori)} ha già fatto cambio e rientro: può uscire solo per un cambio eccezionale."
                            else "${nome(fuori)} può uscire solo per far rientrare ${nome(c)}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (panchina.isEmpty()) Text("Nessun giocatore in panchina.")
                    // Prima chi può entrare secondo il regolamento.
                    panchina.map { it to stato.irregolarita(fuori, it.giocatoreId) }
                        .sortedBy { (_, motivo) -> motivo != null }
                        .forEach { (g, motivo) ->
                            val nota = when (motivo) {
                                is Irregolarita.EntraSoloPer -> "può rientrare solo al posto di ${nome(motivo.compagno)}"
                                is Irregolarita.GiaRientrato -> if (motivo.giocatore == g.giocatoreId) "cambio e rientro già fatti" else null
                                else -> null
                            }
                            RigaCambio(g, nota, regolare = motivo == null) {
                                if (motivo == null) onCambio(fuori, g.giocatoreId) else daConfermare = g.giocatoreId
                            }
                        }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAnnulla) { Text("Annulla") } },
        dismissButton = { if (fuori != null) TextButton(onClick = { esce = null }) { Text("Indietro") } },
    )
}

@Composable
private fun RigaCambio(g: ConvocatoInCampo, nota: String?, regolare: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).alpha(if (regolare) 1f else 0.5f),
        leadingContent = { NumeroMaglia(g.numero) },
        supportingContent = {
            Text(listOfNotNull(g.ruolo.etichetta, nota).joinToString(" · "))
        },
    ) { Text(g.cognome) }
}

private fun spiega(motivo: Irregolarita, esce: Long, entra: Long, nome: (Long) -> String) = when (motivo) {
    Irregolarita.CambiFiniti -> "In questo set avete già fatto $CAMBI_PER_SET cambi."
    is Irregolarita.EsceSoloPer -> "${nome(esce)} è entrato al posto di ${nome(motivo.compagno)}: può uscire solo per farlo rientrare."
    is Irregolarita.EntraSoloPer -> "${nome(entra)} può rientrare solo al posto di ${nome(motivo.compagno)}."
    is Irregolarita.GiaRientrato -> "${nome(motivo.giocatore)} e ${nome(motivo.compagno)} hanno già fatto cambio e rientro in questo set."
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
