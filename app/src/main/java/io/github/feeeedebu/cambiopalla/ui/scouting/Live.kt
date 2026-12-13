package io.github.feeeedebu.cambiopalla.ui.scouting

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import io.github.feeeedebu.cambiopalla.data.CausaPunto
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Evento
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.Irregolarita
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.Squadra
import io.github.feeeedebu.cambiopalla.data.StatoSet
import io.github.feeeedebu.cambiopalla.data.Tema
import io.github.feeeedebu.cambiopalla.data.TipoEvento
import io.github.feeeedebu.cambiopalla.data.esito
import io.github.feeeedebu.cambiopalla.data.etichettaRotazione
import io.github.feeeedebu.cambiopalla.data.palleggioLoro
import io.github.feeeedebu.cambiopalla.data.postiDiGioco
import io.github.feeeedebu.cambiopalla.ui.comuni.NumeroMaglia
import io.github.feeeedebu.cambiopalla.ui.comuni.impostazioni
import io.github.feeeedebu.cambiopalla.ui.theme.LocalScouting
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTabellone
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTema
import io.github.feeeedebu.cambiopalla.ui.theme.angoli
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import kotlinx.coroutines.delay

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
    // In campo il libero prende il posto del centrale in seconda linea (se non è stato detto che non entra).
    val fuoriPerLibero = s.sostituitoDalLibero(ruoli)
    val conLibero = s.inCampoConLibero(ruoli)
    // Nei posti di gioco ogni giocatore sta dove gioca il suo ruolo; altrimenti nella zona della rotazione.
    // Chi fa il libero nel set gioca da libero anche se in rosa ha un altro ruolo.
    val campo = if (inPosti) {
        postiDiGioco(conLibero, ruoli + f.set.liberi.associateWith { Ruolo.LIBERO }, inRicezione = !s.battiamoNoi)
    } else {
        conLibero
    }
    var sceltaLibero by rememberSaveable { mutableStateOf(false) }
    var sceltaAvversario by rememberSaveable { mutableStateOf(false) }
    val zonaPalleggioLoro = palleggioLoro(f.set.palleggioLoro, s.rotazioniLoro)
    // La domanda su come è nato il punto sparisce da sola: se non interessa, non si deve chiudere a mano.
    val causa = vm.causaInAttesa
    LaunchedEffect(causa) {
        if (causa != null) {
            delay(10_000)
            vm.lasciaCausa()
        }
    }

    // In palestra lo schermo non deve spegnersi durante il set.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val tema = LocalTema.current
    val colori = LocalScouting.current
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        // Sui telefoni alti lo spazio c'è: il punteggio si legge meglio a colpo d'occhio.
        val grande = LocalConfiguration.current.screenHeightDp >= 800
        // I tabelloni con le lucine sono più alti: con lo schermo in orizzontale si usa la versione compatta.
        val conLucineGrande = grande && LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
        when (tema) {
            Tema.GIOVANILE -> Tabellone(avversario = vm.avversario, f = f, grande = grande, onIndietro = onIndietro)
            Tema.CAMPO -> TabelloneCampo(avversario = vm.avversario, f = f, grande = conLucineGrande, onIndietro = onIndietro)
            Tema.REFERTO -> TabelloneReferto(avversario = vm.avversario, f = f, grande = conLucineGrande, onIndietro = onIndietro)
        }
        // Uso a una mano: i comandi stanno in basso, vicino al pollice; lo spazio in più dei telefoni
        // alti resta sopra, sotto il tabellone, che si guarda soltanto.
        // Scorre solo se lo schermo è molto basso: i pulsanti dei punti in fondo restano sempre visibili.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            val altezzaCampo = altezzaCampo(maxHeight, conLibero = f.set.liberi.isNotEmpty())
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val rotazione = etichettaRotazione(s, ruoli)
                val faseGioco = if (s.battiamoNoi) "al servizio" else "in ricezione"
                val nota = if (inPosti) "posti di gioco" else "zone"
                val rotazioneLoro = zonaPalleggioLoro?.let { "Avv P$it" } ?: "Avv ?"
                if (tema == Tema.CAMPO) {
                    RigaRotazione(rotazione, faseGioco, nota, rotazioneLoro, onAvversario = { sceltaAvversario = true })
                    fun posti(riga: List<Int>) = riga.map { i ->
                        val id = campo[i]
                        val g = perId[id]
                        PostoInCampo(
                            giocatoreId = id,
                            numero = g?.numero?.toString() ?: "?",
                            nome = (g?.cognome ?: "") + (if (id == s.libero) " (L)" else ""),
                            libero = id == s.libero,
                            alServizio = id == s.alServizio,
                        )
                    }
                    CampoDallAlto(posti(ZONE_AVANTI), posti(ZONE_DIETRO), giocatore, altezzaCampo, onScelta = { vm.scegliGiocatore(it) })
                } else {
                    Rete(rotazione, faseGioco, nota, rotazioneLoro, onAvversario = { sceltaAvversario = true })
                    // Nel referto le caselle si toccano, come in una tabella.
                    val referto = tema == Tema.REFERTO
                    Column(verticalArrangement = Arrangement.spacedBy(if (referto) 0.dp else 6.dp)) {
                        listOf(ZONE_AVANTI, ZONE_DIETRO).forEach { riga ->
                            Row(horizontalArrangement = Arrangement.spacedBy(if (referto) 0.dp else 8.dp)) {
                                riga.forEach { i ->
                                    val id = campo[i]
                                    val g = perId[id]
                                    Casella(
                                        alto = null,
                                        numero = g?.numero?.toString() ?: "?",
                                        basso = (if (id == s.alServizio) "● " else "") + (g?.cognome ?: "") + (if (id == s.libero) " (L)" else ""),
                                        evidenziata = true,
                                        selezionata = id == giocatore,
                                        altezza = if (referto && !grande) 58 else 62,
                                        angolo = if (referto && !inPosti) ZONE_ROMANE[i] else null,
                                        modifier = Modifier.weight(1f),
                                        onClick = { vm.scegliGiocatore(id) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (f.set.liberi.isNotEmpty()) {
                    // Fuori dal campo, ma a portata di tocco: il centrale sostituito (se il libero stavolta non è
                    // entrato basta toccare lui) e i liberi che non sono in campo.
                    val fuori = listOfNotNull(fuoriPerLibero) + f.set.liberi.filter { it !in conLibero }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fuori.take(2).mapNotNull { perId[it] }.forEach { g ->
                            Casella(
                                alto = null,
                                numero = g.numero.toString(),
                                basso = g.cognome + if (g.giocatoreId in f.set.liberi) " (L)" else " (fuori)",
                                evidenziata = false,
                                selezionata = g.giocatoreId == giocatore,
                                altezza = 54,
                                modifier = Modifier.weight(1f),
                                onClick = { vm.scegliGiocatore(g.giocatoreId) },
                            )
                        }
                        repeat(2 - fuori.take(2).size) { Spacer(Modifier.weight(1f)) }
                        Casella(
                            // Due righe come le altre caselle: in tre il testo in basso non ci stava.
                            alto = null,
                            numero = if (s.liberoAutomatico) s.libero?.let { perId[it]?.numero?.toString() } ?: "–" else "–",
                            basso = if (s.liberoAutomatico) "Libero: entra" else "Libero: fuori",
                            evidenziata = s.liberoAutomatico,
                            altezza = 54,
                            modifier = Modifier.weight(0.8f),
                            onClick = { sceltaLibero = true },
                        )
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
                                shape = angoli(12.dp),
                                color = when (chi) {
                                    Squadra.NOI -> colori.noi
                                    Squadra.LORO -> colori.loro
                                    null -> colori.neutro
                                },
                                contentColor = when (chi) {
                                    Squadra.NOI -> colori.suNoi
                                    Squadra.LORO -> colori.suLoro
                                    null -> colori.suNeutro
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
            FilledTonalButton(shape = formaPulsante(), onClick = { dialogo = Dialogo.CAMBIO }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                TestoComando("Cambio ${s.sostituzioni}/$CAMBI_PER_SET")
            }
            FilledTonalButton(shape = formaPulsante(), onClick = { dialogo = Dialogo.TIMEOUT }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                // Negli altri temi i time-out si contano già dalle lucine del tabellone.
                TestoComando(if (tema == Tema.GIOVANILE) "Timeout ${s.timeoutNoi}–${s.timeoutLoro}" else "Timeout")
            }
            // I numeri per il time-out, senza lasciare lo scouting.
            FilledTonalButton(shape = formaPulsante(), onClick = { numeriAperti = true }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                TestoComando("Numeri")
            }
            // Correzioni: modificare un'azione passata o allineare il punteggio al referto.
            FilledTonalButton(shape = formaPulsante(), onClick = { onApriAzioni(f.set.id) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                TestoComando("Correzioni")
            }
        }
        if (causa != null) {
            CausaPuntoRiga(causa, onScelta = vm::impostaCausa, onChiudi = vm::lasciaCausa)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                OutlinedButton(shape = formaPulsante(), onClick = { vm.annulla(f.set) }, enabled = f.ultimo != null, modifier = Modifier.weight(1f).height(52.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("Annulla")
                }
                Button(
                    shape = formaPulsante(),
                    onClick = { vm.punto(f.set, Squadra.NOI, s) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Punto noi") }
                Button(
                    shape = formaPulsante(),
                    onClick = { vm.punto(f.set, Squadra.LORO, s) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colori.loro,
                        contentColor = colori.suLoro,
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

    if (sceltaLibero) {
        DialogoLibero(
            stato = s,
            liberi = f.set.liberi.mapNotNull { perId[it] },
            centrale = fuoriPerLibero?.let { perId[it] },
            onScelta = { id, entra -> vm.libero(f.set, id, entra); sceltaLibero = false },
            onAnnulla = { sceltaLibero = false },
        )
    }

    if (sceltaAvversario) {
        DialogoRotazioneLoro(
            attuale = zonaPalleggioLoro,
            onScelta = { zona -> vm.impostaPalleggioLoro(f.set, zona, s.rotazioniLoro); sceltaAvversario = false },
            onAnnulla = { sceltaAvversario = false },
        )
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

/** Il testo dei quattro comandi: sui telefoni stretti si rimpicciolisce, invece di perdere il conteggio. */
@Composable
private fun TestoComando(testo: String) {
    val misura = MaterialTheme.typography.labelLarge.fontSize
    Text(testo, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = misura, stepSize = 0.5.sp))
}

/** Dopo Punto noi / Punto loro: come è nato il punto, con un tocco; si può ignorare. */
@Composable
private fun CausaPuntoRiga(causa: CausaInAttesa, onScelta: (CausaPunto) -> Unit, onChiudi: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Come è nato il punto?", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onChiudi) { Text("Salta") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                causa.opzioni.forEach { c ->
                    AssistChip(onClick = { onScelta(c) }, label = { Text(c.etichetta) })
                }
            }
        }
    }
}

/** Dove è adesso il palleggiatore avversario: da lì si ricava la loro rotazione per tutto il set. */
@Composable
private fun DialogoRotazioneLoro(attuale: Int?, onScelta: (Int?) -> Unit, onAnnulla: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Rotazione avversaria") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "In che zona è adesso il loro palleggiatore? Da qui l'app lo segue da sola a ogni loro cambio palla.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = attuale == null, onClick = { onScelta(null) }, label = { Text("Non so") })
                    (1..6).forEach { z ->
                        FilterChip(selected = attuale == z, onClick = { onScelta(z) }, label = { Text("P$z") })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAnnulla) { Text("Chiudi") } },
    )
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
        shape = angoli(8.dp),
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

/**
 * Chi fa il libero da adesso in poi: un libero che entra da solo al posto del centrale in seconda linea,
 * oppure nessuno (per esempio se l'allenatore tiene in campo il centrale). Vale finché non si cambia.
 */
@Composable
private fun DialogoLibero(
    stato: StatoSet,
    liberi: List<ConvocatoInCampo>,
    centrale: ConvocatoInCampo?,
    onScelta: (liberoId: Long?, entra: Boolean) -> Unit,
    onAnnulla: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text("Libero") },
        text = {
            Column {
                Text(
                    "Il libero entra da solo al posto del centrale in seconda linea, tranne quando il centrale batte. " +
                        "La scelta vale da adesso in poi, finché non la cambi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                liberi.forEach { g ->
                    val attivo = stato.liberoAutomatico && stato.libero == g.giocatoreId
                    ListItem(
                        modifier = Modifier.clickable { onScelta(g.giocatoreId, true) },
                        leadingContent = { NumeroMaglia(g.numero) },
                        supportingContent = { Text(if (attivo) "in campo per i centrali (scelta attuale)" else "entra per i centrali") },
                    ) { Text("${g.cognome} ${g.nome}".trim(), fontWeight = if (attivo) FontWeight.Bold else FontWeight.Normal) }
                }
                ListItem(
                    modifier = Modifier.clickable { onScelta(stato.libero, false) },
                    supportingContent = {
                        Text(
                            if (!stato.liberoAutomatico) "scelta attuale"
                            else centrale?.let { "resta in campo ${it.numero} ${it.cognome}" } ?: "i centrali restano in campo",
                        )
                    },
                ) { Text("Il libero non entra", fontWeight = if (!stato.liberoAutomatico) FontWeight.Bold else FontWeight.Normal) }
            }
        },
        confirmButton = { TextButton(onClick = onAnnulla) { Text("Chiudi") } },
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
        TipoEvento.PUNTO_NOSTRO -> "punto nostro" + (e.causa?.let { " · ${it.etichetta.lowercase()}" } ?: "")
        TipoEvento.PUNTO_AVVERSARIO -> "punto avversario" + (e.causa?.let { " · ${it.etichetta.lowercase()}" } ?: "")
        TipoEvento.SOSTITUZIONE -> "cambio, esce ${nome(e.giocatoreId)}, entra ${nome(e.entraId)}"
        TipoEvento.TIMEOUT -> if (e.nostro == true) "timeout nostro" else "timeout avversario"
        TipoEvento.LIBERO -> if (e.nostro == false) "il libero non entra" else "libero in campo: ${nome(e.giocatoreId)}"
        TipoEvento.CORREZIONE -> "correzione: ${e.puntiNoi}–${e.puntiLoro}, " + (if (e.nostro == true) "battiamo noi" else "battono loro") +
            (e.rotazioni ?: 0).let { giri ->
                if (giri == 0) "" else ", ruotato di ${kotlin.math.abs(giri)} " + if (giri > 0) "avanti" else "indietro"
            }
    }
}
