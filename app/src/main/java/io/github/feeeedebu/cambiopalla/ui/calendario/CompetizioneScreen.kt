package io.github.feeeedebu.cambiopalla.ui.calendario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.Formato
import io.github.feeeedebu.cambiopalla.data.TipoCompetizione
import io.github.feeeedebu.cambiopalla.ui.comuni.DialogoConfermaEliminazione
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompetizioneScreen(
    stagioneId: Long,
    competizioneId: Long,
    onFatto: () -> Unit,
    vm: CompetizioneViewModel = viewModel(key = "competizione-$stagioneId-$competizioneId") {
        CompetizioneViewModel(database(), stagioneId, competizioneId)
    },
) {
    val m = vm.modulo
    var confermaElimina by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.nuova) "Nuova competizione" else "Competizione") },
                navigationIcon = {
                    IconButton(onClick = onFatto) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (!vm.nuova) {
                        IconButton(onClick = { confermaElimina = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Elimina competizione")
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
            Sezione("Tipo") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoCompetizione.entries.forEach { tipo ->
                        FilterChip(selected = m.tipo == tipo, onClick = { vm.scegliTipo(tipo) }, label = { Text(tipo.etichetta) })
                    }
                }
            }

            OutlinedTextField(
                value = m.nome,
                onValueChange = { v -> vm.aggiorna { copy(nome = v) } },
                label = { Text("Nome") },
                placeholder = { Text("es. Serie D girone B") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Partite ufficiali", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Se spento, le partite si possono escludere dai report.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = m.ufficiale, onCheckedChange = { v -> vm.aggiorna { copy(ufficiale = v) } })
            }

            Sezione("Formato delle partite") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Formato.entries.forEach { f ->
                        FilterChip(selected = m.formato == f, onClick = { vm.aggiorna { copy(formato = f) } }, label = { Text(f.etichetta) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    if (m.formato == Formato.SET_FISSI) {
                        CampoNumero("Set", m.setFissi, Modifier.weight(1f)) { v -> vm.aggiorna { copy(setFissi = v) } }
                    }
                    CampoNumero("Punti set", m.puntiSet, Modifier.weight(1f)) { v -> vm.aggiorna { copy(puntiSet = v) } }
                    if (m.formato != Formato.SET_FISSI) {
                        CampoNumero("Tie-break", m.puntiTieBreak, Modifier.weight(1f)) { v -> vm.aggiorna { copy(puntiTieBreak = v) } }
                    }
                }
                Text(
                    "Si potrà cambiare sulla singola partita.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Sezione("Convocati") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero("Massimo", m.maxConvocati, Modifier.weight(1f)) { v -> vm.aggiorna { copy(maxConvocati = v) } }
                    CampoNumero("Di cui liberi", m.maxLiberi, Modifier.weight(1f)) { v -> vm.aggiorna { copy(maxLiberi = v) } }
                }
                Text(
                    "Limiti del regolamento, controllati quando prepari la lista per una partita.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Sezione("Fasi o gironi") {
                m.fasi.forEach { riga ->
                    key(riga.chiave) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = riga.nome,
                                onValueChange = { vm.rinominaFase(riga.chiave, it) },
                                singleLine = true,
                                placeholder = { Text("es. Andata, Girone A, Play-off") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            )
                            IconButton(onClick = { vm.togliFase(riga.chiave) }, enabled = m.fasi.size > 1) {
                                Icon(Icons.Filled.Close, contentDescription = "Togli fase")
                            }
                        }
                    }
                }
                TextButton(onClick = vm::aggiungiFase) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("Aggiungi fase", modifier = Modifier.padding(start = 8.dp))
                }
                // Qui e non in cima: chi toglie una fase sta guardando questa parte del modulo.
                vm.errore?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (confermaElimina) {
        DialogoConfermaEliminazione(
            titolo = "Eliminare ${m.nome}?",
            messaggio = if (vm.partite > 0) {
                "Verranno cancellate anche le ${vm.partite} partite della competizione. L'operazione non si può annullare."
            } else {
                "L'operazione non si può annullare."
            },
            onConferma = { confermaElimina = false; vm.elimina(onFatto) },
            onAnnulla = { confermaElimina = false },
        )
    }
}

@Composable
private fun CampoNumero(etichetta: String, valore: String, modifier: Modifier, onCambia: (String) -> Unit) {
    OutlinedTextField(
        value = valore,
        onValueChange = { onCambia(it.filter(Char::isDigit).take(2)) },
        label = { Text(etichetta) },
        singleLine = true,
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
internal fun Sezione(titolo: String, contenuto: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titolo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        contenuto()
    }
}
