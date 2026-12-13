package io.github.feeeedebu.cambiopalla.ui.report

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import io.github.feeeedebu.cambiopalla.data.Squadra
import io.github.feeeedebu.cambiopalla.data.percento

/*
 * I grafici del report si disegnano su un android.graphics.Canvas: lo stesso codice serve per la
 * schermata (Canvas di Compose) e per il PDF (PdfDocument). Le misure sono in unità astratte:
 * dp sullo schermo, punti tipografici nel PDF; [StileGrafici.corpo] è la dimensione del testo piccolo
 * e tutte le altre misure ne sono multipli.
 */

/** Colori ARGB dei grafici. [suToni] è il colore del testo scritto sopra ogni tono. */
class ColoriGrafici(
    val toni: Map<Tono, Int>,
    val suToni: Map<Tono, Int>,
    val testo: Int,
    val tenue: Int,
    val griglia: Int,
    /** Fondo delle barre (la parte vuota). */
    val fondo: Int,
)

private const val NOTTE = 0xFF23194D.toInt()
private const val BIANCO = 0xFFFFFFFF.toInt()

val ColoriChiari = ColoriGrafici(
    toni = mapOf(
        Tono.NOI to 0xFF5B3FD9.toInt(),
        Tono.NOI_TENUE to 0xFFA898F0.toInt(),
        Tono.GIALLO to 0xFFFFC83D.toInt(),
        Tono.NEUTRO to 0xFFD6D0F2.toInt(),
        Tono.LORO_TENUE to 0xFFFFB49E.toInt(),
        Tono.LORO to 0xFFFF7A59.toInt(),
    ),
    suToni = mapOf(
        Tono.NOI to BIANCO,
        Tono.NOI_TENUE to NOTTE,
        Tono.GIALLO to NOTTE,
        Tono.NEUTRO to NOTTE,
        Tono.LORO_TENUE to NOTTE,
        Tono.LORO to 0xFF3B0D00.toInt(),
    ),
    testo = NOTTE,
    tenue = 0xFF544D7A.toInt(),
    griglia = 0xFFD6D0F2.toInt(),
    fondo = 0xFFF1EEFF.toInt(),
)

val ColoriScuri = ColoriGrafici(
    toni = mapOf(
        Tono.NOI to 0xFFC9BFFF.toInt(),
        Tono.NOI_TENUE to 0xFF7E6BE0.toInt(),
        Tono.GIALLO to 0xFFFFC83D.toInt(),
        Tono.NEUTRO to 0xFF4A4468.toInt(),
        Tono.LORO_TENUE to 0xFFB8573F.toInt(),
        Tono.LORO to 0xFFFF7A59.toInt(),
    ),
    suToni = mapOf(
        Tono.NOI to 0xFF2B1A84.toInt(),
        Tono.NOI_TENUE to BIANCO,
        Tono.GIALLO to NOTTE,
        Tono.NEUTRO to 0xFFE7E2FF.toInt(),
        Tono.LORO_TENUE to BIANCO,
        Tono.LORO to 0xFF3B0D00.toInt(),
    ),
    testo = 0xFFE7E2FF.toInt(),
    tenue = 0xFFCBC4EA.toInt(),
    griglia = 0xFF3A3557.toInt(),
    fondo = 0xFF211C3B.toInt(),
)

/**
 * Caratteri, misure e colori dei grafici. [proporzione] è l'altezza del grafico dell'andamento
 * rispetto alla larghezza (più bassa nel PDF, dove la pagina è larga); [altezzaMassima] la ferma
 * quando la larghezza è tanta rispetto all'altezza (il telefono girato in orizzontale).
 */
class StileGrafici(
    val testo: Typeface?,
    val titoli: Typeface?,
    val corpo: Float,
    val proporzione: Float,
    val colori: ColoriGrafici,
    val altezzaMassima: Float = Float.MAX_VALUE,
) {
    fun pennello(dimensione: Float, colore: Int, peso: Int = 400, titolo: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dimensione
        color = colore
        typeface = if (titolo) titoli else testo
        // Font variabili: il peso si sceglie con l'asse wght; se non si può, grassetto simulato.
        if (!setFontVariationSettings("'wght' $peso") && peso >= 600 && typeface?.isBold != true) isFakeBoldText = true
    }

    fun tono(t: Tono) = colori.toni.getValue(t)
    fun suTono(t: Tono) = colori.suToni.getValue(t)
}

private fun riempi(colore: Int, alfa: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = colore
    alpha = alfa
}

