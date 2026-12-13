package io.github.feeeedebu.cambiopalla.ui.calendario

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.CompetizioneConFasi
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.data.TipoCompetizione
import io.github.feeeedebu.cambiopalla.data.VocePartita
import io.github.feeeedebu.cambiopalla.ui.comuni.dataOraBreve
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class CalendarioViewModel(db: CambioPallaDatabase, stagioneId: Long) : ViewModel() {
    val partite: StateFlow<List<VocePartita>?> = db.calendario().calendario(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val competizioni: StateFlow<List<CompetizioneConFasi>?> = db.calendario().competizioni(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioScreen(
    stagioneId: Long,
    onIndietro: () -> Unit,
    onApriCompetizioni: () -> Unit,
    onNuovaCompetizione: () -> Unit,
    onApriPartita: (partitaId: Long) -> Unit,
    onImporta: () -> Unit,
    vm: CalendarioViewModel = viewModel(key = "calendario-$stagioneId") { CalendarioViewModel(database(), stagioneId) },
) {
    val partite by vm.partite.collectAsStateWithLifecycle()
    val competizioni by vm.competizioni.collectAsStateWithLifecycle()
    var filtro by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendario") },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    TextButton(onClick = onImporta) { Text("Importa") }
                    TextButton(onClick = onApriCompetizioni) { Text("Competizioni") }
                },
            )
        },
        floatingActionButton = {
            if (!competizioni.isNullOrEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onApriPartita(0L) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Partita") },
                )
            }
        },
    ) { padding ->
        val elenco = partite
        val comp = competizioni
        when {
            elenco == null || comp == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            comp.isEmpty() -> Messaggio(
                Modifier.padding(padding),
                titolo = "Prima le competizioni",
                testo = "Ogni partita appartiene a una competizione: crea il campionato, " +
                    "le coppe o le amichevoli, poi inserisci le partite.",
                pulsante = "Crea competizione",
                onPulsante = onNuovaCompetizione,
            )
            elenco.isEmpty() -> Messaggio(
                Modifier.padding(padding),
                titolo = "Nessuna partita",
                testo = "Inserisci le partite della stagione con il pulsante in basso.",
            )
            else -> {
                val filtrate = elenco.filter { filtro == null || it.competizioneId == filtro }
                val (giocate, daGiocare) = filtrate.partition { it.partita.stato == StatoPartita.CONCLUSA }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    if (comp.size > 1) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(selected = filtro == null, onClick = { filtro = null }, label = { Text("Tutte") })
                                comp.forEach { c ->
                                    FilterChip(
                                        selected = filtro == c.competizione.id,
                                        onClick = { filtro = c.competizione.id },
                                        label = { Text(c.competizione.nome) },
                                    )
                                }
                            }
                        }
                    }
                    if (daGiocare.isNotEmpty()) {
                        item { Intestazione("Da giocare") }
                        items(daGiocare, key = { it.partita.id }) { RigaPartita(it, mostraCompetizione = comp.size > 1) { onApriPartita(it.partita.id) } }
                    }
                    if (giocate.isNotEmpty()) {
                        item { Intestazione("Giocate") }
                        items(giocate.asReversed(), key = { it.partita.id }) {
                            RigaPartita(it, mostraCompetizione = comp.size > 1) { onApriPartita(it.partita.id) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Intestazione(testo: String) {
    Text(
        testo,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun RigaPartita(v: VocePartita, mostraCompetizione: Boolean, onClick: () -> Unit) {
    val p = v.partita
    val dettagli = buildList {
        if (mostraCompetizione || v.tipo == TipoCompetizione.AMICHEVOLE) add(v.competizione)
        add(v.fase)
        p.giornata?.let { add("G$it") }
        add(if (p.inCasa) "In casa" else "In trasferta")
        when {
            p.stato == StatoPartita.IN_CORSO -> add("In corso, set ${v.setVinti}–${v.setPersi}")
            v.setVinti + v.setPersi > 0 -> add(if (v.setVinti > v.setPersi) "Vinta ${v.setVinti}–${v.setPersi}" else "Persa ${v.setVinti}–${v.setPersi}")
            v.convocati > 0 -> add("${v.convocati} convocati")
        }
    }.joinToString(" · ")
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        overlineContent = {
            Text(
                if (p.stato == StatoPartita.RINVIATA) "${p.inizio.dataOraBreve()} · RINVIATA" else p.inizio.dataOraBreve(),
                color = if (p.stato == StatoPartita.RINVIATA) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        supportingContent = { Text(dettagli, color = MaterialTheme.colorScheme.onSurfaceVariant) },
    ) {
        Text(v.avversario, style = MaterialTheme.typography.titleMedium)
    }
    HorizontalDivider()
}

@Composable
private fun Messaggio(
    modifier: Modifier,
    titolo: String,
    testo: String,
    pulsante: String? = null,
    onPulsante: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titolo, style = MaterialTheme.typography.titleLarge)
        Text(testo, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (pulsante != null) {
            Button(shape = formaPulsante(), onClick = onPulsante, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(pulsante) }
        }
    }
}
