package io.github.feeeedebu.cambiopalla.ui.rosa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.StatoGiocatore
import io.github.feeeedebu.cambiopalla.ui.comuni.DialogoConfermaEliminazione
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GiocatoreScreen(
    stagioneId: Long,
    giocatoreId: Long,
    onFatto: () -> Unit,
    vm: GiocatoreViewModel = viewModel(key = "giocatore-$stagioneId-$giocatoreId") {
        GiocatoreViewModel(database(), stagioneId, giocatoreId)
    },
) {
    val rosa by vm.rosa.collectAsStateWithLifecycle()
    var confermaElimina by rememberSaveable { mutableStateOf(false) }
    val m = vm.modulo

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.nuovo) "Nuovo giocatore" else "Giocatore") },
                navigationIcon = {
                    IconButton(onClick = onFatto) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (!vm.nuovo) {
                        IconButton(onClick = { confermaElimina = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Elimina giocatore")
                        }
                    }
                    // Sempre visibile: sui telefoni piccoli il fondo del modulo resta sotto la tastiera.
                    Button(
                        shape = formaPulsante(),
                        onClick = { vm.salva(onFatto) },
                        enabled = m.valido,
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Text("Salva")
                    }
                },
            )
        },
    ) { padding ->
        if (!vm.pronto) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = m.cognome,
                onValueChange = { v -> vm.aggiorna { copy(cognome = v) } },
                label = { Text("Cognome") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = m.nome,
                onValueChange = { v -> vm.aggiorna { copy(nome = v) } },
                label = { Text("Nome") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            )
            val doppione = vm.numeroGiaUsatoDa(rosa)
            OutlinedTextField(
                value = m.numero,
                onValueChange = { v -> vm.aggiorna { copy(numero = v.filter(Char::isDigit).take(2)) } },
                label = { Text("Numero abituale") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                supportingText = {
                    Text(
                        if (doppione != null) {
                            "Il ${m.numero} è anche di ${doppione.nomeCompleto}: va bene, ma in partita i numeri dovranno essere diversi."
                        } else {
                            "Proposto in convocazione, si può cambiare a ogni partita."
                        },
                    )
                },
            )

            Sezione("Ruolo") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Ruolo.entries.forEach { ruolo ->
                        FilterChip(
                            selected = m.ruolo == ruolo,
                            onClick = { vm.aggiorna { copy(ruolo = ruolo) } },
                            label = { Text(ruolo.etichetta) },
                        )
                    }
                }
            }

            Sezione("Stato") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatoGiocatore.entries.forEach { stato ->
                        FilterChip(
                            selected = m.stato == stato,
                            onClick = { vm.aggiorna { copy(stato = stato) } },
                            label = { Text(stato.etichetta) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = m.note,
                onValueChange = { v -> vm.aggiorna { copy(note = v) } },
                label = { Text("Note") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            if (!m.valido) {
                Text(
                    "Per salvare servono almeno cognome e ruolo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confermaElimina && !vm.eliminabile) {
        AlertDialog(
            onDismissRequest = { confermaElimina = false },
            title = { Text("Non si può eliminare") },
            text = {
                Text(
                    "${m.cognome} ha già giocato partite registrate con lo scouting. Per toglierlo dalla rosa " +
                        "scegli lo stato \"Fuori squadra\": le sue statistiche restano.",
                )
            },
            confirmButton = { TextButton(onClick = { confermaElimina = false }) { Text("Ho capito") } },
        )
    } else if (confermaElimina) {
        DialogoConfermaEliminazione(
            titolo = "Eliminare ${m.cognome}?",
            messaggio = "Il giocatore verrà tolto dalla rosa. Se ha solo lasciato la squadra, " +
                "scegli lo stato \"Fuori squadra\" invece di eliminarlo.",
            onConferma = { confermaElimina = false; vm.elimina(onFatto) },
            onAnnulla = { confermaElimina = false },
        )
    }
}

@Composable
private fun Sezione(titolo: String, contenuto: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titolo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        contenuto()
    }
}
