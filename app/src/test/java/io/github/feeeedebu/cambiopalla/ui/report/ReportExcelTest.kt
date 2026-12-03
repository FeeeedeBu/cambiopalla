package io.github.feeeedebu.cambiopalla.ui.report

import io.github.feeeedebu.cambiopalla.data.Competizione
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Evento
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.Formato
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.TipoCompetizione
import io.github.feeeedebu.cambiopalla.data.TipoEvento
import io.github.feeeedebu.cambiopalla.data.Valutazione
import io.github.feeeedebu.cambiopalla.data.analizzaPartita
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class ReportExcelTest {

    private val comp = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_3)
    private val set = SetPartita(id = 10, partitaId = 1, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, concluso = true, puntiNoi = 25, puntiLoro = 20)
    private val eventi = listOf(
        Evento(setId = 10, tipo = TipoEvento.AZIONE, giocatoreId = 4, fondamentale = Fondamentale.ATTACCO, valutazione = Valutazione.PERFETTA),
        Evento(setId = 10, tipo = TipoEvento.PUNTO_AVVERSARIO),
    )
    private val convocati = listOf(ConvocatoInCampo(4, 7, false, "Verdi", "Luca", Ruolo.SCHIACCIATORE))
    private val report = componiReport(
        DatiReport(
            avversario = "Rossi & Figli <Volley>",
            quando = "05/10 18:00",
            dove = "In casa",
            competizione = "Campionato",
            set = listOf(set),
            convocati = convocati,
            analisi = analizzaPartita(listOf(set), mapOf(10L to eventi), mapOf(4L to Ruolo.SCHIACCIATORE), comp),
            dataFile = "2026-10-05",
        ),
    )

    private fun voci(): Map<String, String> {
        val out = ByteArrayOutputStream()
        scriviXlsx(report, out)
        val zip = ZipInputStream(ByteArrayInputStream(out.toByteArray()))
        return generateSequence { zip.nextEntry }.associate { it.name to zip.readBytes().toString(Charsets.UTF_8) }
    }

    @Test
    fun `cartella di lavoro con un foglio per sezione e XML valido`() {
        val v = voci()
        val fogli = fogliDelReport(report)
        assertEquals("Riepilogo", fogli.first().nome)
        assertTrue(fogli.any { it.nome == "Giocatori" })
        assertTrue(fogli.all { it.nome.length <= 31 })
        assertEquals(fogli.size, fogli.map { it.nome.lowercase() }.toSet().size)
        assertTrue("[Content_Types].xml" in v && "xl/workbook.xml" in v && "xl/styles.xml" in v)
        fogli.indices.forEach { assertTrue("xl/worksheets/sheet${it + 1}.xml" in v) }
        // Ogni parte XML si legge: i caratteri speciali del nome avversario sono stati protetti.
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        v.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.values.forEach { parser.parse(ByteArrayInputStream(it.toByteArray())) }
        assertTrue(v.getValue("xl/worksheets/sheet1.xml").contains("Rossi &amp; Figli &lt;Volley&gt;"))
    }

    @Test
    fun `numeri e percentuali diventano numeri`() {
        assertEquals("<c r=\"B2\"><v>12</v></c>", cella("B2", "12"))
        assertEquals("<c r=\"B2\"><v>3</v></c>", cella("B2", "+3"))
        assertEquals("<c r=\"C1\" s=\"2\"><v>0.54</v></c>", cella("C1", "54%"))
        assertTrue(cella("A1", "12/20").contains("inlineStr"))
        assertTrue(cella("A1", "–").contains("inlineStr"))
        assertEquals("", cella("A1", ""))
    }

    @Test
    fun `lettere delle colonne`() {
        assertEquals("A", colonna(0))
        assertEquals("Z", colonna(25))
        assertEquals("AA", colonna(26))
        assertEquals("AZ", colonna(51))
        assertEquals("BA", colonna(52))
    }

    @Test
    fun `nomi di foglio ripetuti o non validi`() {
        val r = report.copy(
            sezioni = listOf(
                Sezione("Rotazioni: Rossi/Bianchi [A]", nota = "a"),
                Sezione("Rotazioni: Rossi/Bianchi [A]", nota = "b"),
                Sezione("Una sezione con un titolo davvero molto lungo", nota = "c"),
            ),
        )
        val nomi = fogliDelReport(r).map { it.nome }
        assertEquals(listOf("Riepilogo", "Rotazioni  Rossi Bianchi  A", "Rotazioni  Rossi Bianchi  A (2)", "Una sezione con un titolo davve"), nomi)
    }
}
