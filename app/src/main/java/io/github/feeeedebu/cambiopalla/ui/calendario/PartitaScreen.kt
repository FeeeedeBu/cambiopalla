package io.github.feeeedebu.cambiopalla.ui.calendario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.ui.comuni.DialogoConfermaEliminazione
import io.github.feeeedebu.cambiopalla.ui.comuni.breve
import io.github.feeeedebu.cambiopalla.ui.comuni.dataDaMillisUtc
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.comuni.lunga
import io.github.feeeedebu.cambiopalla.ui.comuni.millisUtc
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PartitaScreen(
    stagioneId: Long,
    partitaId: Long,
    onFatto: () -> Unit,
    onApriConvocati: () -> Unit,
    onScouting: () -> Unit,
    vm: PartitaViewModel = viewModel(key = "partita-$stagioneId-$partitaId") {
        PartitaViewModel(database(), stagioneId, partitaId)
    },
) {
    val competizioni by vm.competizioni.collectAsStateWithLifecycle()
    val avversari by vm.avversari.collectAsStateWithLifecycle()
    val convocati by vm.convocati.collectAsStateWithLifecycle()
    val m = vm.modulo
    var sceltaData by rememberSaveable { mutableStateOf(false) }
    var sceltaOra by rememberSaveable { mutableStateOf(false) }
    var confermaElimina by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.nuova) "Nuova partita" else "Partita") },
                navigationIcon = {
                    IconButton(onClick = onFatto) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (!vm.nuova) {
                        IconButton(onClick = { confermaElimina = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Elimina partita")
                        }
                    }
                    Button(shape = formaPulsante(), onClick = { vm.salva(onFatto) }, enabled = m.valido, modifier = Modifier.padding(end = 8.dp)) {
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
            if (!vm.nuova) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Convocati", style = MaterialTheme.typography.labelLarge)
                            Text(
                                if (convocati == 0) "Lista da preparare" else "$convocati giocatori",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Button(shape = formaPulsante(), onClick = onApriConvocati) { Text(if (convocati == 0) "Prepara" else "Modifica") }
                    }
                }
                if (convocati > 0) {
                    Button(shape = formaPulsante(), onClick = onScouting, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(
                            when (m.stato) {
                                StatoPartita.IN_CORSO -> "Riprendi scouting"
                                StatoPartita.CONCLUSA -> "Risultato dello scouting"
                                else -> "Inizia scouting"
                            },
                        )
                    }
                }
            }
            Sezione("Competizione") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    competizioni.forEach { c ->
                        FilterChip(
                            selected = m.competizioneId == c.competizione.id,
                            onClick = { vm.scegliCompetizione(c) },
                            label = { Text(c.competizione.nome) },
                        )
                    }
                }
            }
            val fasi = competizioni.firstOrNull { it.competizione.id == m.competizioneId }?.fasiOrdinate.orEmpty()
            if (fasi.size > 1) {
                Sezione("Fase") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fasi.forEach { f ->
                            FilterChip(
                                selected = m.faseId == f.id,
                                onClick = { vm.aggiorna { copy(faseId = f.id) } },
                                label = { Text(f.nome) },
                            )
                        }
                    }
                }
            }

            Column {
                OutlinedTextField(
                    value = m.avversario,
                    onValueChange = { v -> vm.aggiorna { copy(avversario = v) } },
                    label = { Text("Avversario") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                )
                // Suggerimenti dall'archivio della stagione: evita doppioni scritti in modo diverso.
                val testo = m.avversario.trim()
                val suggeriti = avversari
                    .filter { testo.isNotEmpty() && it.nome.contains(testo, ignoreCase = true) && !it.nome.equals(testo, ignoreCase = true) }
                    .take(4)
                if (suggeriti.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggeriti.forEach { a ->
                            SuggestionChip(onClick = { vm.aggiorna { copy(avversario = a.nome) } }, label = { Text(a.nome) })
                        }
                    }
                }
            }

            Sezione("Data e ora") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(shape = formaPulsante(), onClick = { sceltaData = true }, modifier = Modifier.weight(2f).height(56.dp)) {
                        Text(m.data.lunga())
                    }
                    OutlinedButton(shape = formaPulsante(), onClick = { sceltaOra = true }, modifier = Modifier.weight(1f).height(56.dp)) {
                        Text(m.ora.breve())
                    }
                }
            }

            Sezione("Campo") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = m.inCasa, onClick = { vm.aggiorna { copy(inCasa = true) } }, label = { Text("In casa") })
                    FilterChip(selected = !m.inCasa, onClick = { vm.aggiorna { copy(inCasa = false) } }, label = { Text("In trasferta") })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = m.luogo,
                    onValueChange = { v -> vm.aggiorna { copy(luogo = v) } },
                    label = { Text("Palestra") },
                    singleLine = true,
                    modifier = Modifier.weight(2f),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                OutlinedTextField(
                    value = m.giornata,
                    onValueChange = { v -> vm.aggiorna { copy(giornata = v.filter(Char::isDigit).take(2)) } },
                    label = { Text("Giornata") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            Sezione("Stato") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // "In corso" lo imposterà lo scouting live.
                    listOf(StatoPartita.PROGRAMMATA, StatoPartita.RINVIATA, StatoPartita.CONCLUSA).forEach { s ->
                        FilterChip(selected = m.stato == s, onClick = { vm.aggiorna { copy(stato = s) } }, label = { Text(s.etichetta) })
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
                    "Per salvare servono competizione e avversario.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (sceltaData) {
        val stato = rememberDatePickerState(initialSelectedDateMillis = m.data.millisUtc())
        DatePickerDialog(
            onDismissRequest = { sceltaData = false },
            confirmButton = {
                TextButton(onClick = {
                    stato.selectedDateMillis?.let { ms -> vm.aggiorna { copy(data = ms.dataDaMillisUtc()) } }
                    sceltaData = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { sceltaData = false }) { Text("Annulla") } },
        ) {
            DatePicker(state = stato)
        }
    }

    if (sceltaOra) {
        val stato = rememberTimePickerState(initialHour = m.ora.hour, initialMinute = m.ora.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { sceltaOra = false },
            title = { Text("Ora d'inizio") },
            text = { TimePicker(state = stato) },
            confirmButton = {
                TextButton(onClick = {
                    vm.aggiorna { copy(ora = LocalTime.of(stato.hour, stato.minute)) }
                    sceltaOra = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { sceltaOra = false }) { Text("Annulla") } },
        )
    }

    if (confermaElimina) {
        DialogoConfermaEliminazione(
            titolo = "Eliminare la partita?",
            messaggio = "${m.avversario}, ${m.data.lunga()}. L'operazione non si può annullare.",
            onConferma = { confermaElimina = false; vm.elimina(onFatto) },
            onAnnulla = { confermaElimina = false },
        )
    }
}
