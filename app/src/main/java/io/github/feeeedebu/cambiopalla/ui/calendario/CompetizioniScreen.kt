package io.github.feeeedebu.cambiopalla.ui.calendario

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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.CompetizioneConFasi
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class CompetizioniViewModel(db: CambioPallaDatabase, stagioneId: Long) : ViewModel() {
    val competizioni: StateFlow<List<CompetizioneConFasi>?> = db.calendario().competizioni(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompetizioniScreen(
    stagioneId: Long,
    onIndietro: () -> Unit,
    onApriCompetizione: (competizioneId: Long) -> Unit,
    vm: CompetizioniViewModel = viewModel(key = "competizioni-$stagioneId") {
        CompetizioniViewModel(database(), stagioneId)
    },
) {
    val competizioni by vm.competizioni.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Competizioni") },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onApriCompetizione(0L) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuova") },
            )
        },
    ) { padding ->
        val elenco = competizioni
        when {
            elenco == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            elenco.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Nessuna competizione", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Crea il campionato, le coppe, i tornei e una competizione \"Amichevoli\" " +
                        "per le partite non ufficiali.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(elenco, key = { it.competizione.id }) { voce ->
                    val c = voce.competizione
                    ListItem(
                        modifier = Modifier.clickable { onApriCompetizione(c.id) },
                        overlineContent = {
                            Text(if (c.ufficiale) c.tipo.etichetta else "${c.tipo.etichetta} · non ufficiale")
                        },
                        supportingContent = {
                            Text(
                                voce.fasiOrdinate.joinToString(" · ") { it.nome } + "\n" + c.descrizioneFormato,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    ) {
                        Text(c.nome, style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
