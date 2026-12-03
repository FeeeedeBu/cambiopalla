package io.github.feeeedebu.cambiopalla.data

import org.w3c.dom.Element
import java.io.InputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalTime
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/*
 * Import del calendario da un file CSV o Excel (.xlsx), come quelli dei comitati o fatti a mano.
 * Le colonne si riconoscono dall'intestazione (data, ora, squadra casa/ospite o avversario, palestra, giornata);
 * con un calendario di tutto il girone si tengono solo le partite della nostra squadra.
 * Qui c'è solo la lettura: cosa importare lo decide l'utente nell'anteprima.
 */

/** Le colonne che servono all'import. */
enum class CampoImport { DATA, ORA, CASA, OSPITE, AVVERSARIO, IN_CASA, LUOGO, GIORNATA }

/** Il file letto: dove stanno le colonne, le righe di dati e le squadre che compaiono (le più frequenti prima). */
data class LetturaCalendario(
    val colonne: Map<CampoImport, Int>,
    /** Le righe sotto l'intestazione, con il loro numero nel file (da 1). */
    val righe: List<Pair<Int, List<String>>>,
    val squadre: List<String>,
) {
    /** Calendario con squadra di casa e ospite: bisogna sapere qual è la nostra. */
    val conCasaEOspite: Boolean get() = CampoImport.CASA in colonne && CampoImport.OSPITE in colonne
}

/** Una partita trovata nel file; con [problemi] non si può importare, gli [avvisi] sono solo da controllare. */
data class PartitaImportata(
    val riga: Int,
    val data: LocalDate?,
    val ora: LocalTime?,
    val avversario: String,
    val inCasa: Boolean,
    val luogo: String,
    val giornata: Int?,
    val problemi: List<String> = emptyList(),
    val avvisi: List<String> = emptyList(),
) {
    val valida: Boolean get() = problemi.isEmpty()
}

data class Interpretazione(
    val partite: List<PartitaImportata>,
    /** Righe di partite tra altre squadre (calendario di tutto il girone), lasciate fuori. */
    val altre: Int,
)

class FileNonValido(messaggio: String) : Exception(messaggio)

/** Legge il file come tabella di testo: .xlsx se è uno zip, altrimenti CSV. */
fun leggiTabella(byte: ByteArray): List<List<String>> =
    if (byte.size > 4 && byte[0] == 'P'.code.toByte() && byte[1] == 'K'.code.toByte()) leggiXlsx(byte.inputStream()) else leggiCsv(decodifica(byte))

/** UTF-8 se il file lo è, altrimenti Windows-1252 (i CSV salvati da Excel in italiano). */
private fun decodifica(byte: ByteArray): String {
    val utf8 = Charsets.UTF_8.newDecoder()
    return try {
        utf8.decode(java.nio.ByteBuffer.wrap(byte)).toString()
    } catch (_: java.nio.charset.CharacterCodingException) {
        String(byte, charset("windows-1252"))
    }.removePrefix("﻿")
}

/** CSV con separatore ";" (Excel in italiano), "," o tabulazione, scelto guardando la prima riga; virgolette come da RFC 4180. */
fun leggiCsv(testo: String): List<List<String>> {
    val prima = testo.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
    val separatore = listOf(';', ',', '\t').maxBy { s -> prima.count { it == s } }
    val righe = mutableListOf<List<String>>()
    var riga = mutableListOf<String>()
    val campo = StringBuilder()
    var virgolette = false
    var i = 0
    fun chiudiCampo() { riga += campo.toString().trim(); campo.clear() }
    fun chiudiRiga() { chiudiCampo(); if (riga.any { it.isNotEmpty() }) righe += riga; riga = mutableListOf() }
    while (i < testo.length) {
        val c = testo[i]
        when {
            virgolette && c == '"' && testo.getOrNull(i + 1) == '"' -> { campo.append('"'); i++ }
            c == '"' -> virgolette = !virgolette
            virgolette -> campo.append(c)
            c == separatore -> chiudiCampo()
            c == '\n' -> chiudiRiga()
            c == '\r' -> {}
            else -> campo.append(c)
        }
        i++
    }
    if (campo.isNotEmpty() || riga.isNotEmpty()) chiudiRiga()
    return righe
}

