package io.github.feeeedebu.cambiopalla.ui.stagioni

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.Stagione
import io.github.feeeedebu.cambiopalla.data.nomeStagioneSuggerito
import io.github.feeeedebu.cambiopalla.ui.comuni.DialogoConfermaEliminazione
import io.github.feeeedebu.cambiopalla.ui.comuni.DialogoNomeStagione
import io.github.feeeedebu.cambiopalla.ui.comuni.database

private sealed interface DialogoStagioni {
    data object Nuova : DialogoStagioni
    data class Rinomina(val stagione: Stagione) : DialogoStagioni
    data class Elimina(val stagione: Stagione) : DialogoStagioni
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StagioniScreen(
    onIndietro: () -> Unit,
    vm: StagioniViewModel = viewModel { StagioniViewModel(database()) },
) {
    val stagioni by vm.stagioni.collectAsStateWithLifecycle()
    var dialogo by remember { mutableStateOf<DialogoStagioni?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stagioni") },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialogo = DialogoStagioni.Nuova },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuova stagione") },
            )
        },
    ) { padding ->
        val elenco = stagioni
        if (elenco == null) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(elenco, key = { it.id }) { stagione ->
                    RigaStagione(
                        stagione = stagione,
                        onScegli = { vm.rendiCorrente(stagione); onIndietro() },
                        onRinomina = { dialogo = DialogoStagioni.Rinomina(stagione) },
                        onElimina = { dialogo = DialogoStagioni.Elimina(stagione) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    when (val d = dialogo) {
        DialogoStagioni.Nuova -> DialogoNomeStagione(
            titolo = "Nuova stagione",
            nomeIniziale = nomeStagioneSuggerito(),
            conferma = "Crea",
            onConferma = { vm.crea(it); dialogo = null; onIndietro() },
            onAnnulla = { dialogo = null },
        )
        is DialogoStagioni.Rinomina -> DialogoNomeStagione(
            titolo = "Rinomina stagione",
            nomeIniziale = d.stagione.nome,
            conferma = "Salva",
            onConferma = { vm.rinomina(d.stagione, it); dialogo = null },
            onAnnulla = { dialogo = null },
        )
        is DialogoStagioni.Elimina -> DialogoConfermaEliminazione(
            titolo = "Eliminare la stagione ${d.stagione.nome}?",
            messaggio = "Verranno cancellati la rosa e tutti i dati della stagione. L'operazione non si può annullare.",
            onConferma = { vm.elimina(d.stagione); dialogo = null },
            onAnnulla = { dialogo = null },
        )
        null -> Unit
    }
}

@Composable
private fun RigaStagione(
    stagione: Stagione,
    onScegli: () -> Unit,
    onRinomina: () -> Unit,
    onElimina: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    ListItem(
        modifier = Modifier.clickable(onClick = onScegli),
        supportingContent = if (stagione.corrente) {
            { Text("Stagione corrente", color = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        leadingContent = if (stagione.corrente) {
            { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        trailingContent = {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Altre azioni")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Rinomina") }, onClick = { menu = false; onRinomina() })
                    DropdownMenuItem(
                        text = { Text("Elimina", color = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onElimina() },
                    )
                }
            }
        },
    ) {
        Text(stagione.nome, style = MaterialTheme.typography.titleMedium)
    }
}