/** Accorcia [testo] con "…" finché non sta in [larghezza]. */
internal fun Paint.taglia(testo: String, larghezza: Float): String {
    if (measureText(testo) <= larghezza) return testo
    var t = testo
    while (t.isNotEmpty() && measureText("$t…") > larghezza) t = t.dropLast(1)
    return "$t…"
}

// --- Misure comuni ---

private fun StileGrafici.rigaLegenda() = corpo * 1.5f

private fun StileGrafici.righeLegenda(voci: List<Pair<String, Tono>>, larghezza: Float): List<List<Pair<String, Tono>>> {
    val p = pennello(corpo * 0.85f, colori.testo)
    val righe = mutableListOf<MutableList<Pair<String, Tono>>>()
    var occupata = 0f
    voci.forEach { v ->
        val w = corpo * 0.8f + corpo * 0.35f + p.measureText(v.first) + corpo * 1.1f
        if (righe.isEmpty() || occupata + w > larghezza) {
            righe += mutableListOf<Pair<String, Tono>>()
            occupata = 0f
        }
        righe.last() += v
        occupata += w
    }
    return righe
}

private fun StileGrafici.altezzaPlot(larghezza: Float) = maxOf(minOf(larghezza * proporzione, altezzaMassima), corpo * 7f)

private fun StileGrafici.rigaBarra() = corpo * 2.3f

private fun StileGrafici.rigaRotazione() = corpo * 3.3f

fun altezzaGrafico(g: Grafico, larghezza: Float, s: StileGrafici): Float = when (g) {
    is Grafico.Andamento -> s.corpo * 2f + s.altezzaPlot(larghezza) + s.corpo * 0.5f + g.didascalia.size * s.corpo * 1.45f
    is Grafico.Barre -> {
        val legenda = g.legenda?.let { s.righeLegenda(it, larghezza).size * s.rigaLegenda() + s.corpo * 0.3f } ?: 0f
        legenda + g.barre.sumOf { b ->
            val sotto = if (g.legenda == null) {
                s.righeLegenda(b.parti.map { "${it.nome} ${it.valore}" to it.tono }, larghezza - s.corpo * 6.2f).size * s.rigaLegenda() +
                    s.corpo * 0.4f
            } else {
                0f
            }
            (s.rigaBarra() + sotto).toDouble()
        }.toFloat()
    }
    is Grafico.Rotazioni -> s.righeLegenda(VOCI_ROTAZIONI, larghezza).size * s.rigaLegenda() + s.corpo * 0.3f +
        maxOf(g.righe.size, 1) * s.rigaRotazione()
    is Grafico.Linee -> s.righeLegenda(g.voci, larghezza).size * s.rigaLegenda() + s.corpo * 0.8f +
        s.altezzaPlot(larghezza) + s.corpo * 1.6f
}

fun disegnaGrafico(c: Canvas, g: Grafico, x: Float, y: Float, larghezza: Float, s: StileGrafici) {
    when (g) {
        is Grafico.Andamento -> andamento(c, g, x, y, larghezza, s)
        is Grafico.Barre -> barre(c, g, x, y, larghezza, s)
        is Grafico.Rotazioni -> rotazioni(c, g, x, y, larghezza, s)
        is Grafico.Linee -> linee(c, g, x, y, larghezza, s)
    }
}

// --- Linee (partita dopo partita) ---

private val Grafico.Linee.voci: List<Pair<String, Tono>> get() = serie.map { it.nome to it.tono }

