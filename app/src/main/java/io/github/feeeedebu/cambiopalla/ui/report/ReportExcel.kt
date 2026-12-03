package io.github.feeeedebu.cambiopalla.ui.report

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/*
 * Il report come cartella di lavoro Excel (.xlsx), per chi vuole rifare i conti o i grafici a modo suo:
 * un foglio "Riepilogo" con risultato e numeri chiave, poi un foglio per ogni sezione con le sue tabelle,
 * compresi i dati dei grafici. Numeri e percentuali sono numeri veri, non testo.
 * Il file è scritto a mano (è solo XML in uno zip): nessuna libreria da portarsi dietro.
 */

/** Una tabella del foglio: un titolo in grassetto, l'intestazione e le righe. */
internal data class BloccoFoglio(val titolo: String?, val intestazioni: List<String>, val righe: List<List<String>>)

internal data class Foglio(val nome: String, val blocchi: List<BloccoFoglio>)

/** I fogli del report, nell'ordine in cui compaiono. */
internal fun fogliDelReport(r: Report): List<Foglio> {
    val riepilogo = Foglio(
        "Riepilogo",
        listOf(
            BloccoFoglio(r.titolo, emptyList(), listOf(listOf(r.dettagli), listOf(r.esito, r.grande))),
            BloccoFoglio("Parziali", emptyList(), r.parziali.map { listOf(it) }),
        ) + r.sezioni.filter { it.indicatori.isNotEmpty() }.map { s ->
            BloccoFoglio(s.titolo, listOf("Voce", "Valore", "Dettaglio"), s.indicatori.map { listOf(it.etichetta, it.valore, it.dettaglio) })
        },
    )
    val sezioni = r.sezioni.mapNotNull { s ->
        val blocchi = s.grafici.mapNotNull { it.comeBlocco() } +
            listOfNotNull(s.tabella?.let { BloccoFoglio(null, it.intestazioni, it.righe) }) +
            listOfNotNull(s.nota?.let { BloccoFoglio(null, emptyList(), listOf(listOf(it))) })
        if (blocchi.isEmpty()) null else Foglio(s.titolo, blocchi)
    }
    return (listOf(riepilogo) + sezioni).nomiValidi()
}

/** I dati dietro un grafico, come tabella. */
private fun Grafico.comeBlocco(): BloccoFoglio? = when (this) {
    is Grafico.Andamento -> BloccoFoglio(
        titolo,
        listOf("Punto", "Noi", "Loro", "Scarto"),
        andamento.punteggi.drop(1).mapIndexed { i, p ->
            listOf("${i + 1}", "${p.noi}", "${p.loro}", "${p.scarto}" + if (p.correzione) " (correzione)" else "")
        },
    )
    is Grafico.Barre -> {
        // Nell'ordine della legenda, come sullo schermo; senza legenda, nell'ordine in cui compaiono.
        val voci = (legenda.orEmpty().map { it.first } + barre.flatMap { b -> b.parti.map { it.nome } }).distinct()
        BloccoFoglio(
            null,
            listOf("") + voci + "Totale",
            barre.map { b -> listOf(b.etichetta) + voci.map { v -> "${b.parti.filter { it.nome == v }.sumOf { it.valore }}" } + b.destra },
        )
    }
    is Grafico.Rotazioni -> BloccoFoglio(
        "Rotazioni",
        listOf("Rotazione", "Side-out vinti", "Side-out giocati", "Side-out %", "Break vinti", "Break giocati", "Break %"),
        righe.map { (rot, so, bp) ->
            listOf(rot, "${so.vinti}", "${so.totale}", so.quota.percento(), "${bp.vinti}", "${bp.totale}", bp.quota.percento())
        },
    )
    is Grafico.Linee -> BloccoFoglio(
        null,
        listOf("") + serie.map { it.nome },
        etichette.mapIndexed { i, e -> listOf(e) + serie.map { it.valori.getOrNull(i).percento() } },
    )
}

private fun Double?.percento(): String = this?.let { "${Math.round(it * 100)}%" } ?: ""

/** Excel vuole nomi di foglio diversi, al massimo di 31 caratteri e senza : \ / ? * [ ]. */
private fun List<Foglio>.nomiValidi(): List<Foglio> {
    val usati = mutableSetOf<String>()
    return map { f ->
        val base = f.nome.replace(Regex("""[:\\/?*\[\]]"""), " ").trim().ifEmpty { "Foglio" }.take(31)
        var nome = base
        var n = 2
        while (!usati.add(nome.lowercase())) nome = base.take(31 - " ($n)".length) + " (${n++})"
        f.copy(nome = nome)
    }
}

