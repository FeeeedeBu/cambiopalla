package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.Tema
import io.github.feeeedebu.cambiopalla.ui.comuni.NumeroMaglia
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.comuni.vibratore
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTema
import io.github.feeeedebu.cambiopalla.ui.theme.angoli
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import io.github.feeeedebu.cambiopalla.ui.theme.pillola

/** Ordine delle zone come si vedono dal fondo del nostro campo: rete in alto. */
internal val ZONE_AVANTI = listOf(3, 2, 1) // indici di zona 4, 3, 2
internal val ZONE_DIETRO = listOf(4, 5, 0) // indici di zona 5, 6, 1

/** Le zone in numeri romani, come sul referto; indice 0 = zona 1. */
internal val ZONE_ROMANE = listOf("I", "II", "III", "IV", "V", "VI")

@Composable
fun ScoutingScreen(
    partitaId: Long,
    onIndietro: () -> Unit,
    onApriConvocati: () -> Unit,
    onApriReport: () -> Unit,
    onApriAzioni: (setId: Long) -> Unit,
    vm: ScoutingViewModel = viewModel(key = "scouting-$partitaId") { ScoutingViewModel(database(), partitaId, vibratore()::vibra) },
) {
    val fase by vm.fase.collectAsStateWithLifecycle()
    val convocati by vm.convocati.collectAsStateWithLifecycle()
    val perId = convocati.associateBy { it.giocatoreId }

    when (val f = fase) {
        FaseScouting.Caricamento -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        FaseScouting.SenzaConvocati -> Pagina("Scouting", onIndietro) { padding ->
            Messaggio(
                padding,
                "Prima i convocati",
                "Per lo scouting servono i convocati con i numeri di maglia di questa partita.",
                "Prepara i convocati",
                onApriConvocati,
            )
        }
        is FaseScouting.Formazione -> Formazione(vm, f, convocati, perId, onIndietro, onApriReport, onApriAzioni)
        is FaseScouting.Live -> Live(vm, f, convocati, perId, onIndietro, onApriAzioni)
        is FaseScouting.Finita -> Pagina("Partita finita", onIndietro) { padding ->
            Risultato(padding, vm.avversario, f.set, onIndietro, onApriReport, onApriAzioni)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Pagina(
    titolo: String,
    onIndietro: () -> Unit,
    azioni: @Composable () -> Unit = {},
    contenuto: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titolo) },
                navigationIcon = {
                    IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                },
                actions = { azioni() },
            )
        },
        content = contenuto,
    )
}

@Composable
private fun Messaggio(padding: PaddingValues, titolo: String, testo: String, pulsante: String, onPulsante: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titolo, style = MaterialTheme.typography.titleLarge)
        Text(testo, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(shape = formaPulsante(), onClick = onPulsante) { Text(pulsante) }
    }
}

