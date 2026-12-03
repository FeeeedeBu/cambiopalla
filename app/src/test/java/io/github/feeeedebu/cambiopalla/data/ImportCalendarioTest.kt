package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ImportCalendarioTest {

    @Test
    fun `calendario del girone con casa e ospite`() {
        val csv = """
            Calendario Serie D - Girone B;;;;;
            Giornata;Data;Ora;Squadra casa;Squadra ospite;Palestra
            1;12/10/2026;18:00;Volley Rossi;ASD Cambio Palla Verdi;PalaRossi
            1;12/10/2026;20:30;Bianchi;Neri;PalaNeri
            2;sab 19.10.26;21.00;"Cambio Palla Verdi";"Gialli; Blu";Palestra comunale
            3;2026-10-26;;Viola;Cambio Palla Verdi;
        """.trimIndent()
        val l = leggiCalendario(leggiTabella(csv.toByteArray()))
        assertTrue(l.conCasaEOspite)
        // La più frequente: la nostra compare in tre partite, anche se una volta con "ASD" davanti.
        assertEquals("Cambio Palla Verdi", l.squadre.first())
        val i = interpretaCalendario(l, "Cambio Palla Verdi")
        assertEquals(1, i.altre)
        assertEquals(3, i.partite.size)
        val (prima, seconda, terza) = i.partite
        assertEquals(PartitaImportata(3, LocalDate.of(2026, 10, 12), LocalTime.of(18, 0), "Volley Rossi", false, "PalaRossi", 1), prima)
        assertEquals("Gialli; Blu", seconda.avversario)
        assertTrue(seconda.inCasa)
        assertEquals(LocalDate.of(2026, 10, 19), seconda.data)
        assertEquals(LocalTime.of(21, 0), seconda.ora)
        assertEquals(LocalDate.of(2026, 10, 26), terza.data)
        assertNull(terza.ora)
        assertTrue(terza.valida)
        assertEquals(listOf("ora mancante: da correggere"), terza.avvisi)
    }

    @Test
    fun `calendario nostro con avversario e casa o trasferta`() {
        val csv = "Data e ora,Avversario,Casa,Note\r\n05/11/2026 19:30,Rossi,sì,\r\n12/11/2026 20:00,Bianchi,T,\r\n,Gialli,C,\r\n31/02/2026,Neri,,\r\n"
        val l = leggiCalendario(leggiCsv(csv))
        assertFalse(l.conCasaEOspite)
        assertEquals(l.colonne[CampoImport.IN_CASA], 2)
        val p = interpretaCalendario(l, "").partite
        assertEquals(4, p.size)
        assertEquals(LocalTime.of(19, 30), p[0].ora)
        assertTrue(p[0].inCasa)
        assertFalse(p[1].inCasa)
        assertEquals(listOf("manca la data"), p[2].problemi)
        assertEquals(listOf("data non riconosciuta: \"31/02/2026\""), p[3].problemi)
        assertTrue(p[3].avvisi.any { it.startsWith("casa o trasferta") })
    }

    @Test
    fun `excel con date seriali e stringhe condivise`() {
        // 46307 = 12/10/2026; 0.75 = 18:00.
        val xlsx = xlsx(
            listOf("Data", "Orario", "Casa", "Ospite"),
            listOf("46307", "0.75", "Noi", "Rossi"),
            listOf("46314.875", "", "Bianchi", "Noi"),
        )
        val l = leggiCalendario(leggiTabella(xlsx))
        val p = interpretaCalendario(l, "Noi").partite
        assertEquals(LocalDate.of(2026, 10, 12), p[0].data)
        assertEquals(LocalTime.of(18, 0), p[0].ora)
        assertEquals("Rossi", p[0].avversario)
        assertEquals(LocalDate.of(2026, 10, 19), p[1].data)
        assertEquals(LocalTime.of(21, 0), p[1].ora)
        assertFalse(p[1].inCasa)
    }

    @Test
    fun `senza data o senza squadre il file non va`() {
        assertTrue(runCatching { leggiCalendario(listOf(listOf("Avversario", "Ora"), listOf("Rossi", "18:00"))) }.exceptionOrNull() is FileNonValido)
        assertTrue(runCatching { leggiCalendario(listOf(listOf("Data", "Ora"), listOf("12/10/2026", "18:00"))) }.exceptionOrNull() is FileNonValido)
    }

    @Test
    fun `date, ore e nomi di squadra`() {
        assertEquals(LocalDate.of(2027, 1, 3), leggiData("3-1-27"))
        assertNull(leggiData("sabato"))
        assertEquals(LocalTime.of(18, 0), leggiOra("18"))
        assertEquals(LocalTime.of(20, 45), leggiOra("ore 20.45"))
        // Scritto a mano con il punto o la virgola: è un'ora, non una frazione di giorno di Excel.
        assertEquals(LocalTime.of(18, 30), leggiOra("18.30"))
        assertEquals(LocalTime.of(18, 30), leggiOra("18,30"))
        assertEquals(LocalTime.of(18, 0), leggiOra("0.75"))
        assertTrue(eNostra("A.S.D. Cambio Palla", "cambio palla"))
        assertFalse(eNostra("Roma", "Romagna Volley 2000"))
        assertEquals("pallavolo citta", normalizza("Pallavolo Città!"))
    }

    /** Un .xlsx minimo: le stringhe nelle stringhe condivise, i numeri come numeri. */
    private fun xlsx(vararg righe: List<String>): ByteArray {
        val stringhe = righe.flatMap { it }.filter { it.toDoubleOrNull() == null && it.isNotEmpty() }.distinct()
        val foglio = righe.withIndex().joinToString("") { (r, riga) ->
            "<row r=\"${r + 1}\">" + riga.withIndex().joinToString("") { (c, v) ->
                val rif = "${'A' + c}${r + 1}"
                when {
                    v.isEmpty() -> ""
                    v.toDoubleOrNull() != null -> "<c r=\"$rif\"><v>$v</v></c>"
                    else -> "<c r=\"$rif\" t=\"s\"><v>${stringhe.indexOf(v)}</v></c>"
                }
            } + "</row>"
        }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun voce(nome: String, testo: String) { z.putNextEntry(ZipEntry(nome)); z.write(testo.toByteArray()); z.closeEntry() }
            voce("xl/workbook.xml", """<workbook xmlns:r="x"><sheets><sheet name="Gare" sheetId="1" r:id="rId3"/></sheets></workbook>""")
            voce("xl/_rels/workbook.xml.rels", """<Relationships><Relationship Id="rId3" Target="worksheets/gare.xml"/></Relationships>""")
            voce("xl/sharedStrings.xml", "<sst>" + stringhe.joinToString("") { "<si><t>$it</t></si>" } + "</sst>")
            voce("xl/worksheets/gare.xml", "<worksheet><sheetData>$foglio</sheetData></worksheet>")
        }
        return out.toByteArray()
    }
}
