package io.github.feeeedebu.cambiopalla.ui.rosa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.Giocatore
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.StatoGiocatore
import io.github.feeeedebu.cambiopalla.ui.comuni.NumeroMaglia
import io.github.feeeedebu.cambiopalla.ui.comuni.database

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RosaScreen(
    stagioneId: Long,
    onIndietro: () -> Unit,
    onApriGiocatore: (giocatoreId: Long) -> Unit,
    vm: RosaViewModel = viewModel(key = "rosa-$stagioneId") { RosaViewModel(database(), stagioneId) },
) {
    val rosa by vm.rosa.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rosa") },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onApriGiocatore(0L) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Aggiungi") },
            )
        },
    ) { padding ->
        val elenco = rosa
        when {
            elenco == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            elenco.isEmpty() -> RosaVuota(Modifier.padding(padding))
            else -> ElencoRosa(elenco, PaddingValues(bottom = 96.dp), Modifier.padding(padding), onApriGiocatore)
        }
    }
}

@Composable
private fun RosaVuota(modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Nessun giocatore", style = MaterialTheme.typography.titleLarge)
        Text(
            "Aggiungi i giocatori della stagione con ruolo e numero abituale. " +
                "Il numero di maglia potrai cambiarlo a ogni partita.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ElencoRosa(
    rosa: List<Giocatore>,
    contentPadding: PaddingValues,
    modifier: Modifier,
    onApriGiocatore: (Long) -> Unit,
) {
    val (inRosa, usciti) = rosa.partition { it.stato != StatoGiocatore.USCITO }
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Text(
                text = riepilogo(inRosa),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(inRosa, key = { it.id }) { g ->
            RigaGiocatore(g, onClick = { onApriGiocatore(g.id) })
            HorizontalDivider()
        }
        if (usciti.isNotEmpty()) {
            item {
                Text(
                    text = "Fuori squadra",
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(usciti, key = { it.id }) { g ->
                RigaGiocatore(g, onClick = { onApriGiocatore(g.id) })
                HorizontalDivider()
            }
        }
    }
}

private fun riepilogo(inRosa: List<Giocatore>): String = buildList {
    add(if (inRosa.size == 1) "1 giocatore" else "${inRosa.size} giocatori")
    Ruolo.entries.forEach { ruolo ->
        val n = inRosa.count { it.ruolo == ruolo }
        if (n > 0) add("$n ${ruolo.sigla}")
    }
}.joinToString(" · ")

@Composable
private fun RigaGiocatore(g: Giocatore, onClick: () -> Unit) {
    val uscito = g.stato == StatoGiocatore.USCITO
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { NumeroMaglia(g.numeroAbituale, attenuato = uscito) },
        supportingContent = {
            val testo = if (g.stato == StatoGiocatore.ATTIVO) g.ruolo.etichetta else "${g.ruolo.etichetta} · ${g.stato.etichetta}"
            Text(
                testo,
                color = if (g.stato == StatoGiocatore.INFORTUNATO) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Text(g.nomeCompleto, style = MaterialTheme.typography.titleMedium)
    }
}
