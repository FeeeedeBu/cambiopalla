package io.github.feeeedebu.cambiopalla.ui.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import io.github.feeeedebu.cambiopalla.R
import java.io.File

/** Un file nuovo nella cartella condivisibile della cache, che tiene un solo file alla volta. */
internal fun fileDaCondividere(context: Context, nome: String): File {
    val cartella = File(context.cacheDir, "report").apply { mkdirs() }
    // I vecchi file non servono più dopo la condivisione.
    cartella.listFiles()?.forEach { it.delete() }
    return File(cartella, nome)
}

/** Scrive il report in un PDF A4 verticale nella cache dell'app. */
fun scriviPdf(context: Context, report: Report): File {
    val file = fileDaCondividere(context, "${report.nomeFile}.pdf")
    val doc = PdfDocument()
    Impaginatore(context, doc).apply {
        disegna(report)
        chiudi()
    }
    file.outputStream().use { doc.writeTo(it) }
    doc.close()
    return file
}

/** Scrive il report come cartella di lavoro Excel nella cache dell'app. */
fun scriviExcel(context: Context, report: Report): File {
    val file = fileDaCondividere(context, "${report.nomeFile}.xlsx")
    file.outputStream().use { scriviXlsx(report, it) }
    return file
}

/** Tipi dei file che si condividono dal report. */
enum class FormatoFile(val estensione: String, val mime: String) {
    PDF("pdf", "application/pdf"),
    EXCEL("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    IMMAGINE("png", "image/png"),
}

/** Apre il menu Condividi di Android (WhatsApp, Telegram, email, Drive…) con il file del report. */
fun condividi(context: Context, file: File, formato: FormatoFile, titolo: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.report", file)
    val invio = Intent(Intent.ACTION_SEND)
        .setType(formato.mime)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, titolo)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(invio, if (formato == FormatoFile.IMMAGINE) "Condividi il risultato" else "Condividi il report"))
}

/** Scrive il file nel [formato] richiesto, fuori dal thread principale. */
fun scriviFile(context: Context, report: Report, formato: FormatoFile): File = when (formato) {
    FormatoFile.PDF -> scriviPdf(context, report)
    FormatoFile.EXCEL -> scriviExcel(context, report)
    FormatoFile.IMMAGINE -> scriviImmagine(context, report)
}

private const val LARGHEZZA = 595
private const val ALTEZZA = 842
private const val MARGINE = 36f
private const val UTILE = LARGHEZZA - 2 * MARGINE
private const val FASCIA = 118f

private const val VIOLA = 0xFF5B3FD9.toInt()
private const val LILLA = 0xFFE4DEFF.toInt()
private const val LILLA_CHIARO = 0xFFF1EEFF.toInt()
private const val NOTTE = 0xFF23194D.toInt()
private const val TENUE = 0xFF544D7A.toInt()
private const val SOLE = 0xFFFFC83D.toInt()
private const val BIANCO = 0xFFFFFFFF.toInt()

private class Impaginatore(private val context: Context, private val doc: PdfDocument) {
    private var numeroPagina = 0
    private var pagina: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var y = 0f
    private var piede = ""

    // Il PDF è sempre chiaro, con i caratteri dell'app.
    private val stile = StileGrafici(
        testo = ResourcesCompat.getFont(context, R.font.nunito),
        titoli = ResourcesCompat.getFont(context, R.font.fredoka),
        corpo = 7.5f,
        proporzione = 0.15f,
        colori = ColoriChiari,
    )

    private fun testo(size: Float, colore: Int = NOTTE, peso: Int = 400) = stile.pennello(size, colore, peso)
    private fun titolo(size: Float, colore: Int, peso: Int = 600) = stile.pennello(size, colore, peso, titolo = true)
    private fun riempi(colore: Int, alfa: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colore; alpha = alfa }

    private fun nuovaPagina() {
        pagina?.let { doc.finishPage(it) }
        numeroPagina++
        val p = doc.startPage(PdfDocument.PageInfo.Builder(LARGHEZZA, ALTEZZA, numeroPagina).create())
        pagina = p
        canvas = p.canvas
        // Piede: nome dell'app a sinistra, pagina a destra.
        canvas.drawRect(MARGINE, ALTEZZA - 30f, LARGHEZZA - MARGINE, ALTEZZA - 29f, riempi(LILLA))
        val pp = testo(7f, TENUE)
        canvas.drawText(piede, MARGINE, ALTEZZA - 18f, pp)
        val num = "pagina $numeroPagina"
        canvas.drawText(num, LARGHEZZA - MARGINE - pp.measureText(num), ALTEZZA - 18f, pp)
        y = MARGINE
    }

    private fun spazio(serve: Float) {
        if (pagina == null || y + serve > ALTEZZA - MARGINE - 4f) nuovaPagina()
    }

    fun chiudi() {
        pagina?.let { doc.finishPage(it) }
        pagina = null
    }

    fun disegna(r: Report) {
        piede = "Cambio Palla · ${r.titolo}"
        nuovaPagina()
        intestazione(r)
        r.sezioni.forEach { sezione(it) }
    }