private fun linee(c: Canvas, g: Grafico.Linee, x: Float, y: Float, w: Float, s: StileGrafici) {
    val k = s.corpo
    val y0 = legenda(c, g.voci, x, y, w, s) + k * 0.8f
    val y1 = y0 + s.altezzaPlot(w)
    val x0 = x + k * 3f
    val x1 = x + w - k * 0.8f
    val n = g.etichette.size
    fun xi(i: Int) = if (n <= 1) (x0 + x1) / 2f else x0 + (x1 - x0) * i / (n - 1)
    fun yv(v: Double) = y1 - v.coerceIn(0.0, 1.0).toFloat() * (y1 - y0)

    // Griglia ogni 25%, con la scala a sinistra.
    val griglia = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = s.colori.griglia
        strokeWidth = k * 0.08f
        pathEffect = DashPathEffect(floatArrayOf(k * 0.3f, k * 0.3f), 0f)
    }
    val pa = s.pennello(k * 0.8f, s.colori.tenue, 600)
    listOf(0.0, 0.25, 0.5, 0.75, 1.0).forEach { v ->
        c.drawLine(x0, yv(v), x1, yv(v), griglia)
        val t = "${Math.round(v * 100)}%"
        c.drawText(t, x0 - k * 0.5f - pa.measureText(t), yv(v) + k * 0.3f, pa)
    }

    // Una linea per serie: si interrompe dove manca il valore; un pallino per ogni punto.
    val tratto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = k * 0.2f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    g.serie.forEach { serie ->
        tratto.color = s.tono(serie.tono)
        val linea = Path()
        var aperta = false
        serie.valori.forEachIndexed { i, v ->
            if (v == null) {
                aperta = false
            } else {
                if (aperta) linea.lineTo(xi(i), yv(v)) else linea.moveTo(xi(i), yv(v))
                aperta = true
            }
        }
        c.drawPath(linea, tratto)
        serie.valori.forEachIndexed { i, v -> if (v != null) c.drawCircle(xi(i), yv(v), k * 0.32f, riempi(s.tono(serie.tono))) }
    }

    // Etichette in basso: se non ci stanno tutte se ne mostra una ogni tanto, a partire dalla prima.
    val pe = s.pennello(k * 0.75f, s.colori.tenue, 600)
    val larga = (g.etichette.maxOfOrNull { pe.measureText(it) } ?: 0f) + k * 0.6f
    val passo = if (n <= 1) 1 else maxOf(1, kotlin.math.ceil(larga / ((x1 - x0) / (n - 1))).toInt())
    g.etichette.forEachIndexed { i, t ->
        if (i % passo == 0) {
            val tx = (xi(i) - pe.measureText(t) / 2f).coerceIn(x, x + w - pe.measureText(t))
            c.drawText(t, tx, y1 + k * 1.3f, pe)
        }
    }
}

/** Disegna una legenda (quadratino + testo, su più righe se serve) e dice dove finisce. */
private fun legenda(c: Canvas, voci: List<Pair<String, Tono>>, x: Float, y: Float, larghezza: Float, s: StileGrafici): Float {
    val k = s.corpo
    val p = s.pennello(k * 0.85f, s.colori.testo, 600)
    var yy = y
    s.righeLegenda(voci, larghezza).forEach { riga ->
        var xx = x
        val q = k * 0.8f
        val alto = yy + (s.rigaLegenda() - q) / 2f
        riga.forEach { (testo, tono) ->
            c.drawRoundRect(RectF(xx, alto, xx + q, alto + q), q * 0.25f, q * 0.25f, riempi(s.tono(tono)))
            xx += q + k * 0.35f
            c.drawText(testo, xx, alto + q * 0.9f, p)
            xx += p.measureText(testo) + k * 1.1f
        }
        yy += s.rigaLegenda()
    }
    return yy
}

// --- Andamento del set ---

