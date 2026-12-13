package io.github.feeeedebu.cambiopalla.ui.backup

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import io.github.feeeedebu.cambiopalla.CambioPallaApp
import io.github.feeeedebu.cambiopalla.data.ContenutoBackup
import io.github.feeeedebu.cambiopalla.data.EsitoVerifica
import io.github.feeeedebu.cambiopalla.data.NOME_DATABASE
import io.github.feeeedebu.cambiopalla.data.esportaBackup
import io.github.feeeedebu.cambiopalla.data.nomeFileBackup
import io.github.feeeedebu.cambiopalla.data.preparaRipristino
import io.github.feeeedebu.cambiopalla.data.ripristina
import io.github.feeeedebu.cambiopalla.ui.comuni.dataOraBreve
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFERENZE = "backup"
private const val ULTIMO = "ultimo"

private fun Context.app() = applicationContext as CambioPallaApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onIndietro: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferenze = remember { context.getSharedPreferences(PREFERENZE, Context.MODE_PRIVATE) }
    var ultimo by remember { mutableStateOf(preferenze.getLong(ULTIMO, 0L)) }
    var messaggio by remember { mutableStateOf<String?>(null) }
    var daRipristinare by remember { mutableStateOf<Pair<File, ContenutoBackup>?>(null) }

    fun segnaBackup() {
        val ora = System.currentTimeMillis()
        preferenze.edit { putLong(ULTIMO, ora) }
        ultimo = ora
    }

    val salva = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            messaggio = try {
                withContext(Dispatchers.IO) { esportaBackup(context, context.app().database, uri) }
                segnaBackup()
                "Backup salvato."
            } catch (e: Exception) {
                "Backup non riuscito: ${e.message}"
            }
        }
    }

    val apri = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val (file, esito) = withContext(Dispatchers.IO) { preparaRipristino(context, uri) }
            when (esito) {
                is EsitoVerifica.Valido -> daRipristinare = file to esito.contenuto
                is EsitoVerifica.NonValido -> messaggio = esito.motivo
            }
        }
    }

    fun condividi() {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val cartella = File(context.cacheDir, "backup").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
                    File(cartella, nomeFileBackup()).also { f ->
                        context.app().database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
                        context.getDatabasePath(NOME_DATABASE).copyTo(f, overwrite = true)
                    }
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.report", file)
                val invio = Intent(Intent.ACTION_SEND)
                    .setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, "Backup Cambio Palla")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(invio, "Condividi il backup"))
                segnaBackup()
            } catch (e: Exception) {
                messaggio = "Backup non riuscito: ${e.message}"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup") },
                navigationIcon = {
                    IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "I dati di Cambio Palla restano solo su questo telefono. Fai un backup ogni tanto (per esempio dopo ogni " +
                    "partita): se il telefono si rompe o lo cambi, con il file di backup ritrovi stagioni, rosa, partite e scouting.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                if (ultimo == 0L) "Nessun backup fatto finora." else "Ultimo backup: ${ultimo.dataOraBreve()}",
                style = MaterialTheme.typography.titleSmall,
                color = if (ultimo == 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Button(shape = formaPulsante(), onClick = { salva.launch(nomeFileBackup()) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Salva backup su file")
            }
            OutlinedButton(shape = formaPulsante(), onClick = ::condividi, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Invia backup (Drive, email…)")
            }
            Text(
                "Il file contiene i dati dei giocatori, spesso minorenni: tienilo per te o condividilo solo con lo staff.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.padding(top = 12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ripristina", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Sostituisce tutti i dati attuali con quelli del backup. Prima viene salvata una copia dei dati " +
                            "di adesso nella memoria dell'app.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(shape = formaPulsante(), onClick = { apri.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Scegli un file di backup")
                    }
                }
            }
            messaggio?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
        }
    }

    daRipristinare?.let { (file, c) ->
        AlertDialog(
            onDismissRequest = { daRipristinare = null; file.delete() },
            title = { Text("Ripristinare il backup?") },
            text = {
                Text(
                    "Il backup contiene ${quanti(c.stagioni, "stagione", "stagioni")}, ${quanti(c.giocatori, "giocatore", "giocatori")}, " +
                        "${quanti(c.partite, "partita", "partite")} e ${quanti(c.eventi, "azione registrata", "azioni registrate")}.\n\n" +
                        "Tutti i dati attuali verranno sostituiti e l'app si riavvierà.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    daRipristinare = null
                    scope.launch {
                        withContext(Dispatchers.IO) { ripristina(context, context.app().database, file) }
                        riavvia(context)
                    }
                }) { Text("Ripristina", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { daRipristinare = null; file.delete() }) { Text("Annulla") } },
        )
    }
}

/** Riapre l'app da capo: il database è stato sostituito e va riaperto. */
private fun riavvia(context: Context) {
    val avvio = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    avvio.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    context.startActivity(avvio)
    Runtime.getRuntime().exit(0)
}

private fun quanti(n: Int, uno: String, tanti: String) = if (n == 1) "1 $uno" else "$n $tanti"
