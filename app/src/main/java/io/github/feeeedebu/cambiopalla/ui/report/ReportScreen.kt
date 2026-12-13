package io.github.feeeedebu.cambiopalla.ui.report

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.feeeedebu.cambiopalla.R
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Tema
import io.github.feeeedebu.cambiopalla.data.analizzaPartita
import io.github.feeeedebu.cambiopalla.ui.comuni.comeDataOra
import io.github.feeeedebu.cambiopalla.ui.comuni.dataOraBreve
import io.github.feeeedebu.cambiopalla.ui.comuni.database
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTabellone
import io.github.feeeedebu.cambiopalla.ui.theme.LocalTema
import io.github.feeeedebu.cambiopalla.ui.theme.angoli
import io.github.feeeedebu.cambiopalla.ui.theme.formaPulsante
import io.github.feeeedebu.cambiopalla.ui.theme.pillola
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReportViewModel(private val db: CambioPallaDatabase, private val partitaId: Long) : ViewModel() {

    var report by mutableStateOf<Report?>(null)
        private set

    /** true se la partita non ha ancora nessun set con lo scouting. */
    var vuoto by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val cal = db.calendario()
            val sc = db.scouting()
            val partita = cal.partita(partitaId) ?: return@launch
            val competizione = cal.competizioneDellaPartita(partitaId) ?: return@launch
            val set = sc.set(partitaId).first()
            if (set.isEmpty()) {
                vuoto = true
                return@launch
            }
            val convocati = sc.convocati(partitaId).first()
            val eventi = set.associate { it.id to sc.eventi(it.id).first() }
            val analisi = withContext(Dispatchers.Default) {
                analizzaPartita(set, eventi, convocati.associate { it.giocatoreId to it.ruolo }, competizione)
            }
            val fase = cal.calendario(competizione.stagioneId).first().firstOrNull { it.partita.id == partitaId }?.fase
            report = componiReport(
                DatiReport(
                    avversario = cal.nomeAvversario(partita.avversarioId).orEmpty(),
                    quando = partita.inizio.dataOraBreve(),
                    dove = (if (partita.inCasa) "In casa" else "In trasferta") + partita.luogo.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty(),
                    competizione = listOfNotNull(competizione.nome, fase).joinToString(", "),
                    set = set,
                    convocati = convocati,
                    analisi = analisi,
                    dataFile = partita.inizio.comeDataOra().toLocalDate().toString(),
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    partitaId: Long,
    onIndietro: () -> Unit,
    vm: ReportViewModel = viewModel(key = "report-$partitaId") { ReportViewModel(database(), partitaId) },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val r = vm.report
    var preparando by rememberSaveable { mutableStateOf(false) }

    fun condividi(report: Report, formato: FormatoFile) {
        preparando = true
        scope.launch {
            val file = withContext(Dispatchers.IO) { scriviFile(context, report, formato) }
            preparando = false
            condividi(context, file, formato, report.titolo)
        }
    }

    // La barra si nasconde scorrendo verso il basso e torna scorrendo verso l'alto: in orizzontale lo spazio è poco.
    val barra = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(barra.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text("Report partita") },
                scrollBehavior = barra,
                navigationIcon = {
                    IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                },
                actions = {
                    if (r != null) {
                        MenuCondividi(
                            formati = listOf(FormatoFile.PDF, FormatoFile.EXCEL, FormatoFile.IMMAGINE),
                            abilitato = !preparando,
                            onScelta = { condividi(r, it) },
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            vm.vuoto -> Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), Alignment.Center) {
                Text("Nessun set registrato con lo scouting.", textAlign = TextAlign.Center)
            }
            r == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            else -> VistaReport(r, Modifier.padding(padding))
        }
    }
}

/** Il pulsante Condividi del report, con la scelta del formato. */
@Composable
internal fun MenuCondividi(formati: List<FormatoFile>, abilitato: Boolean, onScelta: (FormatoFile) -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    Box(Modifier.padding(end = 8.dp)) {
        Button(shape = formaPulsante(), onClick = { aperto = true }, enabled = abilitato) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Text("Condividi", modifier = Modifier.padding(start = 6.dp))
        }
        DropdownMenu(expanded = aperto, onDismissRequest = { aperto = false }) {
            formati.forEach { f ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                when (f) {
                                    FormatoFile.PDF -> "Report PDF"
                                    FormatoFile.EXCEL -> "Tabelle Excel"
                                    FormatoFile.IMMAGINE -> "Immagine del risultato"
                                },
                            )
                            Text(
                                when (f) {
                                    FormatoFile.PDF -> "Il report completo, da leggere o stampare"
                                    FormatoFile.EXCEL -> "Tutti i numeri, per rifare conti e grafici"
                                    FormatoFile.IMMAGINE -> "Risultato e parziali, per il gruppo o i social"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    onClick = { aperto = false; onScelta(f) },
                )
            }
        }
    }
}

@Composable
internal fun VistaReport(r: Report, modifier: Modifier, inCima: @Composable () -> Unit = {}) {
    val context = LocalContext.current
    val scuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // In orizzontale il grafico dell'andamento, largo quanto lo schermo, resterebbe più alto di lui.
    val altezzaSchermo = LocalConfiguration.current.screenHeightDp
    val tema = LocalTema.current
    val stile = remember(tema, scuro, altezzaSchermo) {
        val (testo, titoli) = when (tema) {
            Tema.GIOVANILE -> R.font.nunito to R.font.fredoka
            Tema.CAMPO -> R.font.barlow_medium to R.font.barlow_condensed_bold
            Tema.REFERTO -> R.font.plex_condensed_medium to R.font.plex_condensed_bold
        }
        StileGrafici(
            testo = ResourcesCompat.getFont(context, testo),
            titoli = ResourcesCompat.getFont(context, titoli),
            corpo = 12f,
            proporzione = 0.36f,
            colori = coloriGrafici(tema, scuro),
            altezzaMassima = altezzaSchermo * 0.45f,
        )
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        inCima()
        Intestazione(r)
        r.sezioni.forEach { SezioneVista(it, stile) }
    }
}