private fun andamento(c: Canvas, g: Grafico.Andamento, x: Float, y: Float, w: Float, s: StileGrafici) {
    val k = s.corpo
    val a = g.andamento
    val p = a.punteggi
    c.drawText(g.titolo, x, y + k * 1.3f, s.pennello(k * 1.2f, s.colori.testo, 600, titolo = true))

    val y0 = y + k * 2f
    val y1 = y0 + s.altezzaPlot(w)
    val x0 = x + k * 2.4f
    val x1 = x + w
    val passi = (p.size - 1).coerceAtLeast(1)
    val massimo = maxOf(2, p.maxOf { it.scarto })
    val minimo = minOf(-2, p.minOf { it.scarto })
    val ampiezza = (massimo - minimo).toFloat()
    fun xi(i: Int) = x0 + (x1 - x0) * i / passi
    fun ys(v: Int) = y0 + (massimo - v) / ampiezza * (y1 - y0)
    val zero = ys(0)

    // Le serie più lunghe di ciascuna squadra, come fasce dietro al grafico.
    var etichettaNoi: ClosedFloatingPointRange<Float>? = null
    for (chi in Squadra.entries) {
        val serie = a.serieMigliore(chi)?.takeIf { it.punti >= 3 } ?: continue
        val tono = if (chi == Squadra.NOI) Tono.NOI else Tono.LORO
        c.drawRect(xi(serie.inizio), y0, xi(serie.fine), y1, riempi(s.tono(tono), 38))
        val testo = "${serie.punti} di fila"
        val pt = s.pennello(k * 0.85f, s.colori.testo, 700)
        val lt = pt.measureText(testo)
        val tx = ((xi(serie.inizio) + xi(serie.fine)) / 2f - lt / 2f).coerceIn(x0, (x1 - lt).coerceAtLeast(x0))
        // In alto per tutte e due (per gli avversari lì di solito c'è spazio, la loro area è sotto lo zero);
        // se però toccherebbe l'etichetta della nostra serie, quella degli avversari va in basso.
        val tocca = etichettaNoi?.let { tx < it.endInclusive + k * 0.5f && tx + lt > it.start - k * 0.5f } == true
        c.drawText(testo, tx, if (chi == Squadra.LORO && tocca) y1 - k * 0.35f else y0 + k * 1.0f, pt)
        if (chi == Squadra.NOI) etichettaNoi = tx..(tx + lt)
    }

    // Righe ogni 5 punti di scarto.
    val griglia = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = s.colori.griglia
        strokeWidth = k * 0.08f
        pathEffect = DashPathEffect(floatArrayOf(k * 0.3f, k * 0.3f), 0f)
    }
    var v = 5
    while (v <= massimo) { c.drawLine(x0, ys(v), x1, ys(v), griglia); v += 5 }
    v = -5
    while (v >= minimo) { c.drawLine(x0, ys(v), x1, ys(v), griglia); v -= 5 }

    // Area tra la linea e lo zero: viola sopra (avanti noi), corallo sotto (avanti loro).
    val area = Path().apply {
        moveTo(xi(0), zero)
        p.forEachIndexed { i, q -> lineTo(xi(i), ys(q.scarto)) }
        lineTo(xi(p.size - 1), zero)
        close()
    }
    c.save(); c.clipRect(x0, y0, x1, zero); c.drawPath(area, riempi(s.tono(Tono.NOI), 70)); c.restore()
    c.save(); c.clipRect(x0, zero, x1, y1); c.drawPath(area, riempi(s.tono(Tono.LORO), 90)); c.restore()
    c.drawLine(x0, zero, x1, zero, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = s.colori.tenue; strokeWidth = k * 0.1f })

    // La linea dello scarto; i salti dovuti a una correzione a mano sono tratteggiati.
    val linea = Path().apply { moveTo(xi(0), ys(p[0].scarto)) }
    val correzioni = Path()
    for (i in 1 until p.size) {
        if (p[i].correzione) {
            correzioni.moveTo(xi(i - 1), ys(p[i - 1].scarto))
            correzioni.lineTo(xi(i), ys(p[i].scarto))
            linea.moveTo(xi(i), ys(p[i].scarto))
        } else {
            linea.lineTo(xi(i), ys(p[i].scarto))
        }
    }
    val tratto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = k * 0.2f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    c.save(); c.clipRect(x0 - k, y0 - k, x1 + k, zero); tratto.color = s.tono(Tono.NOI); c.drawPath(linea, tratto); c.restore()
    c.save(); c.clipRect(x0 - k, zero, x1 + k, y1 + k); tratto.color = s.tono(Tono.LORO); c.drawPath(linea, tratto); c.restore()
    tratto.color = s.colori.tenue
    tratto.pathEffect = DashPathEffect(floatArrayOf(k * 0.35f, k * 0.35f), 0f)
    c.drawPath(correzioni, tratto)

    // Timeout: un pallino con la T nel colore di chi l'ha chiamato.
    a.timeout.forEach { (i, chi) ->
        val tono = if (chi == Squadra.NOI) Tono.NOI else Tono.LORO
        val cx = xi(i)
        val cy = ys(p[i].scarto)
        c.drawCircle(cx, cy, k * 0.62f, riempi(s.tono(tono)))
        val pt = s.pennello(k * 0.75f, s.suTono(tono), 800)
        c.drawText("T", cx - pt.measureText("T") / 2f, cy + k * 0.27f, pt)
    }

    // Scala dello scarto, a sinistra.
    val pa = s.pennello(k * 0.8f, s.colori.tenue, 600)
    fun etichetta(t: String, yy: Float) = c.drawText(t, x0 - k * 0.4f - pa.measureText(t), yy, pa)
    etichetta("+$massimo", y0 + k * 0.7f)
    etichetta("0", zero + k * 0.3f)
    etichetta("−${-minimo}", y1)

    // Didascalia: le serie più lunghe, una riga per squadra.
    var yy = y1 + k * 0.5f
    val pd = s.pennello(k * 0.9f, s.colori.testo)
    g.didascalia.forEach { (tono, testo) ->
        val q = k * 0.7f
        val alto = yy + (k * 1.45f - q) / 2f
        c.drawRoundRect(RectF(x, alto, x + q, alto + q), q / 2f, q / 2f, riempi(s.tono(tono)))
        c.drawText(pd.taglia(testo, w - q - k * 0.5f), x + q + k * 0.5f, alto + q * 0.92f, pd)
        yy += k * 1.45f
    }
}

