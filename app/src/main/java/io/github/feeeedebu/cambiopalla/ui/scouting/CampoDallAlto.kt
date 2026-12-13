package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.feeeedebu.cambiopalla.R
import io.github.feeeedebu.cambiopalla.ui.theme.LocalScouting

/** Chi occupa un posto del campo. */
internal class PostoInCampo(val giocatoreId: Long, val numero: String, val nome: String, val libero: Boolean, val alServizio: Boolean)

/** La linea dei tre metri: davanti sta poco meno di metà campo, così anche lì cerchio e nome ci stanno. */
private const val PRIMA_LINEA = 0.48f

/**
 * Quanto può essere alto il campo se ai comandi dello scouting restano [disponibile] dp: prende lo spazio
 * che avanza, senza scendere sotto la misura in cui i giocatori si toccano bene.
 */
internal fun altezzaCampo(disponibile: Dp, conLibero: Boolean): Dp {
    // Rotazione (32), fondamentali (40), due righe di valutazioni (54 l'una), ultima azione (20) e gli spazi in mezzo (42).
    val altro = 242.dp + if (conLibero) 60.dp else 0.dp
    return (disponibile - altro).coerceIn(142.dp, 660.dp)
}

/** Il nostro campo visto dall'alto, con la rete in cima: un cerchio per giocatore. */
@Composable
internal fun CampoDallAlto(
    davanti: List<PostoInCampo>,
    dietro: List<PostoInCampo>,
    scelto: Long?,
    altezza: Dp,
    onScelta: (Long) -> Unit,
) {
    val colori = LocalScouting.current
    Column(Modifier.fillMaxWidth().height(altezza)) {
        ReteDallAlto()
        Column(
            Modifier.fillMaxWidth().weight(1f).drawBehind {
                val riga = 3.dp.toPx()
                drawRect(colori.campo)
                drawRect(Color.White, Offset(riga / 2, 0f), Size(size.width - riga, size.height - riga / 2), style = Stroke(riga))
                drawLine(Color.White, Offset(0f, size.height * PRIMA_LINEA), Offset(size.width, size.height * PRIMA_LINEA), riga)
            },
        ) {
            // Con un campo basso i cerchi si stringono un po'; sul tablet crescono.
            val cerchio = when {
                altezza < 190.dp -> 42.dp
                altezza < 330.dp -> 52.dp
                altezza < 500.dp -> 68.dp
                else -> 84.dp
            }
            FilaDiGiocatori(davanti, scelto, cerchio, Modifier.weight(PRIMA_LINEA), onScelta)
            FilaDiGiocatori(dietro, scelto, cerchio, Modifier.weight(1f - PRIMA_LINEA), onScelta)
        }
    }
}

@Composable
internal fun ReteDallAlto() {
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val maglia = 7.dp.toPx()
        val filo = 1.dp.toPx()
        val colore = Color.White.copy(alpha = 0.5f)
        var x = maglia
        while (x < size.width) {
            drawLine(colore, Offset(x, 0f), Offset(x, size.height), filo)
            x += maglia
        }
        drawLine(colore, Offset(0f, size.height * 0.65f), Offset(size.width, size.height * 0.65f), filo)
        drawRect(Color.White, size = Size(size.width, 4.dp.toPx()))
    }
}

@Composable
private fun FilaDiGiocatori(posti: List<PostoInCampo>, scelto: Long?, cerchio: Dp, modifier: Modifier, onScelta: (Long) -> Unit) {
    Row(modifier.fillMaxWidth()) {
        posti.forEach { p ->
            Giocatore(p, p.giocatoreId == scelto, cerchio, Modifier.weight(1f).fillMaxHeight()) { onScelta(p.giocatoreId) }
        }
    }
}

@Composable
private fun Giocatore(p: PostoInCampo, scelto: Boolean, cerchio: Dp, modifier: Modifier, onClick: () -> Unit) {
    val colori = LocalScouting.current
    // Si tocca tutta la zona, non solo il cerchio.
    Column(
        modifier.selectable(selected = scelto, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            // Il libero ha la maglia di un altro colore, come in partita.
            val (fondo, numero) = when {
                scelto -> colori.noi to colori.suNoi
                p.libero -> colori.scuro to Color.White
                else -> Color.White to colori.suNoi
            }
            Box(
                Modifier.size(cerchio).background(fondo, CircleShape)
                    .then(if (scelto) Modifier.border(4.dp, colori.scuro, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                val misura = (cerchio.value * 0.62f).sp
                Text(
                    p.numero,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = misura, lineHeight = misura),
                    fontWeight = FontWeight.ExtraBold,
                    color = numero,
                )
            }
            if (p.alServizio) {
                Image(
                    painterResource(R.drawable.pallone_campo),
                    contentDescription = "al servizio",
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-3).dp).size(22.dp),
                )
            }
        }
        Surface(
            color = if (scelto) colori.scuro else Color.Transparent,
            contentColor = if (scelto) Color.White else colori.suCampo,
            shape = RoundedCornerShape(9.dp),
        ) {
            Text(
                p.nome,
                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

/** Sopra il campo: la nostra rotazione e la fase a sinistra, quella avversaria (da toccare) a destra. */
@Composable
internal fun RigaRotazione(rotazione: String, fase: String, nota: String, avversario: String, onAvversario: () -> Unit) {
    val colori = LocalScouting.current
    Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$rotazione $fase", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Text(nota, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(onClick = onAvversario, shape = CircleShape, color = colori.loro, contentColor = colori.suLoro) {
            Text(avversario, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp))
        }
    }
}
