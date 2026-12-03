package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.CausaPunto
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Evento
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.Squadra
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.data.StatoSet
import io.github.feeeedebu.cambiopalla.data.TipoEvento
import io.github.feeeedebu.cambiopalla.data.Valutazione
import io.github.feeeedebu.cambiopalla.data.calcolaSet
import io.github.feeeedebu.cambiopalla.data.cronologia
import io.github.feeeedebu.cambiopalla.data.partitaFinita
import io.github.feeeedebu.cambiopalla.data.punto
import io.github.feeeedebu.cambiopalla.data.puntiDelSet
import io.github.feeeedebu.cambiopalla.data.etichettaRotazione
import io.github.feeeedebu.cambiopalla.data.ruota
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un evento del set con il punteggio e le posizioni subito dopo. */
data class RigaAzione(val evento: Evento, val dopo: StatoSet)

data class AzioniSet(val set: SetPartita, val righe: List<RigaAzione>, val stato: StatoSet)

/**
 * Elenco delle azioni di un set, per correggerle: modificare o eliminare un evento qualsiasi
 * e allineare il punteggio al referto. Tutto si ricalcola dagli eventi.
 */
class AzioniViewModel(private val db: CambioPallaDatabase, private val partitaId: Long, private val setId: Long) : ViewModel() {

    private val scouting = db.scouting()

