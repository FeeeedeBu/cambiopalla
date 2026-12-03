package io.github.feeeedebu.cambiopalla.ui.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import io.github.feeeedebu.cambiopalla.R
import java.io.File

/*
 * Il risultato della partita come immagine quadrata, da mandare nel gruppo della squadra o nelle storie:
 * chi, quando, il risultato in grande e i parziali. Sempre con i colori del tabellone.
 */

private const val LATO = 1080
private const val MARGINE_IMG = 72f

private const val VIOLA_IMG = 0xFF5B3FD9.toInt()
private const val NOTTE_IMG = 0xFF23194D.toInt()
private const val LILLA_IMG = 0xFFE4DEFF.toInt()
private const val SOLE_IMG = 0xFFFFC83D.toInt()
private const val BIANCO_IMG = 0xFFFFFFFF.toInt()

/** Disegna l'immagine del risultato di [r] e la salva come PNG nella cache dell'app. */
fun scriviImmagine(context: Context, r: Report): File {
    val bitmap = Bitmap.createBitmap(LATO, LATO, Bitmap.Config.ARGB_8888)
    disegnaRisultato(context, Canvas(bitmap), r)
    val file = fileDaCondividere(context, "${r.nomeFile}.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    return file
}

private fun disegnaRisultato(context: Context, c: Canvas, r: Report) {
    val stile = StileGrafici(
        testo = ResourcesCompat.getFont(context, R.font.nunito),
        titoli = ResourcesCompat.getFont(context, R.font.fredoka),
        corpo = 28f,
        proporzione = 0.3f,
        colori = ColoriChiari,
    )
    val lato = LATO.toFloat()
    val centro = lato / 2
    val utile = lato - 2 * MARGINE_IMG

    // Sfondo: dal viola del tabellone al blu notte.
    c.drawRect(0f, 0f, lato, lato, Paint().apply { shader = LinearGradient(0f, 0f, 0f, lato, VIOLA_IMG, NOTTE_IMG, Shader.TileMode.CLAMP) })

    fun centrato(testo: String, y: Float, p: Paint) {
        val t = p.taglia(testo, utile)
        c.drawText(t, centro - p.measureText(t) / 2, y, p)
    }

    // In alto il logo e il nome dell'app.
    ContextCompat.getDrawable(context, R.drawable.logo)?.let {
        it.setBounds(MARGINE_IMG.toInt(), 64, MARGINE_IMG.toInt() + 96, 160)
        it.draw(c)
    }
    c.drawText("Cambio Palla", MARGINE_IMG + 116f, 124f, stile.pennello(38f, LILLA_IMG, 600, titolo = true))

    centrato(r.titolo, 300f, stile.pennello(76f, BIANCO_IMG, 600, titolo = true))
    centrato(r.dettagli, 360f, stile.pennello(32f, LILLA_IMG))

    // Il risultato in grande, con l'esito sopra.
    centrato(r.esito.uppercase(), 470f, stile.pennello(44f, BIANCO_IMG, 800))
    centrato(r.grande, 700f, stile.pennello(250f, SOLE_IMG, 600, titolo = true))

    // I parziali come pastiglie, centrate su una o più righe.
    val pp = stile.pennello(36f, BIANCO_IMG, 700)
    val alta = 70f
    val gap = 18f
    val larghezze = r.parziali.map { pp.measureText(it) + 56f }
    val righe = mutableListOf<MutableList<Int>>()
    larghezze.forEachIndexed { i, w ->
        val ultima = righe.lastOrNull()
        if (ultima != null && ultima.sumOf { larghezze[it].toDouble() } + gap * ultima.size + w <= utile) ultima += i else righe += mutableListOf(i)
    }
    var y = 790f
    val sfondo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BIANCO_IMG; alpha = 45 }
    righe.take(2).forEach { riga ->
        val totale = riga.sumOf { larghezze[it].toDouble() }.toFloat() + gap * (riga.size - 1)
        var x = centro - totale / 2
        riga.forEach { i ->
            c.drawRoundRect(RectF(x, y, x + larghezze[i], y + alta), alta / 2, alta / 2, sfondo)
            c.drawText(r.parziali[i], x + 28f, y + alta / 2 + 13f, pp)
            x += larghezze[i] + gap
        }
        y += alta + gap
    }
}
