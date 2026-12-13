package io.github.feeeedebu.cambiopalla.ui.comuni

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import io.github.feeeedebu.cambiopalla.CambioPallaApp
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Impostazioni
import io.github.feeeedebu.cambiopalla.data.Vibratore
import io.github.feeeedebu.cambiopalla.ui.theme.pillola

/** Il database dell'app, da usare negli initializer dei ViewModel. */
fun CreationExtras.database(): CambioPallaDatabase =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CambioPallaApp).database

/** La vibrazione, da usare negli initializer dei ViewModel. */
fun CreationExtras.vibratore(): Vibratore =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CambioPallaApp).vibratore

/** La vibrazione, per le schermate. */
@Composable
fun vibratore(): Vibratore = (LocalContext.current.applicationContext as CambioPallaApp).vibratore

/** Le preferenze dell'app, lette dalle schermate. */
@Composable
fun impostazioni(): Impostazioni = (LocalContext.current.applicationContext as CambioPallaApp).impostazioni

/** Dialogo con un campo di testo, per creare o rinominare una stagione. */
@Composable
fun DialogoNomeStagione(
    titolo: String,
    nomeIniziale: String,
    conferma: String,
    onConferma: (String) -> Unit,
    onAnnulla: () -> Unit,
) {
    var nome by rememberSaveable { mutableStateOf(nomeIniziale) }
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text(titolo) },
        text = {
            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it },
                label = { Text("Nome della stagione") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConferma(nome.trim()) }, enabled = nome.isNotBlank()) { Text(conferma) }
        },
        dismissButton = { TextButton(onClick = onAnnulla) { Text("Annulla") } },
    )
}

/** Conferma per le operazioni che cancellano dati. */
@Composable
fun DialogoConfermaEliminazione(
    titolo: String,
    messaggio: String,
    onConferma: () -> Unit,
    onAnnulla: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text(titolo) },
        text = { Text(messaggio) },
        confirmButton = {
            TextButton(onClick = onConferma) {
                Text("Elimina", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onAnnulla) { Text("Annulla") } },
    )
}

/** Numero di maglia in un cerchio; "–" se il giocatore non ha un numero abituale. */
@Composable
fun NumeroMaglia(numero: Int?, modifier: Modifier = Modifier, attenuato: Boolean = false) {
    Surface(
        modifier = modifier.size(44.dp),
        shape = pillola(),
        color = if (attenuato) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
        contentColor = if (attenuato) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = numero?.toString() ?: "–",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
