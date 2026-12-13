package io.github.feeeedebu.cambiopalla.ui.impostazioni

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.Tema
import io.github.feeeedebu.cambiopalla.data.Vibrazione
import io.github.feeeedebu.cambiopalla.data.postiDiGioco
import io.github.feeeedebu.cambiopalla.ui.comuni.impostazioni
import io.github.feeeedebu.cambiopalla.ui.comuni.vibratore
import io.github.feeeedebu.cambiopalla.ui.theme.angoli

// Un 5-1 in P1 per l'esempio: palleggiatore in zona 1, banda 2, centrale 3, opposto 4, banda 5, centrale 6.
private val ESEMPIO = listOf(1L, 2L, 3L, 4L, 5L, 6L)
private val RUOLI_ESEMPIO = mapOf(
    1L to Ruolo.PALLEGGIATORE,
    2L to Ruolo.SCHIACCIATORE,
    3L to Ruolo.CENTRALE,
    4L to Ruolo.OPPOSTO,
    5L to Ruolo.SCHIACCIATORE,
    6L to Ruolo.CENTRALE,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImpostazioniScreen(onIndietro: () -> Unit) {
    val impostazioni = impostazioni()
    val posti by impostazioni.postiDiGioco.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onIndietro) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro") }
                },
                title = { Text("Impostazioni") },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            Text(
                "Grafica",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
            )
            val attuale by impostazioni.tema.collectAsStateWithLifecycle()
            Column(Modifier.selectableGroup()) {
                Tema.entries.forEach { tema ->
                    ListItem(
                        modifier = Modifier.selectable(
                            selected = tema == attuale,
                            role = Role.RadioButton,
                            onClick = { impostazioni.impostaTema(tema) },
                        ),
                        leadingContent = { AnteprimaTema(tema) },
                        supportingContent = { Text(tema.descrizione) },
                        trailingContent = { RadioButton(selected = tema == attuale, onClick = null) },
                    ) { Text(tema.etichetta) }
                }
            }
            Text(
                "Scouting live",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
            )
            SceltaVibrazione()
            ListItem(
                headlineContent = { Text("Giocatori nei posti di gioco") },
                supportingContent = {
                    Text(
                        if (posti) {
                            "Ogni giocatore sta nel posto del suo ruolo: schiacciatore in 4, centrale in 3, opposto o " +
                                "palleggiatore in 2; dietro palleggiatore o opposto in 1, schiacciatore in 6, centrale o " +
                                "libero in 5. In P1 in ricezione lo schiacciatore resta in posto 2."
                        } else {
                            "I giocatori stanno nelle zone della rotazione, come sul referto."
                        },
                    )
                },
                trailingContent = { Switch(checked = posti, onCheckedChange = impostazioni::impostaPostiDiGioco) },
                modifier = Modifier.padding(end = 4.dp),
            )
            Esempio(posti)
        }
    }
}

/** L'interruttore della vibrazione e i quattro ritmi da provare, per impararli prima della partita. */
@Composable
private fun SceltaVibrazione() {
    val impostazioni = impostazioni()
    val vibratore = vibratore()
    val accesa by impostazioni.vibrazione.collectAsStateWithLifecycle()
    val attiva = accesa && vibratore.presente
    ListItem(
        supportingContent = {
            Text(
                when {
                    !vibratore.presente -> "Questo dispositivo non può vibrare."
                    accesa -> "Il telefono vibra quando un'azione è stata salvata. Tocca un nome per sentire il suo ritmo."
                    else -> "Il telefono non vibra."
                },
            )
        },
        trailingContent = {
            Switch(
                checked = attiva,
                enabled = vibratore.presente,
                onCheckedChange = {
                    impostazioni.impostaVibrazione(it)
                    vibratore.vibra(Vibrazione.REGISTRATO)
                },
            )
        },
        modifier = Modifier.padding(end = 4.dp),
    ) { Text("Vibrazione") }
    if (attiva) {
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Vibrazione.entries.forEach { v ->
                AssistChip(onClick = { vibratore.vibra(v) }, label = { Text(v.etichetta) })
            }
        }
    }
}

/** Il campo di esempio in P1, così si vede subito che cosa cambia. */
@Composable
private fun Esempio(posti: Boolean) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(false to "P1, al servizio", true to "P1, in ricezione").forEach { (ricezione, titolo) ->
            val campo = if (posti) postiDiGioco(ESEMPIO, RUOLI_ESEMPIO, ricezione) else ESEMPIO
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(titolo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.primary)
                // Righe come sullo schermo dello scouting: davanti le zone 4, 3, 2; dietro 5, 6, 1.
                listOf(listOf(3, 2, 1), listOf(4, 5, 0)).forEach { riga ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        riga.forEach { i ->
                            val ruolo = RUOLI_ESEMPIO.getValue(campo[i])
                            Surface(
                                shape = angoli(10.dp),
                                color = if (ruolo == Ruolo.PALLEGGIATORE) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text("${if (posti) "posto" else "zona"} ${i + 1}", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        ruolo.etichetta,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
