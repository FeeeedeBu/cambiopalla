package io.github.feeeedebu.cambiopalla.ui.convocazioni

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.OrigineLista
import io.github.feeeedebu.cambiopalla.data.RigaConvocato
import io.github.feeeedebu.cambiopalla.data.StatoGiocatore
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvocazioniScreen(
    stagioneId: Long,
    partitaId: Long,
    onFatto: () -> Unit,
    onApriRosa: () -> Unit,
    vm: ConvocazioniViewModel = viewModel(key = "convocazioni-$partitaId") {
        ConvocazioniViewModel(database(), stagioneId, partitaId)
    },
) {
    val salvabile = vm.verifica.ok

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Convocati") },
                navigationIcon = {
                    IconButton(onClick = onFatto) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    Button(
                        shape = formaPulsante(),
                        onClick = { vm.salva(onFatto) },
                        enabled = vm.pronto && salvabile,
                        modifier = Modifier.padding(end = 8.dp),
                    ) { Text("Salva") }
                },
            )
        },
    ) { padding ->
        if (!vm.pronto) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        if (vm.righe.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Rosa vuota", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Per convocare servono i giocatori: inseriscili nella rosa della stagione.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(shape = formaPulsante(), onClick = onApriRosa) { Text("Vai alla rosa") }
            }
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            // Fisso in cima: il motivo per cui "Salva" è spento deve restare visibile mentre si scorre.
            Conteggio(vm)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Intestazione(vm)
                ElencoGiocatori(vm)
            }
        }
    }
}

@Composable
private fun ElencoGiocatori(vm: ConvocazioniViewModel) {
    val verifica = vm.verifica
    Column {
        Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = { vm.tutti(true) }) { Text("Tutti i disponibili") }
            TextButton(onClick = { vm.tutti(false) }) { Text("Nessuno") }
        }
        HorizontalDivider()
        vm.righe.forEach { riga ->
            key(riga.giocatore.id) {
                RigaGiocatore(
                    riga = riga,
                    numeroDoppio = riga.convocato && riga.numeroValido in verifica.numeriDoppi,
                    onCambia = { trasforma -> vm.cambia(riga.giocatore.id, trasforma) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun Conteggio(vm: ConvocazioniViewModel) {
    val v = vm.verifica
    Surface(
        color = if (v.ok) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                "${v.convocati} di ${vm.maxConvocati} convocati · ${v.liberi} di ${vm.maxLiberi} liberi",
                style = MaterialTheme.typography.titleSmall,
            )
            v.problemi.forEach { Text(it, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun Intestazione(vm: ConvocazioniViewModel) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(vm.titolo, style = MaterialTheme.typography.titleMedium)
        Text(vm.sottotitolo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        run {
            val nota = when (vm.origine) {
                OrigineLista.SALVATA -> null
                OrigineLista.ALTRA_PARTITA -> "Proposti i convocati e i numeri della partita più vicina: controlla e salva."
                OrigineLista.ROSA -> "Proposti tutti i disponibili con il numero abituale: controlla e salva."
            }
            if (nota != null) Text(nota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RigaGiocatore(
    riga: RigaConvocato,
    numeroDoppio: Boolean,
    onCambia: (RigaConvocato.() -> RigaConvocato) -> Unit,
) {
    val g = riga.giocatore
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCambia { copy(convocato = !convocato) } }
            .padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = riga.convocato, onCheckedChange = { v -> onCambia { copy(convocato = v) } })
        OutlinedTextField(
            value = riga.numero,
            onValueChange = { v -> onCambia { copy(numero = v.filter(Char::isDigit).take(2)) } },
            enabled = riga.convocato,
            isError = riga.convocato && (numeroDoppio || riga.numeroValido == null),
            singleLine = true,
            placeholder = { Text("N°") },
            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.width(64.dp),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                g.nomeCompleto,
                style = MaterialTheme.typography.bodyLarge,
                color = if (riga.convocato) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val dettaglio = if (g.stato == StatoGiocatore.ATTIVO) g.ruolo.etichetta else "${g.ruolo.etichetta} · ${g.stato.etichetta}"
            Text(
                dettaglio,
                style = MaterialTheme.typography.bodySmall,
                color = if (g.stato == StatoGiocatore.ATTIVO) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        }
        if (riga.convocato) {
            FilterChip(
                selected = riga.libero,
                onClick = { onCambia { copy(libero = !libero) } },
                label = { Text("Libero") },
            )
        }
    }
}
