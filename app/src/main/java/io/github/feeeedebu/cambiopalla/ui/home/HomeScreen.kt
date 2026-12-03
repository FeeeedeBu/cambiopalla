package io.github.feeeedebu.cambiopalla.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import io.github.feeeedebu.cambiopalla.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.nomeStagioneSuggerito
import io.github.feeeedebu.cambiopalla.ui.comuni.DialogoNomeStagione
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.ui.comuni.dataOraBreve
import io.github.feeeedebu.cambiopalla.ui.comuni.database

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onApriStagioni: () -> Unit,
    onApriBackup: () -> Unit,
    onApriImpostazioni: () -> Unit,
    onApriRosa: (stagioneId: Long) -> Unit,
    onApriCalendario: (stagioneId: Long) -> Unit,
    onApriStatistiche: (stagioneId: Long) -> Unit,
    onScouting: (stagioneId: Long, partitaId: Long) -> Unit,
    vm: HomeViewModel = viewModel { HomeViewModel(database()) },
) {
    val stato by vm.stato.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(36.dp))
                },
                title = { Text("Cambio Palla") },
                actions = {
                    TextButton(onClick = onApriBackup) { Text("Backup") }
                    IconButton(onClick = onApriImpostazioni) { Icon(Icons.Filled.Settings, contentDescription = "Impostazioni") }
                },
            )
        },
    ) { padding ->
        when (val s = stato) {
            HomeStato.Caricamento -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            HomeStato.NessunaStagione -> PrimaStagione(padding, onCrea = vm::creaStagione)
            is HomeStato.ConStagione -> Riepilogo(s, padding, onApriStagioni, onApriRosa, onApriCalendario, onApriStatistiche, onScouting)
        }
    }
}

@Composable
private fun PrimaStagione(padding: PaddingValues, onCrea: (String) -> Unit) {
    var dialogo by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Benvenuto!", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Per iniziare crea la stagione, poi inserisci la rosa della squadra.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = { dialogo = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Crea la stagione")
        }
    }
    if (dialogo) {
        DialogoNomeStagione(
            titolo = "Nuova stagione",
            nomeIniziale = nomeStagioneSuggerito(),
            conferma = "Crea",
            onConferma = { onCrea(it); dialogo = false },
            onAnnulla = { dialogo = false },
        )
    }
}

@Composable
private fun Riepilogo(
    s: HomeStato.ConStagione,
    padding: PaddingValues,
    onApriStagioni: () -> Unit,
    onApriRosa: (Long) -> Unit,
    onApriCalendario: (Long) -> Unit,
    onApriStatistiche: (Long) -> Unit,
    onScouting: (Long, Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Scheda(
            etichetta = "Stagione",
            titolo = s.stagione.nome,
            dettaglio = "Tocca per cambiare o crearne una nuova",
            onClick = onApriStagioni,
        )
        Scheda(
            etichetta = "Rosa",
            titolo = if (s.giocatori == 0) "Nessun giocatore" else "${s.giocatori} giocatori",
            dettaglio = when {
                s.giocatori == 0 -> "Tocca per inserire i giocatori"
                else -> buildList {
                    add(if (s.liberi == 1) "1 libero" else "${s.liberi} liberi")
                    if (s.infortunati > 0) add("${s.infortunati} in infortunio")
                }.joinToString(" · ")
            },
            onClick = { onApriRosa(s.stagione.id) },
        )
        val prossima = s.prossima
        Scheda(
            etichetta = if (prossima != null) "Prossima partita" else "Calendario",
            titolo = when {
                prossima != null -> prossima.avversario
                s.partite == 0 -> "Nessuna partita"
                else -> "Tutte giocate"
            },
            dettaglio = when {
                prossima != null -> prossima.partita.inizio.dataOraBreve() +
                    (if (prossima.partita.inCasa) " · in casa" else " · in trasferta") +
                    (if (prossima.convocati > 0) "\n${prossima.convocati} convocati" else "\nConvocati da preparare")
                s.partite == 0 -> "Tocca per inserire competizioni e partite"
                else -> "Tocca per vedere il calendario"
            },
            onClick = { onApriCalendario(s.stagione.id) },
        )
        Scheda(
            etichetta = "Statistiche",
            titolo = "La stagione in numeri",
            dettaglio = "Partita dopo partita, giocatori, precedenti e confronto tra due partite",
            onClick = { onApriStatistiche(s.stagione.id) },
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { prossima?.let { onScouting(s.stagione.id, it.partita.id) } },
            enabled = prossima != null,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(if (prossima?.partita?.stato == StatoPartita.IN_CORSO) "Riprendi scouting" else "Inizia scouting")
        }
    }
}

@Composable
private fun Scheda(etichetta: String, titolo: String, dettaglio: String, onClick: (() -> Unit)?) {
    val contenuto: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(etichetta, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(titolo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(dettaglio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
        ) { contenuto() }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) { contenuto() }
    }
}
