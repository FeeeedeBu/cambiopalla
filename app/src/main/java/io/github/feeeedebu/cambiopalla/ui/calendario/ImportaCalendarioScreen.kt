package io.github.feeeedebu.cambiopalla.ui.calendario

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.CompetizioneConFasi
import io.github.feeeedebu.cambiopalla.data.FileNonValido
import io.github.feeeedebu.cambiopalla.data.Impostazioni
import io.github.feeeedebu.cambiopalla.data.Interpretazione
import io.github.feeeedebu.cambiopalla.data.LetturaCalendario
import io.github.feeeedebu.cambiopalla.data.Partita
import io.github.feeeedebu.cambiopalla.data.PartitaImportata
import io.github.feeeedebu.cambiopalla.data.VocePartita
import io.github.feeeedebu.cambiopalla.data.eNostra
import io.github.feeeedebu.cambiopalla.data.interpretaCalendario
import io.github.feeeedebu.cambiopalla.data.leggiCalendario
import io.github.feeeedebu.cambiopalla.data.leggiTabella
import io.github.feeeedebu.cambiopalla.data.normalizza
import io.github.feeeedebu.cambiopalla.ui.comuni.breve
import io.github.feeeedebu.cambiopalla.ui.comuni.comeDataOra
import io.github.feeeedebu.cambiopalla.ui.comuni.comeMillis
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.comuni.impostazioni
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImportaCalendarioViewModel(
    private val db: CambioPallaDatabase,
    private val stagioneId: Long,
    private val impostazioni: Impostazioni,
) : ViewModel() {

    val competizioni: StateFlow<List<CompetizioneConFasi>?> = db.calendario().competizioni(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    /** Le partite già in calendario, per riconoscere i doppioni. */
    val calendario: StateFlow<List<VocePartita>?> = db.calendario().calendario(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var lettura by mutableStateOf<LetturaCalendario?>(null)
        private set
    var errore by mutableStateOf<String?>(null)
        private set
    var caricando by mutableStateOf(false)
        private set
    var nostraSquadra by mutableStateOf("")
    var faseId by mutableStateOf<Long?>(null)

    /** Le scelte dell'utente riga per riga; le righe non toccate seguono la proposta. */
    var scelte by mutableStateOf<Map<Int, Boolean>>(emptyMap())
        private set
    var importate by mutableStateOf<Int?>(null)
        private set

    fun carica(uri: Uri, leggi: (Uri) -> ByteArray?) {
        caricando = true
        errore = null
        viewModelScope.launch {
            val esito = withContext(Dispatchers.IO) {
                runCatching {
                    val byte = leggi(uri) ?: throw FileNonValido("Non riesco ad aprire il file.")
                    // I vecchi .xls di Excel sono un formato binario diverso.
                    if (byte.size > 4 && byte[0] == 0xD0.toByte() && byte[1] == 0xCF.toByte()) {
                        throw FileNonValido("È un file Excel vecchio (.xls): salvalo come .xlsx o CSV e riprova.")
                    }
                    leggiCalendario(leggiTabella(byte))
                }
            }
            caricando = false
            esito.onSuccess { l ->
                lettura = l
                scelte = emptyMap()
                val salvata = impostazioni.nomeSquadra
                nostraSquadra = l.squadre.firstOrNull { salvata.isNotBlank() && eNostra(it, salvata) } ?: l.squadre.firstOrNull().orEmpty()
            }.onFailure {
                lettura = null
                errore = (it as? FileNonValido)?.message ?: "Il file non si legge: serve un CSV o un Excel (.xlsx) con una riga d'intestazione."
            }
        }
    }

    fun interpretazione(): Interpretazione? = lettura?.let { interpretaCalendario(it, nostraSquadra) }

    /** true se in calendario c'è già una partita con lo stesso avversario lo stesso giorno. */
    fun giaInCalendario(p: PartitaImportata): Boolean = calendario.value.orEmpty().any {
        normalizza(it.avversario) == normalizza(p.avversario) && it.partita.inizio.comeDataOra().toLocalDate() == p.data
    }

    fun selezionata(p: PartitaImportata): Boolean = p.valida && (scelte[p.riga] ?: !giaInCalendario(p))

    fun scegli(p: PartitaImportata, si: Boolean) {
        scelte = scelte + (p.riga to si)
    }

    fun importa(partite: List<PartitaImportata>) {
        val fase = faseId ?: return
        val daImportare = partite.filter { selezionata(it) }
        viewModelScope.launch {
            val cal = db.calendario()
            daImportare.forEach { p ->
                cal.inserisciPartita(
                    Partita(
                        faseId = fase,
                        avversarioId = cal.idAvversario(stagioneId, p.avversario.trim()),
                        inizio = p.data!!.atTime(p.ora ?: LocalTime.MIDNIGHT).comeMillis(),
                        inCasa = p.inCasa,
                        luogo = p.luogo,
                        giornata = p.giornata,
                    ),
                )
            }
            if (lettura?.conCasaEOspite == true) impostazioni.nomeSquadra = nostraSquadra
            importate = daImportare.size
        }
    }
}

private val GIORNO = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ITALIAN)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportaCalendarioScreen(
    stagioneId: Long,
    onIndietro: () -> Unit,
    onNuovaCompetizione: () -> Unit,
) {
    val context = LocalContext.current
    val imp = impostazioni()
    val vm: ImportaCalendarioViewModel = viewModel(key = "importa-$stagioneId") { ImportaCalendarioViewModel(database(), stagioneId, imp) }
    val competizioni by vm.competizioni.collectAsStateWithLifecycle()
    // Va tenuto aggiornato anche se non si mostra: serve per i doppioni.
    val giaInCalendario by vm.calendario.collectAsStateWithLifecycle()
    val scegliFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { u -> vm.carica(u) { context.contentResolver.openInputStream(it)?.use { s -> s.readBytes() } } }
    }

    // Di solito si importa in una competizione appena creata: proposta la prima fase dell'ultima.
    LaunchedEffect(competizioni) {
        if (vm.faseId == null) vm.faseId = competizioni?.lastOrNull()?.fasi?.minByOrNull { it.ordine }?.id
    }
    LaunchedEffect(vm.importate) {
        vm.importate?.let { n ->
            Toast.makeText(context, if (n == 1) "Importata 1 partita" else "Importate $n partite", Toast.LENGTH_SHORT).show()
            onIndietro()
        }
    }

    val lettura = vm.lettura
    val interpretazione = remember(lettura, vm.nostraSquadra, giaInCalendario) { vm.interpretazione() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importa calendario") },
                navigationIcon = { IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") } },
                actions = { if (lettura != null) TextButton(onClick = { scegliFile.launch(arrayOf("*/*")) }) { Text("Altro file") } },
            )
        },
    ) { padding ->
        when {
            vm.caricando -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            lettura == null || interpretazione == null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Scegli un file CSV o Excel (.xlsx) con il calendario: una riga d'intestazione e una riga per partita, " +
                        "con almeno la data e le squadre (\"Squadra casa\" e \"Ospite\", oppure \"Avversario\"). " +
                        "Ora, palestra e giornata, se ci sono, vengono riconosciute da sole.",
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Va bene anche il calendario di tutto il girone: si tengono solo le partite della nostra squadra.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                vm.errore?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
                Button(shape = formaPulsante(), onClick = { scegliFile.launch(arrayOf("*/*")) }) { Text("Scegli il file") }
            }
            else -> {
                val partite = interpretazione.partite
                val selezionate = partite.count { vm.selezionata(it) }
                Column(Modifier.fillMaxSize().padding(padding).navigationBarsPadding()) {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (lettura.conCasaEOspite) {
                                    Text("La nostra squadra", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Menu(vm.nostraSquadra.ifBlank { "Scegli" }, lettura.squadre) { vm.nostraSquadra = it }
                                }
                                Text("Dove metterle", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                val comp = competizioni.orEmpty()
                                if (comp.isEmpty()) {
                                    Text("Prima crea la competizione (per esempio il campionato) con le sue fasi.")
                                    OutlinedButton(shape = formaPulsante(), onClick = onNuovaCompetizione) { Text("Nuova competizione") }
                                } else {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        comp.forEach { c ->
                                            c.fasi.sortedBy { it.ordine }.forEach { f ->
                                                FilterChip(
                                                    selected = vm.faseId == f.id,
                                                    onClick = { vm.faseId = f.id },
                                                    label = { Text(if (c.fasi.size > 1) "${c.competizione.nome} · ${f.nome}" else c.competizione.nome) },
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    buildString {
                                        append(if (partite.size == 1) "1 partita trovata" else "${partite.size} partite trovate")
                                        if (interpretazione.altre > 0) append(", ${interpretazione.altre} di altre squadre lasciate fuori")
                                        append(". Quelle già in calendario e quelle con problemi non sono selezionate.")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            HorizontalDivider()
                        }
                        items(partite, key = { it.riga }) { p -> RigaImport(p, vm.selezionata(p), vm.giaInCalendario(p)) { vm.scegli(p, it) } }
                    }
                    Button(
                        shape = formaPulsante(),
                        onClick = { vm.importa(partite) },
                        enabled = selezionate > 0 && vm.faseId != null,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    ) { Text(if (selezionate == 1) "Importa 1 partita" else "Importa $selezionate partite") }
                }
            }
        }
    }
}

@Composable
private fun RigaImport(p: PartitaImportata, selezionata: Boolean, doppia: Boolean, onScelta: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = p.valida) { onScelta(!selezionata) }.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = selezionata, onCheckedChange = onScelta, enabled = p.valida)
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                (if (p.inCasa) "${p.avversario.ifBlank { "?" }} (in casa)" else "${p.avversario.ifBlank { "?" }} (in trasferta)"),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                listOfNotNull(
                    p.data?.let { GIORNO.format(it) },
                    p.ora?.breve(),
                    p.giornata?.let { "giornata $it" },
                    p.luogo.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
            val note = p.problemi + p.avvisi + (if (doppia) listOf("già in calendario") else emptyList())
            if (note.isNotEmpty()) {
                Text(
                    "Riga ${p.riga}: " + note.joinToString("; "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (p.problemi.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun Menu(attuale: String, voci: List<String>, onScelta: (String) -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(shape = formaPulsante(), onClick = { aperto = true }) { Text(attuale) }
        DropdownMenu(expanded = aperto, onDismissRequest = { aperto = false }) {
            voci.forEach { v -> DropdownMenuItem(text = { Text(v) }, onClick = { aperto = false; onScelta(v) }) }
        }
    }
}