    /** Fascia viola in cima alla prima pagina: logo, partita, risultato e parziali. */
    private fun intestazione(r: Report) {
        canvas.drawRect(0f, 0f, LARGHEZZA.toFloat(), FASCIA, riempi(VIOLA))
        ContextCompat.getDrawable(context, R.drawable.logo)?.let {
            it.setBounds(MARGINE.toInt(), 24, MARGINE.toInt() + 50, 74)
            it.draw(canvas)
        }
        val x = MARGINE + 62f
        val destra = LARGHEZZA - MARGINE
        val punteggio = titolo(36f, SOLE)
        val risultato = r.grande
        canvas.drawText(risultato, destra - punteggio.measureText(risultato), 66f, punteggio)
        val esito = testo(9f, BIANCO, 800)
        val e = r.esito.uppercase()
        canvas.drawText(e, destra - esito.measureText(e), 30f, esito)
        val spazioTesto = destra - punteggio.measureText(risultato) - 16f - x
        val pt = titolo(20f, BIANCO)
        canvas.drawText(pt.taglia(r.titolo, spazioTesto), x, 46f, pt)
        val pd = testo(8.5f, LILLA)
        canvas.drawText(pd.taglia(r.dettagli, spazioTesto), x, 62f, pd)

        // Parziali come pastiglie.
        val pc = testo(8f, BIANCO, 700)
        var cx = x
        r.parziali.forEach { p ->
            val t = p
            val w = pc.measureText(t) + 16f
            if (cx + w <= destra) {
                canvas.drawRoundRect(RectF(cx, 84f, cx + w, 100f), 8f, 8f, riempi(BIANCO, 45))
                canvas.drawText(t, cx + 8f, 95f, pc)
            }
            cx += w + 6f
        }
        y = FASCIA + 22f
    }

    private fun sezione(s: Sezione) {
        // Il titolo non resta solo in fondo alla pagina: deve starci anche il primo blocco della sezione.
        val primo = when {
            s.indicatori.isNotEmpty() -> 58f
            s.grafici.isNotEmpty() -> altezzaGrafico(s.grafici.first(), UTILE, stile)
            s.tabella != null -> 14f * 4
            else -> 22f
        }
        spazio(28f + primo)
        canvas.drawText(s.titolo, MARGINE, y + 13f, titolo(13f, VIOLA))
        canvas.drawRect(MARGINE, y + 19f, LARGHEZZA - MARGINE, y + 20.2f, riempi(LILLA))
        y += 28f
        indicatori(s.indicatori)
        s.grafici.forEach { g ->
            val h = altezzaGrafico(g, UTILE, stile)
            spazio(h)
            disegnaGrafico(canvas, g, MARGINE, y, UTILE, stile)
            y += h + 10f
        }
        s.tabella?.let { tabella(it) }
        s.nota?.let { nota(it) }
        y += 14f
    }

    /** Numeri chiave in riquadri lilla, tre per riga. */
    private fun indicatori(lista: List<Indicatore>) {
        val gap = 8f
        val w = (UTILE - 2 * gap) / 3f
        val h = 50f
        lista.chunked(3).forEach { riga ->
            spazio(h)
            riga.forEachIndexed { i, ind ->
                val x = MARGINE + i * (w + gap)
                canvas.drawRoundRect(RectF(x, y, x + w, y + h), 8f, 8f, riempi(LILLA_CHIARO))
                val pe = testo(7f, VIOLA, 800)
                canvas.drawText(pe.taglia(ind.etichetta, w - 16f), x + 8f, y + 13f, pe)
                canvas.drawText(ind.valore, x + 8f, y + 32f, titolo(17f, NOTTE))
                val pd = testo(6.6f, TENUE)
                canvas.drawText(pd.taglia(ind.dettaglio, w - 16f), x + 8f, y + 43f, pd)
            }
            y += h + gap
        }
        if (lista.isNotEmpty()) y += 2f
    }

    /** Testo piccolo a capo sulle parole. */
    private fun nota(frase: String) {
        val p = testo(7f, TENUE)
        val righe = mutableListOf<String>()
        var riga = ""
        frase.split(" ").forEach { parola ->
            val prova = if (riga.isEmpty()) parola else "$riga $parola"
            if (p.measureText(prova) > UTILE && riga.isNotEmpty()) {
                righe += riga
                riga = parola
            } else {
                riga = prova
            }
        }
        if (riga.isNotEmpty()) righe += riga
        righe.forEach {
            spazio(11f)
            canvas.drawText(it, MARGINE, y + 8f, p)
            y += 11f
        }
    }

    private fun tabella(t: Tabella) {
        val altezzaRiga = 14f
        val x = t.larghezze.runningFold(MARGINE) { acc, l -> acc + l }
        val intestazione = testo(7f, TENUE, 800)
        val cella = testo(8f, NOTTE)
        val gruppo = testo(7f, VIOLA, 800)

        fun scrivi(riga: List<String>, p: Paint) {
            riga.forEachIndexed { i, v ->
                val sinistra = i in t.aSinistra
                val larghezza = t.larghezze[i].toFloat()
                var s = v
                while (s.isNotEmpty() && p.measureText(s) > larghezza - 4f) s = s.dropLast(1)
                val xt = if (sinistra) x[i] + 3f else x[i] + (larghezza - p.measureText(s)) / 2f
                canvas.drawText(s, xt, y + 10f, p)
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
                        canvas.drawRect(inizio + 2f, y + 11.5f, fine - 2f, y + 12.3f, riempi(VIOLA))
                    }
                    col += quante
                }
                y += altezzaRiga
            }
            scrivi(t.intestazioni, intestazione)
            canvas.drawRect(MARGINE, y - 1f, x.last(), y + 0.5f, riempi(LILLA))
            y += 2f
        }

        spazio(altezzaRiga * 3)
        intestazioni()
        t.righe.forEachIndexed { n, riga ->
            if (y + altezzaRiga > ALTEZZA - MARGINE - 4f) {
                nuovaPagina()
                intestazioni()
            }
            if (n % 2 == 0) canvas.drawRoundRect(RectF(MARGINE, y, x.last(), y + altezzaRiga), 4f, 4f, riempi(LILLA_CHIARO))
            scrivi(riga, cella)
        }
        y += 4f
    }
}