    val convocati: StateFlow<List<ConvocatoInCampo>> = scouting.convocati(partitaId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val competizione = flow { emit(db.calendario().competizioneDellaPartita(partitaId)) }

    val azioni: StateFlow<AzioniSet?> = combine(scouting.setPartita(setId), scouting.eventi(setId), competizione) { set, eventi, comp ->
        if (set == null || comp == null) return@combine null
        val passi = cronologia(set, eventi, comp.puntiDelSet(set.numero))
        AzioniSet(set, eventi.zip(passi, ::RigaAzione), passi.lastOrNull() ?: StatoSet.iniziale(set))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun modifica(e: Evento) = viewModelScope.launch {
        scouting.aggiornaEvento(e)
        aggiornaRisultato()
    }

    fun elimina(e: Evento) = viewModelScope.launch {
        scouting.eliminaEvento(e)
        aggiornaRisultato()
    }

    fun correggi(noi: Int, loro: Int, battiamoNoi: Boolean, rotazioni: Int) = viewModelScope.launch {
        scouting.inserisciEvento(
            Evento(
                setId = setId, tipo = TipoEvento.CORREZIONE,
                puntiNoi = noi, puntiLoro = loro, nostro = battiamoNoi, rotazioni = rotazioni,
            ),
        )
        aggiornaRisultato()
    }

    /**
     * Un set già chiuso tiene salvato il punteggio finale: dopo ogni correzione va riscritto,
     * e con lui lo stato della partita (un set girato può riaprirla o chiuderla).
     */
    private suspend fun aggiornaRisultato() {
        val set = scouting.setPartita(setId).first() ?: return
        if (!set.concluso) return
        val comp = db.calendario().competizioneDellaPartita(partitaId) ?: return
        val finale = calcolaSet(set, scouting.eventi(setId).first(), comp.puntiDelSet(set.numero))
        val corretto = set.copy(puntiNoi = finale.puntiNoi, puntiLoro = finale.puntiLoro)
        scouting.aggiornaSet(corretto)
        val (vinti, persi) = scouting.set(partitaId).first().map { if (it.id == setId) corretto else it }.risultato()
        scouting.impostaStato(partitaId, if (comp.partitaFinita(vinti, persi)) StatoPartita.CONCLUSA else StatoPartita.IN_CORSO)
    }
}

@Composable
fun AzioniScreen(
    partitaId: Long,
    setId: Long,
    onIndietro: () -> Unit,
    vm: AzioniViewModel = viewModel(key = "azioni-$setId") { AzioniViewModel(database(), partitaId, setId) },
) {
    val azioni by vm.azioni.collectAsStateWithLifecycle()
    val convocati by vm.convocati.collectAsStateWithLifecycle()
    val perId = convocati.associateBy { it.giocatoreId }
    var daModificare by remember { mutableStateOf<Evento?>(null) }
    var correzione by rememberSaveable { mutableStateOf(false) }
    val a = azioni

    Pagina(
        titolo = a?.let { "Set ${it.set.numero} · azioni" } ?: "Azioni",
        onIndietro = onIndietro,
        azioni = { if (a != null) TextButton(onClick = { correzione = true }) { Text("Correggi punteggio") } },
    ) { padding ->
        if (a == null) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Pagina
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Punteggio ${a.stato.puntiNoi} – ${a.stato.puntiLoro}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tocca un'azione per modificarla o eliminarla: punteggio, rotazioni e statistiche si ricalcolano.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (a.set.concluso && a.stato.vincitore == null) {
                        Text(
                            "Con queste correzioni il set non risulta finito: controlla il punteggio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (a.righe.isEmpty()) {
                item {
                    Text(
                        "Nessuna azione registrata in questo set.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            // Le più recenti in alto: di solito si corregge quello che è appena successo.
            items(a.righe.asReversed(), key = { it.evento.id }) { r ->
                RigaEvento(r, perId) { daModificare = r.evento }
                HorizontalDivider()
            }
        }
    }

    daModificare?.let { e ->
        DialogoModifica(
            e = e,
            convocati = convocati,
            perId = perId,
            onSalva = { vm.modifica(it); daModificare = null },
            onElimina = { vm.elimina(e); daModificare = null },
            onAnnulla = { daModificare = null },
        )
    }
    if (correzione && a != null) {
        DialogoCorrezione(
            stato = a.stato,
            perId = perId,
            onSalva = { noi, loro, servizio, giri -> vm.correggi(noi, loro, servizio, giri); correzione = false },
            onAnnulla = { correzione = false },
        )
    }
}

@Composable
private fun RigaEvento(r: RigaAzione, perId: Map<Long, ConvocatoInCampo>, onClick: () -> Unit) {
    val e = r.evento
    val chi = e.punto()
    val cambiaPunteggio = chi != null || e.tipo == TipoEvento.CORREZIONE
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Text(
                "${r.dopo.puntiNoi}–${r.dopo.puntiLoro}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (cambiaPunteggio) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.End,
                color = when {
                    chi == Squadra.NOI -> MaterialTheme.colorScheme.primary
                    chi == Squadra.LORO -> MaterialTheme.colorScheme.error
                    cambiaPunteggio -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.width(52.dp),
            )
        },
        supportingContent = when (chi) {
            Squadra.NOI -> ({ Text("Punto noi") })
            Squadra.LORO -> ({ Text("Punto loro") })
            null -> null
        },
    ) { Text(descrivi(e, perId).replaceFirstChar { it.uppercase() }) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoModifica(
    e: Evento,
    convocati: List<ConvocatoInCampo>,
    perId: Map<Long, ConvocatoInCampo>,
    onSalva: (Evento) -> Unit,
    onElimina: () -> Unit,
    onAnnulla: () -> Unit,
) {
    val elimina = @Composable {
        Row {
            TextButton(onClick = onElimina) { Text("Elimina", color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = onAnnulla) { Text("Annulla") }
        }
    }
    when (e.tipo) {
        TipoEvento.AZIONE -> {
            var giocatore by remember(e.id) { mutableStateOf(e.giocatoreId) }
            var fondamentale by remember(e.id) { mutableStateOf(e.fondamentale ?: Fondamentale.ATTACCO) }
            var valutazione by remember(e.id) { mutableStateOf<Valutazione?>(e.valutazione) }
            // L'elenco dei giocatori è lungo: si apre solo se serve cambiarlo.
            var sceltaGiocatore by remember(e.id) { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = onAnnulla,
                title = { Text("Modifica azione") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Etichetta("Giocatore")
                        if (sceltaGiocatore) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                convocati.forEach { g ->
                                    FilterChip(
                                        selected = g.giocatoreId == giocatore,
                                        onClick = { giocatore = g.giocatoreId; sceltaGiocatore = false },
                                        label = { Text("${g.numero} ${g.cognome}") },
                                    )
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    giocatore?.let { perId[it] }?.let { "${it.numero} ${it.cognome}" } ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { sceltaGiocatore = true }) { Text("Cambia") }
                            }
                        }
                        Etichetta("Fondamentale")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Fondamentale.entries.forEach { f ->
                                FilterChip(
                                    selected = f == fondamentale,
                                    onClick = {
                                        fondamentale = f
                                        if (valutazione?.let { f.descrizione(it) } == null) valutazione = null
                                    },
                                    label = { Text(f.breve) },
                                )
                            }
                        }
                        Etichetta("Valutazione")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            fondamentale.valutazioni().forEach { v ->
                                FilterChip(
                                    selected = v == valutazione,
                                    onClick = { valutazione = v },
                                    label = { Text("${v.simbolo} ${fondamentale.descrizione(v).orEmpty()}") },
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { onSalva(e.copy(giocatoreId = giocatore, fondamentale = fondamentale, valutazione = valutazione)) },
                        enabled = giocatore != null && valutazione != null,
                    ) { Text("Salva") }
                },
                dismissButton = elimina,
            )
        }
        TipoEvento.PUNTO_NOSTRO, TipoEvento.PUNTO_AVVERSARIO -> {
            val nostro = e.tipo == TipoEvento.PUNTO_NOSTRO
            var causa by rememberSaveable { mutableStateOf(e.causa) }
            AlertDialog(
                onDismissRequest = onAnnulla,
                title = { Text(if (nostro) "Punto noi" else "Punto loro") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Punto registrato senza un'azione di un giocatore. Come è nato?")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = causa == null, onClick = { causa = null }, label = { Text("Non indicato") })
                            CausaPunto.entries.filter { it.nostro == nostro }.forEach { c ->
                                FilterChip(selected = causa == c, onClick = { causa = c }, label = { Text(c.etichetta) })
                            }
                        }
                        // Girato all'altra squadra, la causa non vale più: si sceglie di nuovo.
                        TextButton(onClick = { onSalva(e.copy(tipo = if (nostro) TipoEvento.PUNTO_AVVERSARIO else TipoEvento.PUNTO_NOSTRO, causa = null)) }) {
                            Text(if (nostro) "Era loro: dai a loro" else "Era nostro: dai a noi")
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { onSalva(e.copy(causa = causa)) }) { Text("Salva") } },
                dismissButton = elimina,
            )
        }
        TipoEvento.SOSTITUZIONE, TipoEvento.TIMEOUT, TipoEvento.CORREZIONE, TipoEvento.LIBERO -> AlertDialog(
            onDismissRequest = onAnnulla,
            title = { Text("Eliminare?") },
            text = { Text(descrivi(e, perId).replaceFirstChar { it.uppercase() } + ".") },
            confirmButton = { TextButton(onClick = onElimina) { Text("Elimina", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = onAnnulla) { Text("Annulla") } },
        )
    }
}

@Composable
private fun Etichetta(testo: String) {
    Text(testo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
}

/** Punteggio, servizio e rotazione da impostare a mano, per esempio per tornare in pari con il referto. */
@Composable
private fun DialogoCorrezione(
    stato: StatoSet,
    perId: Map<Long, ConvocatoInCampo>,
    onSalva: (noi: Int, loro: Int, battiamoNoi: Boolean, rotazioni: Int) -> Unit,
    onAnnulla: () -> Unit,
) {
    var noi by rememberSaveable { mutableIntStateOf(stato.puntiNoi) }
    var loro by rememberSaveable { mutableIntStateOf(stato.puntiLoro) }
    var servizio by rememberSaveable { mutableStateOf(stato.battiamoNoi) }
    var giri by rememberSaveable { mutableIntStateOf(0) }
    val campo = stato.inCampo.ruota(giri)
    val cambiato = noi != stato.puntiNoi || loro != stato.puntiLoro || servizio != stato.battiamoNoi || Math.floorMod(giri, 6) != 0

    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Correggi punteggio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Per allinearti al referto. Se hai solo dimenticato uno scambio, usa invece Punto noi o Punto loro: " +
                        "servizio e rotazione seguono da soli.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Contatore("Noi", noi) { noi = it }
                Contatore("Loro", loro) { loro = it }
                Etichetta("Al servizio")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = servizio, onClick = { servizio = true }, label = { Text("Noi") })
                    FilterChip(selected = !servizio, onClick = { servizio = false }, label = { Text("Loro") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Etichetta("Rotazione") }
                    TextButton(onClick = { giri-- }) { Text("↺ Indietro") }
                    TextButton(onClick = { giri++ }) { Text("Avanti ↻") }
                }
                // Qui le zone restano quelle della rotazione: servono per allinearsi al referto.
                Rete(rotazione = etichettaRotazione(stato.copy(inCampo = campo, rotazioni = stato.rotazioni + giri), perId.mapValues { it.value.ruolo }))
                listOf(ZONE_AVANTI, ZONE_DIETRO).forEach { riga ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        riga.forEach { i ->
                            val g = perId[campo[i]]
                            Casella(
                                alto = null,
                                numero = g?.numero?.toString() ?: "?",
                                basso = g?.cognome.orEmpty(),
                                evidenziata = true,
                                altezza = 48,
                                modifier = Modifier.weight(1f),
                                onClick = {},
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSalva(noi, loro, servizio, giri) }, enabled = cambiato) { Text("Salva") } },
        dismissButton = { TextButton(onClick = onAnnulla) { Text("Annulla") } },
    )
}

@Composable
private fun Contatore(nome: String, valore: Int, onCambia: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(nome, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onCambia(valore - 1) }, enabled = valore > 0) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text(
            valore.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(56.dp),
        )
        FilledTonalIconButton(onClick = { onCambia(valore + 1) }) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}
