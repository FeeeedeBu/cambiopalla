package io.github.feeeedebu.cambiopalla.ui.impostazioni

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.data.Tema

/** Un disegno piccolo di com'è fatto un tema, con i colori suoi qualunque sia quello in uso. */
@Composable
internal fun AnteprimaTema(tema: Tema) {
    Canvas(Modifier.size(width = 60.dp, height = 46.dp)) {
        when (tema) {
            Tema.GIOVANILE -> giovanile()
            Tema.CAMPO -> campo()
            Tema.REFERTO -> referto()
        }
    }
}

private fun DrawScope.giovanile() {
    val tondo = CornerRadius(8.dp.toPx())
    drawRoundRect(Color(0xFFE4DEFF), cornerRadius = tondo)
    drawRoundRect(Color(0xFF5B3FD9), size = Size(size.width, size.height * 0.5f), cornerRadius = tondo)
    val lato = Size(size.width * 0.24f, size.height * 0.24f)
    listOf(Color(0xFFFFC83D), Color(0xFF3DDBB0), Color(0xFFFF7A59)).forEachIndexed { i, colore ->
        drawRoundRect(colore, Offset(size.width * (0.08f + i * 0.30f), size.height * 0.63f), lato, CornerRadius(4.dp.toPx()))
    }
}

private fun DrawScope.campo() {
    drawRoundRect(Color(0xFF07333D), cornerRadius = CornerRadius(8.dp.toPx()))
    val bordo = 6.dp.toPx()
    val riga = 2.dp.toPx()
    val campo = Size(size.width - bordo * 2, size.height - bordo * 2)
    drawRect(Color(0xFFEC8240), Offset(bordo, bordo), campo)
    drawRect(Color.White, Offset(bordo, bordo), campo, style = Stroke(riga))
    drawLine(Color.White, Offset(bordo, size.height * 0.45f), Offset(size.width - bordo, size.height * 0.45f), riga)
    drawCircle(Color.White, 4.dp.toPx(), Offset(size.width * 0.3f, size.height * 0.67f))
    drawCircle(Color(0xFFFFD84A), 4.dp.toPx(), Offset(size.width * 0.7f, size.height * 0.67f))
}

private fun DrawScope.referto() {
    val riga = 1.dp.toPx()
    drawRect(Color(0xFFFBFCFE))
    val colonna = size.width / 4
    val altezza = size.height / 3
    // Le prime caselle sono già sbarrate, come i punti sul referto.
    repeat(5) { i ->
        val x = colonna * (i % 4)
        val y = altezza * (i / 4)
        drawLine(Color(0xFF17357F), Offset(x + riga * 2, y + altezza - riga * 2), Offset(x + colonna - riga * 2, y + riga * 2), riga * 2)
    }
    drawRect(Color(0xFF17357F), Offset(colonna * 2, altezza * 2), Size(colonna, altezza))
    (1..3).forEach { drawLine(Color(0xFFA9B8DA), Offset(colonna * it, 0f), Offset(colonna * it, size.height), riga) }
    (1..2).forEach { drawLine(Color(0xFFA9B8DA), Offset(0f, altezza * it), Offset(size.width, altezza * it), riga) }
    drawRect(Color(0xFF101A33), style = Stroke(riga * 2))
}