// --- Barre divise in parti ---

private fun barre(c: Canvas, g: Grafico.Barre, x: Float, y: Float, w: Float, s: StileGrafici) {
    val k = s.corpo
    var yy = y
    g.legenda?.let { yy = legenda(c, it, x, yy, w, s) + k * 0.3f }
    val sinistra = k * 6.2f
    val destra = k * 2.6f
    val bx0 = x + sinistra
    val bx1 = x + w - destra
    val massimo = g.barre.maxOfOrNull { b -> b.parti.sumOf { it.valore } }?.coerceAtLeast(1) ?: 1
    val pe = s.pennello(k, s.colori.testo, 700)
    val pn = s.pennello(k * 0.85f, s.colori.testo, 700)
    g.barre.forEach { b ->
        val totale = b.parti.sumOf { it.valore }
        val alta = k * 1.6f
        val top = yy + (s.rigaBarra() - alta) / 2f
        val base = top + alta / 2f + k * 0.35f
        c.drawText(pe.taglia(b.etichetta, sinistra - k * 0.4f), x, base, pe)
        c.drawText(b.destra, x + w - pe.measureText(b.destra), base, pe)
        val raggio = alta * 0.3f
        c.drawRoundRect(RectF(bx0, top, bx1, top + alta), raggio, raggio, riempi(s.colori.fondo))
        val scala = (bx1 - bx0) / (if (g.normalizzate) totale.coerceAtLeast(1) else massimo)
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(bx0, top, bx0 + totale * scala, top + alta), raggio, raggio, Path.Direction.CW) })
        var cx = bx0
        b.parti.forEach { parte ->
            val lw = parte.valore * scala
            c.drawRect(cx, top, cx + lw, top + alta, riempi(s.tono(parte.tono)))
            // Il valore dentro il pezzo, se ci sta.
            val t = "${parte.valore}"
            pn.color = s.suTono(parte.tono)
            if (pn.measureText(t) + k * 0.6f <= lw) c.drawText(t, cx + (lw - pn.measureText(t)) / 2f, base - k * 0.05f, pn)
            cx += lw
        }
        c.restore()
        yy += s.rigaBarra()
        if (g.legenda == null) {
            yy = legenda(c, b.parti.map { "${it.nome} ${it.valore}" to it.tono }, bx0, yy, w - sinistra, s) + k * 0.4f
        }
    }
}

// --- Rotazioni ---

private val VOCI_ROTAZIONI = listOf("Side-out (in ricezione)" to Tono.NOI, "Break-point (al servizio)" to Tono.GIALLO)

private fun rotazioni(c: Canvas, g: Grafico.Rotazioni, x: Float, y: Float, w: Float, s: StileGrafici) {
    val k = s.corpo
    var yy = legenda(c, VOCI_ROTAZIONI, x, y, w, s) + k * 0.3f
    val sinistra = k * 2.8f
    val destra = k * 5.4f
    val bx0 = x + sinistra
    val bx1 = x + w - destra
    val pr = s.pennello(k * 1.1f, s.colori.testo, 600, titolo = true)
    val pv = s.pennello(k * 0.85f, s.colori.testo, 600)
    if (g.righe.isEmpty()) {
        c.drawText("Nessuno scambio registrato", x, yy + k * 1.5f, pv)
        return
    }
    g.righe.forEach { (rot, so, bp) ->
        val alta = k * 1.05f
        val t1 = yy + k * 0.5f
        val t2 = t1 + alta + k * 0.35f
        c.drawText(rot, x, (t1 + t2 + alta) / 2f + k * 0.35f, pr)
        listOf(Triple(t1, so, Tono.NOI), Triple(t2, bp, Tono.GIALLO)).forEach { (top, r, tono) ->
            val raggio = alta / 2f
            c.drawRoundRect(RectF(bx0, top, bx1, top + alta), raggio, raggio, riempi(s.colori.fondo))
            val quota = (r.quota ?: 0.0).toFloat()
            if (quota > 0f) {
                c.drawRoundRect(RectF(bx0, top, bx0 + maxOf((bx1 - bx0) * quota, alta), top + alta), raggio, raggio, riempi(s.tono(tono)))
            }
            val testo = if (r.totale == 0) "–" else "${r.quota.percento()} · ${r.vinti}/${r.totale}"
            c.drawText(testo, bx1 + k * 0.5f, top + alta * 0.85f, pv)
        }
        yy += s.rigaRotazione()
    }
}