/** Il primo foglio di un .xlsx come tabella di testo; i numeri restano come li scrive Excel (le date come numeri seriali). */
fun leggiXlsx(input: InputStream): List<List<String>> {
    val parti = mutableMapOf<String, ByteArray>()
    ZipInputStream(input).use { zip ->
        generateSequence { zip.nextEntry }.forEach { e ->
            if (e.name.endsWith(".xml") || e.name.endsWith(".rels")) parti[e.name.removePrefix("/")] = zip.readBytes()
        }
    }
    val builder = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }.newDocumentBuilder()
    fun xml(nome: String) = parti[nome]?.let { builder.parse(it.inputStream()).documentElement }
    fun Element.figli(tag: String): List<Element> {
        val nodi = getElementsByTagName(tag)
        return (0 until nodi.length).map { nodi.item(it) as Element }
    }

    val condivise = xml("xl/sharedStrings.xml")?.figli("si")?.map { si -> si.figli("t").joinToString("") { it.textContent } }.orEmpty()

    // Il primo foglio della cartella, seguendo le relazioni del workbook.
    val primoId = xml("xl/workbook.xml")?.figli("sheet")?.firstOrNull()?.getAttribute("r:id")
    val destinazione = xml("xl/_rels/workbook.xml.rels")?.figli("Relationship")?.firstOrNull { it.getAttribute("Id") == primoId }
        ?.getAttribute("Target")
    val percorso = destinazione?.let { if (it.startsWith("/")) it.removePrefix("/") else "xl/$it" } ?: "xl/worksheets/sheet1.xml"
    val foglio = xml(percorso) ?: parti.keys.filter { it.startsWith("xl/worksheets/") && it.endsWith(".xml") }.minOrNull()?.let { xml(it) }
        ?: throw FileNonValido("Nel file Excel non c'è nessun foglio.")

    return foglio.figli("row").map { row ->
        val celle = sortedMapOf<Int, String>()
        row.figli("c").forEachIndexed { i, c ->
            val colonna = c.getAttribute("r").takeIf { it.isNotEmpty() }?.let { indiceColonna(it) } ?: i
            val v = c.figli("v").firstOrNull()?.textContent
            celle[colonna] = when (c.getAttribute("t")) {
                "s" -> v?.toIntOrNull()?.let { condivise.getOrNull(it) }.orEmpty()
                "inlineStr" -> c.figli("t").joinToString("") { it.textContent }
                else -> v.orEmpty()
            }.trim()
        }
        if (celle.isEmpty()) emptyList() else (0..celle.lastKey()).map { celle[it].orEmpty() }
    }.filter { r -> r.any { it.isNotEmpty() } }
}

/** "B12" → 1, "AA3" → 26. */
private fun indiceColonna(rif: String): Int = rif.takeWhile { it.isLetter() }.uppercase().fold(0) { n, c -> n * 26 + (c - 'A' + 1) } - 1