// --- Formazione di partenza ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Formazione(
    vm: ScoutingViewModel,
    f: FaseScouting.Formazione,
    convocati: List<ConvocatoInCampo>,
    perId: Map<Long, ConvocatoInCampo>,
    onIndietro: () -> Unit,
    onApriReport: () -> Unit,
    onApriAzioni: (setId: Long) -> Unit,
) {
    var zonaDaScegliere by rememberSaveable { mutableStateOf<Int?>(null) }

    Pagina(
        titolo = "Set ${f.numero} · formazione",
        onIndietro = onIndietro,
        azioni = {
            // Tra un set e l'altro: il riepilogo dei set giocati.
            if (f.precedente != null) TextButton(onClick = onApriReport) { Text("Report") }
            Button(shape = formaPulsante(), onClick = { vm.iniziaSet(f.numero) }, enabled = vm.formazioneCompleta, modifier = Modifier.padding(end = 8.dp)) {
                Text("Inizia")
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (f.precedente == null) "Tocca una zona per scegliere chi parte lì. In zona 1 c'è chi batte."
                else "Proposta la formazione di partenza del set ${f.precedente.numero}: tocca una zona per cambiarla.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // I set già giocati, con il punteggio e la possibilità di correggerli.
            f.giocati.forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Set ${p.numero}   ${p.puntiNoi} – ${p.puntiLoro}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onApriAzioni(p.id) }) { Text("Correggi") }
                }
            }
            // La rotazione di partenza: P + zona del palleggiatore, appena ce n'è uno solo in campo.
            val palleggiatori = vm.zone.withIndex().filter { (_, id) -> id?.let { perId[it] }?.ruolo == Ruolo.PALLEGGIATORE }
            Rete(rotazione = palleggiatori.singleOrNull()?.let { "P${it.index + 1}" })
            listOf(ZONE_AVANTI, ZONE_DIETRO).forEach { riga ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    riga.forEach { i ->
                        val g = vm.zone[i]?.let { perId[it] }
                        Casella(
                            alto = "Zona ${i + 1}",
                            numero = g?.numero?.toString() ?: "+",
                            basso = g?.cognome ?: "Scegli",
                            evidenziata = g != null,
                            modifier = Modifier.weight(1f),
                            onClick = { zonaDaScegliere = i },
                        )
                    }
                }
            }

            Text("Libero", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            val candidatiLiberi = convocati.filter { it.libero || it.giocatoreId in vm.liberi }
            if (candidatiLiberi.isEmpty()) {
                Text("Nessun libero tra i convocati.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidatiLiberi.forEach { g ->
                        FilterChip(
                            selected = g.giocatoreId in vm.liberi,
                            onClick = { vm.cambiaLibero(g.giocatoreId) },
                            label = { Text("${g.numero} ${g.cognome}") },
                        )
                    }
                }
            }

            Text("Rotazione avversaria", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                "In che zona parte il loro palleggiatore? Facoltativo: si può indicare anche durante il set.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vm.palleggioLoro == null, onClick = { vm.palleggioLoro = null }, label = { Text("Non so") })
                (1..6).forEach { z ->
                    FilterChip(selected = vm.palleggioLoro == z, onClick = { vm.palleggioLoro = z }, label = { Text("P$z") })
                }
            }

            Text("Primo servizio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vm.battiamoNoi, onClick = { vm.scegliServizio(true) }, label = { Text("Battiamo noi") })
                FilterChip(selected = !vm.battiamoNoi, onClick = { vm.scegliServizio(false) }, label = { Text("Battono loro") })
            }
        }
    }

    zonaDaScegliere?.let { i ->
        val inCampo = vm.zone
        AlertDialog(
            onDismissRequest = { zonaDaScegliere = null },
            title = { Text("Zona ${i + 1}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    convocati.filter { !it.libero }.forEach { g ->
                        val zonaAttuale = inCampo.indexOf(g.giocatoreId)
                        ListItem(
                            modifier = Modifier.clickable { vm.assegnaZona(i, g.giocatoreId); zonaDaScegliere = null },
                            leadingContent = { NumeroMaglia(g.numero, attenuato = zonaAttuale >= 0) },
                            supportingContent = {
                                Text(if (zonaAttuale >= 0) "${g.ruolo.etichetta} · ora in zona ${zonaAttuale + 1}" else g.ruolo.etichetta)
                            },
                        ) { Text(g.cognome, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { zonaDaScegliere = null }) { Text("Chiudi") } },
        )
    }
}

/** La rete sopra il campo; a sinistra la rotazione (es. "P1") e la fase, a destra una nota e la rotazione avversaria. */
@Composable
internal fun Rete(
    rotazione: String? = null,
    fase: String? = null,
    nota: String? = null,
    avversario: String? = null,
    onAvversario: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            Text(
                "RETE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            if (rotazione != null) {
                Row(Modifier.align(Alignment.CenterStart).padding(bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = pillola(),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(rotazione, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp))
                    }
                    if (fase != null) {
                        Text(
                            fase,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
            Row(Modifier.align(Alignment.CenterEnd).padding(bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (nota != null) {
                    Text(nota, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (avversario != null) {
                    Surface(
                        onClick = onAvversario,
                        shape = pillola(),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(start = 6.dp),
                    ) {
                        Text(avversario, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp))
                    }
                }
            }
        }
        HorizontalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.primary)
    }
}

/** Una casella del campo: zona o giocatore, con numero grande al centro; [angolo] è una nota in alto a sinistra. */
@Composable
internal fun Casella(
    alto: String?,
    numero: String,
    basso: String,
    evidenziata: Boolean,
    modifier: Modifier = Modifier,
    selezionata: Boolean = false,
    altezza: Int = 76,
    angolo: String? = null,
    onClick: () -> Unit,
) {
    val referto = LocalTema.current == Tema.REFERTO
    val colore = when {
        selezionata -> MaterialTheme.colorScheme.tertiary
        // Riquadri bianchi da compilare; grigio chi è fuori dal campo.
        referto && evidenziata -> MaterialTheme.colorScheme.surfaceContainerLowest
        evidenziata -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Surface(
        onClick = onClick,
        shape = angoli(12.dp),
        border = if (referto) BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline) else null,
        color = colore,
        contentColor = if (selezionata) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.height(altezza.dp),
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (alto != null) Text(alto, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(numero, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(basso, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (angolo != null) {
            // Nel suo riquadro il testo resta piccolo: a tutta casella coprirebbe numero e nome ai lettori di schermo.
            Box {
                Text(angolo, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 6.dp, top = 3.dp))
            }
        }
    }
}

// --- Fine partita ---

@Composable
private fun Risultato(
    padding: PaddingValues,
    avversario: String,
    set: List<SetPartita>,
    onIndietro: () -> Unit,
    onApriReport: () -> Unit,
    onApriAzioni: (setId: Long) -> Unit,
) {
    val (vinti, persi) = set.risultato()
    Column(
        Modifier.fillMaxSize().padding(padding).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (vinti > persi) "Vittoria" else if (vinti < persi) "Sconfitta" else "Pareggio", style = MaterialTheme.typography.titleLarge)
        Text("$vinti – $persi", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
        Text("contro $avversario", color = MaterialTheme.colorScheme.onSurfaceVariant)
        set.filter { it.concluso }.forEach {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Set ${it.numero}   ${it.puntiNoi} – ${it.puntiLoro}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onApriAzioni(it.id) }) { Text("Correggi") }
            }
        }
        Button(shape = formaPulsante(), onClick = onApriReport, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Report e condivisione") }
        TextButton(onClick = onIndietro, modifier = Modifier.fillMaxWidth()) { Text("Fatto") }
    }
}
