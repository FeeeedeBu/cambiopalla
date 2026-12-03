package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.NumeriTimeout
import io.github.feeeedebu.cambiopalla.data.Rapporto
import io.github.feeeedebu.cambiopalla.data.percento

/** I numeri del pannello time-out: del set in corso e dell'intera partita. */
data class NumeriLive(val set: NumeriTimeout, val partita: NumeriTimeout)

/**
 * Il pannello del time-out: punti fatti e regalati, ultimi punti, side-out e break, la rotazione che rende meno
 * e chi sta dando punti agli avversari. Si apre dal live senza lasciare lo scouting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PannelloNumeri(numeri: NumeriLive?, numeroSet: Int, perId: Map<Long, ConvocatoInCampo>, onChiudi: () -> Unit) {
    var partita by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onChiudi, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Numeri", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                FilterChip(selected = !partita, onClick = { partita = false }, label = { Text("Set $numeroSet") })
                FilterChip(selected = partita, onClick = { partita = true }, label = { Text("Partita") })
            }
            val n = numeri?.let { if (partita) it.partita else it.set }
            if (n == null) {
                Box(Modifier.fillMaxWidth().height(120.dp), Alignment.Center) { CircularProgressIndicator() }
            } else {
                Contenuto(n, perId)
            }
        }
    }
}

@Composable
private fun Contenuto(n: NumeriTimeout, perId: Map<Long, ConvocatoInCampo>) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Riquadro(
            "Punti fatti",
            "${n.puntiFatti}",
            "attacco ${n.attacco} · muro ${n.muro} · ace ${n.ace}",
            MaterialTheme.colorScheme.primary,
            Modifier.weight(1f),
        )
        Riquadro(
            "Punti regalati",
            "${n.regalati}",
            "nostri errori",
            MaterialTheme.colorScheme.error,
            Modifier.weight(1f),
        )
    }
    Text(
        "Inoltre: ${n.erroriLoro} punti da errori loro, ${n.meritoLoro} punti loro senza nostri errori.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Etichetta("Ultimi punti")
    if (n.ultimi.isEmpty()) {
        Text("Nessuno scambio ancora.", style = MaterialTheme.typography.bodyMedium)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            n.ultimi.forEach { vinto ->
                Surface(
                    shape = CircleShape,
                    color = if (vinto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (vinto) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (vinto) "N" else "L", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Riquadro("Side-out", n.sideOut.quota.percento(), n.sideOut.conteggio("in ricezione"), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        Riquadro("Break-point", n.breakPoint.quota.percento(), n.breakPoint.conteggio("al servizio"), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
    }

    Etichetta("Rotazioni")
    if (n.rotazioni.isEmpty()) {
        Text("Nessuno scambio ancora.", style = MaterialTheme.typography.bodyMedium)
    }
    n.rotazioni.forEach { r ->
        val critica = r == n.critica && r.persi > 0
        Surface(
            color = if (critica) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = if (critica) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(r.rotazione, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "side-out ${r.sideOut.breve()} · break ${r.breakPoint.breve()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (critica) Text("la rotazione che rende meno", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    (if (r.saldo > 0) "+" else if (r.saldo < 0) "−" else "") + kotlin.math.abs(r.saldo),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    Etichetta("Attenzione")
    if (n.attenzione.isEmpty()) {
        Text("Nessun punto regalato.", style = MaterialTheme.typography.bodyMedium)
    }
    n.attenzione.forEach { p ->
        val g = perId[p.giocatoreId]
        val dettaglio = p.perFondamentale.entries.sortedByDescending { it.value }
            .joinToString(", ") { (f, quanti) -> "$quanti ${f.inBreve()}" }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                g?.let { "${it.numero} ${it.cognome} ${it.nome}".trim() } ?: "?",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${p.punti} ${if (p.punti == 1) "punto" else "punti"} ($dettaglio)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private fun Fondamentale.inBreve() = etichetta.lowercase()

private fun Rapporto.breve() = if (totale == 0) "–" else "$vinti/$totale"

private fun Rapporto.conteggio(dove: String) = if (totale == 0) "nessuno scambio $dove" else "$vinti su $totale $dove"

@Composable
private fun Etichetta(testo: String) =
    Text(testo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

@Composable
private fun Riquadro(titolo: String, valore: String, dettaglio: String, colore: Color, modifier: Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titolo, style = MaterialTheme.typography.labelMedium, color = colore)
            Text(valore, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(dettaglio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
