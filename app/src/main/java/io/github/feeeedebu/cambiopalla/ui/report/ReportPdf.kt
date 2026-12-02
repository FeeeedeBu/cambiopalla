package io.github.feeeedebu.cambiopalla.ui.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File

/** Scrive il report in un PDF A4 verticale nella cache dell'app. */
fun scriviPdf(context: Context, report: Report): File {
    val cartella = File(context.cacheDir, "report").apply { mkdirs() }
    // Un solo report alla volta nella cache: i vecchi non servono più dopo la condivisione.
    cartella.listFiles()?.forEach { it.delete() }
    val file = File(cartella, "${report.nomeFile}.pdf")
    val doc = PdfDocument()
    Impaginatore(doc).apply {
        disegna(report)
        chiudi()
    }
    file.outputStream().use { doc.writeTo(it) }
    doc.close()
    return file
}

/** Apre il menu Condividi di Android (WhatsApp, Telegram, email, Drive…) con il PDF. */
fun condividiPdf(context: Context, file: File, titolo: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.report", file)
    val invio = Intent(Intent.ACTION_SEND)
        .setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, titolo)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(invio, "Condividi il report"))
}

private const val LARGHEZZA = 595
private const val ALTEZZA = 842
private const val MARGINE = 36f

private val BLU = Color.rgb(11, 79, 156)
private val GRIGIO = Color.rgb(90, 90, 90)
private val RIGA_ALTERNA = Color.rgb(240, 244, 250)

private class Impaginatore(private val doc: PdfDocument) {
    private var numeroPagina = 0
    private var pagina: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var y = 0f

    private fun testo(size: Float, grassetto: Boolean = false, colore: Int = Color.BLACK) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        color = colore
        typeface = if (grassetto) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun nuovaPagina() {
        pagina?.let { doc.finishPage(it) }
        numeroPagina++
        val p = doc.startPage(PdfDocument.PageInfo.Builder(LARGHEZZA, ALTEZZA, numeroPagina).create())
        pagina = p
        canvas = p.canvas
        y = MARGINE
        canvas.drawText("Cambio Palla · pagina $numeroPagina", MARGINE, ALTEZZA - 20f, testo(7f, colore = GRIGIO))
    }

    private fun spazio(serve: Float) {
        if (pagina == null || y + serve > ALTEZZA - MARGINE) nuovaPagina()
    }

    fun chiudi() {
        pagina?.let { doc.finishPage(it) }
        pagina = null
    }

    fun disegna(r: Report) {
        nuovaPagina()
        canvas.drawText(r.titolo, MARGINE, y + 18f, testo(18f, grassetto = true, colore = BLU))
        y += 28f
        canvas.drawText(r.dettagli, MARGINE, y + 10f, testo(9f, colore = GRIGIO))
        y += 26f
        canvas.drawText(r.risultato, MARGINE, y + 16f, testo(16f, grassetto = true))
        y += 30f
        r.sezioni.forEach { sezione(it) }
    }

    private fun sezione(s: Sezione) {
        spazio(40f)
        canvas.drawText(s.titolo, MARGINE, y + 12f, testo(12f, grassetto = true, colore = BLU))
        y += 18f
        val voce = testo(9f)
        val valore = testo(9f, grassetto = true)
        s.voci.forEach { (k, v) ->
            spazio(14f)
            canvas.drawText(k, MARGINE, y + 10f, voce)
            canvas.drawText(v, MARGINE + 190f, y + 10f, valore)
            y += 14f
        }
        s.tabella?.let { tabella(it) }
        s.nota?.let {
            spazio(14f)
            canvas.drawText(it, MARGINE, y + 9f, testo(7f, colore = GRIGIO))
            y += 14f
        }
        y += 12f
    }

    private fun tabella(t: Tabella) {
        val altezzaRiga = 13f
        val x = t.larghezze.runningFold(MARGINE) { acc, l -> acc + l }
        val intestazione = testo(7f, grassetto = true, colore = GRIGIO)
        val cella = testo(8f)
        val gruppo = testo(7f, grassetto = true, colore = BLU)

        fun scrivi(riga: List<String>, p: Paint) {
            riga.forEachIndexed { i, v ->
                val sinistra = i in t.aSinistra
                val larghezza = t.larghezze[i].toFloat()
                var s = v
                while (s.isNotEmpty() && p.measureText(s) > larghezza - 4f) s = s.dropLast(1)
                val xt = if (sinistra) x[i] + 2f else x[i] + (larghezza - p.measureText(s)) / 2f
                canvas.drawText(s, xt, y + 9.5f, p)
            }
            y += altezzaRiga
        }

        fun intestazioni() {
            t.gruppi?.let { gruppi ->
                var col = 0
                gruppi.forEach { (nome, quante) ->
                    if (nome.isNotEmpty()) {
                        val inizio = x[col]
                        val fine = x[col + quante]
                        canvas.drawText(nome, inizio + (fine - inizio - gruppo.measureText(nome)) / 2f, y + 9f, gruppo)
                        canvas.drawLine(inizio + 2f, y + 11f, fine - 2f, y + 11f, Paint().apply { color = BLU; strokeWidth = 0.5f })
                    }
                    col += quante
                }
                y += altezzaRiga
            }
            scrivi(t.intestazioni, intestazione)
        }

        spazio(altezzaRiga * 3)
        intestazioni()
        t.righe.forEachIndexed { n, riga ->
            if (y + altezzaRiga > ALTEZZA - MARGINE) {
                nuovaPagina()
                intestazioni()
            }
            if (n % 2 == 0) canvas.drawRect(MARGINE, y, x.last(), y + altezzaRiga, Paint().apply { color = RIGA_ALTERNA })
            scrivi(riga, cella)
        }
    }
}