/** Il risultato in alto, con i colori del tabellone dello scouting. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Intestazione(r: Report) {
    val colori = LocalTabellone.current
    Surface(color = colori.sfondo, contentColor = colori.testo, shape = angoli(26.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(r.titolo, style = MaterialTheme.typography.headlineSmall)
            Text(r.dettagli, style = MaterialTheme.typography.bodySmall, color = colori.testo.copy(alpha = 0.85f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(r.grande, style = MaterialTheme.typography.displayMedium, color = colori.numeri)
                Text(r.esito.uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                r.parziali.forEach { p ->
                    Surface(color = colori.testo.copy(alpha = 0.16f), shape = pillola()) {
                        Text(
                            p,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SezioneVista(s: Sezione, stile: StileGrafici) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = angoli(22.dp),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(s.titolo, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            // Due per riga in verticale, quattro in orizzontale.
            val perRiga = if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) 4 else 2
            s.indicatori.chunked(perRiga).forEach { gruppo ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                    gruppo.forEach { IndicatoreVista(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(perRiga - gruppo.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            s.grafici.forEach { GraficoVista(it, stile) }
            s.tabella?.let { TabellaVista(it) }
            s.nota?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun IndicatoreVista(i: Indicatore, modifier: Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = angoli(16.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(i.etichetta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(i.valore, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(i.dettaglio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Un grafico del report: lo stesso disegno del PDF, su un Canvas largo quanto la scheda. */
@Composable
private fun GraficoVista(g: Grafico, stile: StileGrafici) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val larghezza = maxWidth.value
        val altezza = altezzaGrafico(g, larghezza, stile)
        Canvas(Modifier.fillMaxWidth().height(altezza.dp)) {
            drawIntoCanvas { c ->
                val nativo = c.nativeCanvas
                nativo.save()
                nativo.scale(density, density)
                disegnaGrafico(nativo, g, 0f, 0f, larghezza, stile)
                nativo.restore()
            }
        }
    }
}

/** La tabella del report: scorre in orizzontale se è più larga dello schermo (il tabellino giocatori). */
@Composable
private fun TabellaVista(t: Tabella) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    // Larghezza piena (1,3) se ci sta o se va comunque fatta scorrere (il tabellino giocatori);
    // una tabella che ci starebbe solo un po' più stretta si adatta alla scheda invece di scorrere.
    val piena = 1.3f
    val adatta = maxWidth.value / t.larghezze.sum()
    val orizzontale = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val larghezze = when {
        adatta in 1f..piena -> t.larghezze.map { it * adatta }
        // In orizzontale lo spazio c'è: un po' più larghe tutte, il resto alle colonne di testo
        // (nomi e avversari), che in verticale finiscono con i puntini.
        orizzontale && adatta > piena -> allargata(t, maxWidth.value)
        else -> t.larghezze.map { it * piena }
    }
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        t.gruppi?.let { gruppi ->
            Row {
                var col = 0
                gruppi.forEach { (nome, quante) ->
                    val larghezza = larghezze.subList(col, col + quante).sum()
                    Text(
                        nome,
                        modifier = Modifier.width(larghezza.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    col += quante
                }
            }
        }
        Riga(t, t.intestazioni, larghezze, intestazione = true, alterna = false)
        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.primaryContainer)
        t.righe.forEachIndexed { i, riga -> Riga(t, riga, larghezze, intestazione = false, alterna = i % 2 == 0) }
    }
}

/**
 * Larghezze delle colonne per [disponibile] dp, quando ce n'è più del necessario: tutte fino a 1,6 volte
 * la loro misura, poi l'avanzo alle colonne di testo, ciascuna al massimo 3 volte la sua misura.
 */
internal fun allargata(t: Tabella, disponibile: Float): List<Float> {
    val scala = minOf(disponibile / t.larghezze.sum(), 1.6f)
    val base = t.larghezze.map { it * scala }
    val testo = t.aSinistra.filter { it in base.indices }
    val pesoTesto = testo.sumOf { base[it].toDouble() }.toFloat()
    val avanzo = disponibile - base.sum()
    if (pesoTesto <= 0f || avanzo <= 0f) return base
    return base.mapIndexed { i, w -> if (i in testo) minOf(w + avanzo * w / pesoTesto, w * 3f) else w }
}

@Composable
private fun Riga(t: Tabella, valori: List<String>, larghezze: List<Float>, intestazione: Boolean, alterna: Boolean) {
    val sfondo = if (alterna) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
    Row(Modifier.background(sfondo, angoli(8.dp)).padding(vertical = 5.dp)) {
        valori.forEachIndexed { i, v ->
            Text(
                v,
                modifier = Modifier.width(larghezze[i].dp).padding(horizontal = 2.dp),
                textAlign = if (i in t.aSinistra) TextAlign.Start else TextAlign.Center,
                style = if (intestazione) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                fontWeight = if (intestazione) FontWeight.Bold else FontWeight.Normal,
                color = if (intestazione) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