/** Scrive [r] come .xlsx in [out] (che resta aperto). */
fun scriviXlsx(r: Report, out: OutputStream) {
    val fogli = fogliDelReport(r)
    val zip = ZipOutputStream(out)
    fun voce(nome: String, testo: String) {
        zip.putNextEntry(ZipEntry(nome))
        zip.write(testo.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }
    voce(
        "[Content_Types].xml",
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
""" + fogli.indices.joinToString("") {
            """<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
"""
        } + "</Types>",
    )
    voce(
        "_rels/.rels",
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""",
    )
    voce(
        "xl/workbook.xml",
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets>""" + fogli.withIndex().joinToString("") { (i, f) ->
            """<sheet name="${f.nome.xml()}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
        } + "</sheets></workbook>",
    )
    voce(
        "xl/_rels/workbook.xml.rels",
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
""" + fogli.indices.joinToString("") {
            """<Relationship Id="rId${it + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${it + 1}.xml"/>
"""
        } + """<Relationship Id="rId${fogli.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""",
    )
    voce("xl/styles.xml", STILI)
    fogli.forEachIndexed { i, f -> voce("xl/worksheets/sheet${i + 1}.xml", foglioXml(f)) }
    zip.finish()
}

// Stili: 0 normale, 1 intestazione in grassetto, 2 percentuale, 3 titolo grande.
private const val STILE_INTESTAZIONE = 1
private const val STILE_PERCENTO = 2
private const val STILE_TITOLO = 3

private val STILI = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="3"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="14"/><color rgb="FF5B3FD9"/><name val="Calibri"/></font></fonts>
<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="4">
<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
<xf numFmtId="9" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>
</cellXfs>
</styleSheet>"""

private fun foglioXml(f: Foglio): String {
    val righe = StringBuilder()
    var n = 0
    fun riga(valori: List<String>, stile: Int = 0) {
        n++
        righe.append("<row r=\"$n\">")
        valori.forEachIndexed { c, v -> righe.append(cella("${colonna(c)}$n", v, stile)) }
        righe.append("</row>")
    }
    f.blocchi.forEachIndexed { i, b ->
        if (i > 0) n++ // una riga vuota tra un blocco e l'altro
        b.titolo?.let { riga(listOf(it), STILE_TITOLO) }
        if (b.intestazioni.isNotEmpty()) riga(b.intestazioni, STILE_INTESTAZIONE)
        b.righe.forEach { riga(it) }
    }
    // La prima colonna (nomi, voci) un po' più larga delle altre.
    return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<cols><col min="1" max="1" width="28" customWidth="1"/><col min="2" max="40" width="13" customWidth="1"/></cols>
<sheetData>$righe</sheetData></worksheet>"""
}

private val INTERO = Regex("""[+-]?\d+""")
private val PERCENTO = Regex("""[+-]?\d+(?:[.,]\d+)?%""")

/** Una cella: i numeri interi e le percentuali diventano numeri, il resto testo. */
internal fun cella(rif: String, v: String, stile: Int = 0): String {
    val s = if (stile == 0) "" else " s=\"$stile\""
    return when {
        v.isEmpty() -> ""
        stile != STILE_TITOLO && INTERO.matches(v) -> "<c r=\"$rif\"$s><v>${v.removePrefix("+")}</v></c>"
        stile != STILE_TITOLO && PERCENTO.matches(v) -> {
            val quota = v.dropLast(1).replace(',', '.').toDouble() / 100
            "<c r=\"$rif\" s=\"$STILE_PERCENTO\"><v>$quota</v></c>"
        }
        else -> "<c r=\"$rif\" t=\"inlineStr\"$s><is><t xml:space=\"preserve\">${v.xml()}</t></is></c>"
    }
}

/** 0 → A, 25 → Z, 26 → AA. */
internal fun colonna(i: Int): String = if (i < 26) ('A' + i).toString() else colonna(i / 26 - 1) + ('A' + i % 26)

private fun String.xml(): String = buildString {
    for (ch in this@xml) {
        when {
            ch == '&' -> append("&amp;")
            ch == '<' -> append("&lt;")
            ch == '>' -> append("&gt;")
            ch == '"' -> append("&quot;")
            ch < ' ' && ch != '\n' && ch != '\t' -> append(' ') // caratteri di controllo: non validi in XML
            else -> append(ch)
        }
    }
}
