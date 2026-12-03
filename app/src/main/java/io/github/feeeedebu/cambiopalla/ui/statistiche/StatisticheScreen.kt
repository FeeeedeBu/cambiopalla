package io.github.feeeedebu.cambiopalla.ui.statistiche

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.data.analizzaPartita
import io.github.feeeedebu.cambiopalla.ui.comuni.comeDataOra
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.report.DatiStagione
import io.github.feeeedebu.cambiopalla.ui.report.PartitaDellaStagione
import io.github.feeeedebu.cambiopalla.ui.report.Report
import io.github.feeeedebu.cambiopalla.ui.report.VistaReport
import io.github.feeeedebu.cambiopalla.ui.report.componiConfronto
import io.github.feeeedebu.cambiopalla.ui.report.componiReportStagione
import io.github.feeeedebu.cambiopalla.ui.report.FormatoFile
import io.github.feeeedebu.cambiopalla.ui.report.MenuCondividi
import io.github.feeeedebu.cambiopalla.ui.report.condividi
import io.github.feeeedebu.cambiopalla.ui.report.scriviFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter

/** Una partita della stagione con lo scouting, con quello che serve per filtrarla. */
data class PartitaCaricata(
    val partita: PartitaDellaStagione,
    val competizioneId: Long,
    val ufficiale: Boolean,
    val avversarioId: Long,
)

/** Filtro sulla competizione: tutte, solo le ufficiali (niente amichevoli) o una sola. */
sealed interface FiltroCompetizione {
    data object Tutte : FiltroCompetizione
    data object Ufficiali : FiltroCompetizione
    data class Una(val id: Long, val nome: String) : FiltroCompetizione
}

private val DATA_BREVE = DateTimeFormatter.ofPattern("dd/MM")

class StatisticheViewModel(private val db: CambioPallaDatabase, private val stagioneId: Long) : ViewModel() {

    /** Le partite con lo scouting, in ordine di data; null finché si caricano. */
    var partite by mutableStateOf<List<PartitaCaricata>?>(null)
        private set
    var rosa by mutableStateOf<List<ConvocatoInCampo>>(emptyList())
        private set
    private var nomeStagione = ""

    var competizione by mutableStateOf<FiltroCompetizione>(FiltroCompetizione.Tutte)
    var avversario by mutableStateOf<Pair<Long, String>?>(null)
    var giocatore by mutableStateOf<ConvocatoInCampo?>(null)
    var confronto by mutableStateOf(false)
    var partitaA by mutableStateOf<Long?>(null)
    var partitaB by mutableStateOf<Long?>(null)

    init {
        viewModelScope.launch {
            val cal = db.calendario()
            val sc = db.scouting()
            nomeStagione = db.stagioni().tutte().first().firstOrNull { it.id == stagioneId }?.nome.orEmpty()
            rosa = db.giocatori().rosa(stagioneId).first()
                .map { ConvocatoInCampo(it.id, it.numeroAbituale ?: 0, it.ruolo == Ruolo.LIBERO, it.cognome, it.nome, it.ruolo) }
                .sortedWith(compareBy<ConvocatoInCampo> { it.numero == 0 }.thenBy { it.numero }.thenBy { it.cognome })
            val competizioni = cal.competizioni(stagioneId).first().associateBy { it.competizione.id }
            val caricate = cal.calendario(stagioneId).first().mapNotNull { v ->
                val set = sc.set(v.partita.id).first().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val comp = competizioni[v.competizioneId]?.competizione ?: return@mapNotNull null
                val ruoli = sc.convocati(v.partita.id).first().associate { it.giocatoreId to it.ruolo }
                val eventi = set.associate { it.id to sc.eventi(it.id).first() }
                val analisi = withContext(Dispatchers.Default) { analizzaPartita(set, eventi, ruoli, comp) }
                PartitaCaricata(
                    partita = PartitaDellaStagione(
                        id = v.partita.id,
                        data = DATA_BREVE.format(v.partita.inizio.comeDataOra()),
                        avversario = v.avversario,
                        competizione = v.competizione,
                        conclusa = v.partita.stato == StatoPartita.CONCLUSA,
                        set = set,
                        analisi = analisi,
                    ),
                    competizioneId = comp.id,
                    ufficiale = comp.ufficiale,
                    avversarioId = v.partita.avversarioId,
                )
            }
            partitaA = caricate.getOrNull(caricate.size - 2)?.partita?.id
            partitaB = caricate.lastOrNull()?.partita?.id
            partite = caricate
        }
    }

    /** Le partite che passano i filtri di competizione e avversario. */
    fun filtrate(): List<PartitaCaricata> = partite.orEmpty().filter { p ->
        when (val c = competizione) {
            FiltroCompetizione.Tutte -> true
            FiltroCompetizione.Ufficiali -> p.ufficiale
            is FiltroCompetizione.Una -> p.competizioneId == c.id
        } && avversario?.let { it.first == p.avversarioId } != false
    }