/** Minuscolo, senza accenti né simboli: per confrontare intestazioni e nomi di squadra. */
internal fun normalizza(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()
        .replace(Regex("[^a-z0-9]+"), " ").trim()

/** Che colonna è, dall'intestazione; null se non serve. */
private fun campoDi(intestazione: String): CampoImport? {
    val n = normalizza(intestazione)
    val parole = n.split(' ').toSet()
    return when {
        n.isEmpty() -> null
        "giornata" in parole || n in setOf("g", "gg", "giorn", "turno", "gior") -> CampoImport.GIORNATA
        n == "c t" || n == "in casa" || ("casa" in parole && parole.any { it.startsWith("trasf") }) -> CampoImport.IN_CASA
        parole.any { it in setOf("ospite", "ospiti", "away", "ospitata") } || n == "squadra 2" -> CampoImport.OSPITE
        parole.any { it in setOf("casa", "home", "ospitante", "locale") } || n == "squadra 1" -> CampoImport.CASA
        parole.any { it.startsWith("avversar") || it == "contro" || it == "opponent" } -> CampoImport.AVVERSARIO
        parole.any { it in setOf("data", "date", "giorno") } -> CampoImport.DATA
        parole.any { it in setOf("ora", "orario", "ore", "time", "inizio") } || n == "h" -> CampoImport.ORA
        parole.any { it in setOf("luogo", "palestra", "campo", "impianto", "indirizzo", "palazzetto", "location", "dove", "palasport") } ->
            CampoImport.LUOGO
        else -> null
    }
}

private val VALORI_IN_CASA = setOf("si", "s", "no", "n", "c", "t", "casa", "trasferta", "in casa", "fuori", "x", "1", "0", "h", "a")

/**
 * Trova l'intestazione (tra le prime righe, la prima con una colonna data) e le colonne.
 * Una colonna "Casa" che contiene sì/no o C/T dice se si gioca in casa, non è la squadra di casa.
 */
fun leggiCalendario(tabella: List<List<String>>): LetturaCalendario {
    val indice = tabella.take(15).indexOfFirst { r -> r.any { campoDi(it) == CampoImport.DATA } }
    if (indice < 0) throw FileNonValido("Non trovo la colonna della data: serve un'intestazione come \"Data\".")
    val intestazione = tabella[indice]
    val righe = tabella.withIndex().drop(indice + 1).map { (i, r) -> (i + 1) to r }
    val colonne = mutableMapOf<CampoImport, Int>()
    intestazione.forEachIndexed { i, h ->
        var campo = campoDi(h) ?: return@forEachIndexed
        if (campo == CampoImport.CASA && righe.all { (_, r) -> normalizza(r.getOrNull(i).orEmpty()) in VALORI_IN_CASA + "" }) campo = CampoImport.IN_CASA
        colonne.putIfAbsent(campo, i)
    }
    // Più colonne che sembrano la data (per esempio "Giorno" con sab/dom e "Data"): vale quella con più date leggibili.
    intestazione.indices.filter { campoDi(intestazione[it]) == CampoImport.DATA }
        .maxByOrNull { i -> righe.count { (_, r) -> leggiData(r.getOrNull(i).orEmpty()) != null } }
        ?.let { colonne[CampoImport.DATA] = it }
    if (CampoImport.AVVERSARIO !in colonne && !(CampoImport.CASA in colonne && CampoImport.OSPITE in colonne)) {
        throw FileNonValido("Non trovo le squadre: servono le colonne \"Squadra casa\" e \"Ospite\", oppure \"Avversario\".")
    }
    val squadre = if (CampoImport.CASA in colonne && CampoImport.OSPITE in colonne) {
        righe.flatMap { (_, r) -> listOf(r.getOrNull(colonne.getValue(CampoImport.CASA)), r.getOrNull(colonne.getValue(CampoImport.OSPITE))) }
            .filterNotNull().filter { it.isNotBlank() }
            .groupBy { normalizza(it) }.values.sortedByDescending { it.size }.map { it.first() }
    } else {
        emptyList()
    }
    return LetturaCalendario(colonne, righe.filter { (_, r) -> r.any { it.isNotBlank() } }, squadre)
}

/** true se [nome] è la nostra squadra: stesso nome, o uno contiene l'altro a parole intere (sponsor aggiunti o tolti). */
internal fun eNostra(nome: String, nostra: String): Boolean {
    val a = normalizza(nome)
    val b = normalizza(nostra)
    if (a.isEmpty() || b.isEmpty()) return false
    return a == b || (minOf(a.length, b.length) >= 4 && (" $a ".contains(" $b ") || " $b ".contains(" $a ")))
}

/** Le partite del file; con squadra di casa e ospite tiene solo quelle di [nostraSquadra]. */
fun interpretaCalendario(l: LetturaCalendario, nostraSquadra: String): Interpretazione {
    fun List<String>.di(c: CampoImport) = l.colonne[c]?.let { getOrNull(it) }.orEmpty().trim()
    var altre = 0
    val partite = l.righe.mapNotNull { (n, r) ->
        val problemi = mutableListOf<String>()
        val avvisi = mutableListOf<String>()
        val avversario: String
        val inCasa: Boolean
        if (l.conCasaEOspite) {
            val casa = r.di(CampoImport.CASA)
            val ospite = r.di(CampoImport.OSPITE)
            when {
                eNostra(casa, nostraSquadra) -> { avversario = ospite; inCasa = true }
                eNostra(ospite, nostraSquadra) -> { avversario = casa; inCasa = false }
                else -> { altre++; return@mapNotNull null }
            }
        } else {
            avversario = r.di(CampoImport.AVVERSARIO)
            val dove = normalizza(r.di(CampoImport.IN_CASA))
            inCasa = when {
                CampoImport.IN_CASA !in l.colonne || dove.isEmpty() -> {
                    avvisi += "casa o trasferta non indicato: messa in casa"
                    true
                }
                dove in setOf("no", "n", "t", "trasferta", "fuori", "0", "a") -> false
                else -> true
            }
        }
        if (avversario.isBlank()) problemi += "manca l'avversario"
        val dataTesto = r.di(CampoImport.DATA)
        val data = leggiData(dataTesto)
        if (data == null) problemi += if (dataTesto.isBlank()) "manca la data" else "data non riconosciuta: \"$dataTesto\""
        // L'ora può stare nella sua colonna o insieme alla data.
        val ora = leggiOra(r.di(CampoImport.ORA)) ?: leggiOraDallaData(dataTesto)
        if (ora == null && data != null) avvisi += "ora mancante: da correggere"
        PartitaImportata(
            riga = n,
            data = data,
            ora = ora,
            avversario = avversario,
            inCasa = inCasa,
            luogo = r.di(CampoImport.LUOGO),
            giornata = Regex("\\d+").find(r.di(CampoImport.GIORNATA))?.value?.toIntOrNull(),
            problemi = problemi,
            avvisi = avvisi,
        )
    }
    return Interpretazione(partite, altre)
}

private val DATA_ITALIANA = Regex("""(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{2,4})""")
private val DATA_ISO = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")
private val ORA = Regex("""(\d{1,2})[:.](\d{2})""")
private val NUMERO = Regex("""\d+(\.\d+)?""")
private val ORA_CON_PUNTO = Regex("""\d{1,2}\.\d{2}""")

/** Giorno di Excel 0: le date nei file .xlsx sono giorni da qui. */
private val EPOCA_EXCEL = LocalDate.of(1899, 12, 30)

/** 12/10/2026, 12-10-26, 2026-10-12, "sab 12.10.2026 ore 18:00" o il numero seriale di Excel. */
internal fun leggiData(s: String): LocalDate? {
    val t = s.trim()
    if (NUMERO.matches(t)) {
        val giorni = t.toDouble().toLong()
        return if (giorni in 20_000..80_000) EPOCA_EXCEL.plusDays(giorni) else null
    }
    DATA_ISO.find(t)?.let { m ->
        val (a, me, g) = m.destructured
        return runCatching { LocalDate.of(a.toInt(), me.toInt(), g.toInt()) }.getOrNull()
    }
    DATA_ITALIANA.find(t)?.let { m ->
        val (g, me, a) = m.destructured
        val anno = a.toInt().let { if (it < 100) 2000 + it else it }
        return runCatching { LocalDate.of(anno, me.toInt(), g.toInt()) }.getOrNull()
    }
    return null
}

/** 18:30, 18.30, "ore 18:30" o la frazione di giorno di Excel (0,75 = 18:00). */
internal fun leggiOra(s: String): LocalTime? {
    val t = s.trim().replace(',', '.')
    if (t.isEmpty()) return null
    // "18.30" scritto a mano è un'ora, non 18 giorni e 0,3 di Excel: le frazioni di Excel sono sotto 1.
    if (ORA_CON_PUNTO.matches(t) && t.toDouble() >= 1.0) {
        val (h, m) = t.split('.').map { it.toInt() }
        return if (h in 0..23 && m in 0..59) LocalTime.of(h, m) else null
    }
    if (NUMERO.matches(t)) {
        val frazione = t.toDouble() % 1.0
        if (t.toDouble() >= 1.0 && frazione == 0.0) {
            // "18" da solo: un'ora intera.
            return t.toDouble().toInt().takeIf { it in 0..23 }?.let { LocalTime.of(it, 0) }
        }
        val minuti = Math.round(frazione * 24 * 60).toInt()
        return LocalTime.of((minuti / 60) % 24, minuti % 60)
    }
    return ORA.find(t)?.let { m -> runCatching { LocalTime.of(m.groupValues[1].toInt(), m.groupValues[2].toInt()) }.getOrNull() }
}

/** L'ora scritta nella stessa cella della data: dopo la data, o la parte decimale del seriale di Excel. */
private fun leggiOraDallaData(s: String): LocalTime? {
    val t = s.trim()
    if (NUMERO.matches(t)) return if (t.contains('.') && t.toDouble() % 1.0 > 0) leggiOra("0." + t.substringAfter('.')) else null
    val fine = (DATA_ISO.find(t) ?: DATA_ITALIANA.find(t))?.range?.last ?: return null
    return ORA.find(t.substring(fine + 1))?.let { leggiOra(it.value) }
}
