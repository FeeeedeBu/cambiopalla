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
import io.github.feeeedebu.cambiopalla.data.unisci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportStagioneTest {

    private val comp = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_3)
    private val ruoli = mapOf(1L to Ruolo.PALLEGGIATORE, 4L to Ruolo.SCHIACCIATORE)

    private fun set(id: Long, partita: Long, noi: Int, loro: Int) =
        SetPartita(id = id, partitaId = partita, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, concluso = true, puntiNoi = noi, puntiLoro = loro)

    private fun attacco(setId: Long, v: Valutazione) =
        Evento(setId = setId, tipo = TipoEvento.AZIONE, giocatoreId = 4, fondamentale = Fondamentale.ATTACCO, valutazione = v)

    private fun partita(id: Long, data: String, avv: String, s: SetPartita, eventi: List<Evento>) = PartitaDellaStagione(
        id = id, data = data, avversario = avv, competizione = "x", conclusa = true, set = listOf(s),
        analisi = analizzaPartita(listOf(s), mapOf(s.id to eventi), ruoli, comp),
    )

    // Prima partita: due attacchi vincenti. Seconda: un attacco vincente e un errore.
    private val prima = partita(1, "05/10", "Rossi", set(10, 1, 25, 20), listOf(attacco(10, Valutazione.PERFETTA), attacco(10, Valutazione.PERFETTA)))
    private val seconda = partita(2, "12/10", "Bianchi", set(20, 2, 18, 25), listOf(attacco(20, Valutazione.PERFETTA), attacco(20, Valutazione.ERRORE)))

    private val rosa = listOf(ConvocatoInCampo(4, 7, false, "Verdi", "Luca", Ruolo.SCHIACCIATORE))

    @Test
    fun `unire le partite somma i tocchi e i set giocati`() {
        val a = unisci(listOf(prima.analisi, seconda.analisi))
        val luca = a.giocatori.single { it.giocatoreId == 4L }
        assertEquals(4, luca.di(Fondamentale.ATTACCO).totale)
        assertEquals(3, luca.punti)
        assertEquals(2, luca.setGiocati)
        assertEquals(4, a.scambi.size)
    }

    @Test
    fun `report della stagione`() {
        val r = componiReportStagione(DatiStagione("Stagione 2026/27", "", listOf(prima, seconda), rosa, giocatore = rosa.single()))
        assertEquals("1–1", r.grande)
        assertEquals(listOf("Set 1–1"), r.parziali)
        val andamento = r.sezioni.first()
        assertEquals(2, andamento.tabella!!.righe.size)
        assertEquals(listOf("05/10", "Rossi", "1–0"), andamento.tabella!!.righe[0].take(3))
        assertTrue(andamento.grafici.single() is Grafico.Linee)
        assertTrue(r.sezioni.any { it.titolo == "Andamento di Verdi Luca" })
    }

    @Test
    fun `confronto tra due partite`() {
        val r = componiConfronto(prima, seconda)
        val righe = r.sezioni.first().tabella!!.righe
        assertEquals(listOf("Risultato", "1–0", "0–1"), righe.first())
        assertEquals(listOf("Attacco: punti", "2/2", "1/2"), righe.single { it[0] == "Attacco: punti" })
    }
}