    fun report(): Report? {
        val tutte = partite ?: return null
        if (confronto) {
            val a = tutte.firstOrNull { it.partita.id == partitaA } ?: return null
            val b = tutte.firstOrNull { it.partita.id == partitaB } ?: return null
            return componiConfronto(a.partita, b.partita)
        }
        val scelte = filtrate()
        if (scelte.isEmpty()) return null
        val filtro = listOfNotNull(
            when (val c = competizione) {
                FiltroCompetizione.Tutte -> null
                FiltroCompetizione.Ufficiali -> "solo ufficiali"
                is FiltroCompetizione.Una -> c.nome
            },
            avversario?.let { "contro ${it.second}" },
        ).joinToString(" · ")
        return componiReportStagione(
            DatiStagione(
                titolo = "Stagione $nomeStagione".trim(),
                filtro = filtro,
                partite = scelte.map { it.partita },
                rosa = rosa,
                giocatore = giocatore,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticheScreen(
    stagioneId: Long,
    onIndietro: () -> Unit,
    vm: StatisticheViewModel = viewModel(key = "statistiche-$stagioneId") { StatisticheViewModel(database(), stagioneId) },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preparando by rememberSaveable { mutableStateOf(false) }
    val partite = vm.partite
    val r = remember(partite, vm.competizione, vm.avversario, vm.giocatore, vm.confronto, vm.partitaA, vm.partitaB) { vm.report() }

    // La barra si nasconde scorrendo verso il basso e i filtri scorrono con il report: in orizzontale lo spazio è poco.
    val barra = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(barra.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text("Statistiche") },
                scrollBehavior = barra,
                navigationIcon = {
                    IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                },
                actions = {
                    if (r != null) {
                        MenuCondividi(
                            formati = listOf(FormatoFile.PDF, FormatoFile.EXCEL),
                            abilitato = !preparando,
                            onScelta = { formato ->
                                preparando = true
                                scope.launch {
                                    val file = withContext(Dispatchers.IO) { scriviFile(context, r, formato) }
                                    preparando = false
                                    condividi(context, file, formato, r.titolo)
                                }
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                partite == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                partite.isEmpty() -> Messaggio("Nessuna partita con lo scouting in questa stagione.")
                else -> {
                    if (r == null) {
                        Filtri(vm, partite, Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        Messaggio(if (vm.confronto) "Scegli le due partite da confrontare." else "Nessuna partita con questi filtri.")
                    } else {
                        VistaReport(r, Modifier.weight(1f)) { Filtri(vm, partite) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Messaggio(testo: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
        Text(testo, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** I filtri in una riga che scorre: modalità, competizione, avversario e giocatore (o le due partite da confrontare). */
@Composable
private fun Filtri(vm: StatisticheViewModel, partite: List<PartitaCaricata>, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(selected = !vm.confronto, onClick = { vm.confronto = false }, label = { Text("Stagione") })
        FilterChip(selected = vm.confronto, onClick = { vm.confronto = true }, label = { Text("Confronto") })
        if (vm.confronto) {
            val perId = partite.associateBy { it.partita.id }
            val voci = partite.reversed().map { it.partita.nome + "  " + it.partita.risultato to it.partita.id }
            Menu("A: " + (vm.partitaA?.let { perId[it]?.partita?.nome } ?: "scegli"), true, voci.map { (t, id) -> t to { vm.partitaA = id } })
            Menu("B: " + (vm.partitaB?.let { perId[it]?.partita?.nome } ?: "scegli"), true, voci.map { (t, id) -> t to { vm.partitaB = id } })
        } else {
            val competizioni = partite.map { it.competizioneId to it.partita.competizione }.distinct()
            Menu(
                when (val c = vm.competizione) {
                    FiltroCompetizione.Tutte -> "Tutte le competizioni"
                    FiltroCompetizione.Ufficiali -> "Solo ufficiali"
                    is FiltroCompetizione.Una -> c.nome
                },
                vm.competizione != FiltroCompetizione.Tutte,
                listOf(
                    "Tutte le competizioni" to { vm.competizione = FiltroCompetizione.Tutte },
                    "Solo ufficiali (senza amichevoli)" to { vm.competizione = FiltroCompetizione.Ufficiali },
                ) + competizioni.map { (id, nome) -> nome to { vm.competizione = FiltroCompetizione.Una(id, nome) } },
            )
            val avversari = partite.map { it.avversarioId to it.partita.avversario }.distinct().sortedBy { it.second.lowercase() }
            Menu(
                vm.avversario?.let { "Contro ${it.second}" } ?: "Tutti gli avversari",
                vm.avversario != null,
                listOf("Tutti gli avversari" to { vm.avversario = null }) + avversari.map { a -> a.second to { vm.avversario = a } },
            )
            Menu(
                vm.giocatore?.let { "${it.cognome} ${it.nome}".trim() } ?: "Andamento di un giocatore",
                vm.giocatore != null,
                listOf("Nessun giocatore" to { vm.giocatore = null }) +
                    vm.rosa.map { g -> ((if (g.numero > 0) "${g.numero} " else "") + "${g.cognome} ${g.nome}").trim() to { vm.giocatore = g } },
            )
        }
    }
}

@Composable
private fun Menu(etichetta: String, attivo: Boolean, voci: List<Pair<String, () -> Unit>>) {
    var aperto by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = attivo,
            onClick = { aperto = true },
            label = { Text(etichetta, maxLines = 1) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = aperto, onDismissRequest = { aperto = false }) {
            voci.forEach { (testo, scelta) ->
                DropdownMenuItem(text = { Text(testo) }, onClick = { scelta(); aperto = false })
            }
        }
    }
}
