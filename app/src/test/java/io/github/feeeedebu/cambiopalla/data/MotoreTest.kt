package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotoreTest {

    private val set = SetPartita(id = 1, partitaId = 1, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, libero1 = 10)

    private fun azione(g: Long, f: Fondamentale, v: Valutazione) =
        Evento(setId = 1, tipo = TipoEvento.AZIONE, giocatoreId = g, fondamentale = f, valutazione = v)

    private val puntoLoro = Evento(setId = 1, tipo = TipoEvento.PUNTO_AVVERSARIO)
    private val puntoNostro = Evento(setId = 1, tipo = TipoEvento.PUNTO_NOSTRO)

    @Test
    fun `valutazioni conclusive assegnano il punto`() {
        assertEquals(Squadra.NOI, esito(Fondamentale.ATTACCO, Valutazione.PERFETTA))
        assertEquals(Squadra.NOI, esito(Fondamentale.BATTUTA, Valutazione.PERFETTA))
        assertEquals(Squadra.NOI, esito(Fondamentale.MURO, Valutazione.PERFETTA))
        assertEquals(Squadra.LORO, esito(Fondamentale.RICEZIONE, Valutazione.ERRORE))
        assertEquals(Squadra.LORO, esito(Fondamentale.ATTACCO, Valutazione.SCARSA))
        assertNull(esito(Fondamentale.RICEZIONE, Valutazione.PERFETTA))
        assertNull(esito(Fondamentale.DIFESA, Valutazione.SCARSA))
    }

    @Test
    fun `cambio palla vinto fa ruotare e passare al servizio chi era in zona 2`() {
        val s = calcolaSet(
            set,
            listOf(azione(5, Fondamentale.RICEZIONE, Valutazione.POSITIVA), azione(4, Fondamentale.ATTACCO, Valutazione.PERFETTA)),
            25,
        )
        assertEquals(1, s.puntiNoi)
        assertTrue(s.battiamoNoi)
        assertEquals(listOf(2L, 3L, 4L, 5L, 6L, 1L), s.inCampo)
        assertEquals(2L, s.alServizio)
        assertEquals(1, s.rotazioni)
        assertTrue(s.scambio.isEmpty())
    }

    @Test
    fun `punto in battuta non fa ruotare, punto perso passa il servizio`() {
        val s = calcolaSet(set.copy(battiamoNoi = true), listOf(puntoNostro, puntoNostro), 25)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), s.inCampo)
        assertEquals(0, s.rotazioni)
        val dopo = calcolaSet(set.copy(battiamoNoi = true), listOf(puntoNostro, puntoLoro), 25)
        assertFalse(dopo.battiamoNoi)
        assertNull(dopo.alServizio)
        assertEquals(1, dopo.puntiLoro)
    }

    @Test
    fun `fondamentale proposto segue lo scambio`() {
        assertEquals(Fondamentale.RICEZIONE, StatoSet.iniziale(set).fondamentaleProposto)
        val dopoRicezione = calcolaSet(set, listOf(azione(5, Fondamentale.RICEZIONE, Valutazione.POSITIVA)), 25)
        assertEquals(Fondamentale.ATTACCO, dopoRicezione.fondamentaleProposto)
        val alServizio = calcolaSet(set, listOf(puntoNostro), 25)
        assertEquals(Fondamentale.BATTUTA, alServizio.fondamentaleProposto)
        assertEquals(2L, alServizio.giocatoreProposto)
    }

    @Test
    fun `il set finisce a 25 con due punti di scarto`() {
        val ventiquattroPari = List(24) { puntoNostro } + List(24) { puntoLoro }
        assertNull(calcolaSet(set, ventiquattroPari + puntoNostro, 25).vincitore)
        assertEquals(Squadra.NOI, calcolaSet(set, ventiquattroPari + puntoNostro + puntoNostro, 25).vincitore)
        assertEquals(Squadra.LORO, calcolaSet(set, List(15) { puntoLoro } + List(13) { puntoNostro }, 15).vincitore)
    }

    @Test
    fun `sostituzione e timeout`() {
        val cambio = Evento(setId = 1, tipo = TipoEvento.SOSTITUZIONE, giocatoreId = 3, entraId = 7)
        val timeout = Evento(setId = 1, tipo = TipoEvento.TIMEOUT, nostro = true)
        val s = calcolaSet(set, listOf(cambio, timeout), 25)
        assertEquals(listOf(1L, 2L, 7L, 4L, 5L, 6L), s.inCampo)
        assertEquals(1, s.sostituzioni)
        assertEquals(1, s.timeoutNoi)
        assertEquals(0, s.timeoutLoro)
    }

    @Test
    fun `formati di partita`() {
        val c = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_5)
        assertEquals(25, c.puntiDelSet(4))
        assertEquals(15, c.puntiDelSet(5))
        assertTrue(c.partitaFinita(3, 1))
        assertFalse(c.partitaFinita(2, 2))
        val fissi = c.copy(formato = Formato.SET_FISSI, setFissi = 4)
        assertFalse(fissi.partitaFinita(3, 0))
        assertTrue(fissi.partitaFinita(2, 2))
        assertEquals(25, fissi.puntiDelSet(4))
    }

    @Test
    fun `la correzione porta punteggio, servizio e rotazione ai valori indicati`() {
        val correzione = Evento(setId = 1, tipo = TipoEvento.CORREZIONE, puntiNoi = 12, puntiLoro = 10, nostro = true, rotazioni = 2)
        val s = calcolaSet(set, listOf(puntoLoro, correzione), 25)
        assertEquals(12, s.puntiNoi)
        assertEquals(10, s.puntiLoro)
        assertTrue(s.battiamoNoi)
        assertEquals(listOf(3L, 4L, 5L, 6L, 1L, 2L), s.inCampo)
        assertNull(s.vincitore)

        // All'indietro di una posizione; e una correzione che chiude il set lo fa vincere.
        val indietro = calcolaSet(set, listOf(correzione.copy(puntiNoi = 25, rotazioni = -1)), 25)
        assertEquals(listOf(6L, 1L, 2L, 3L, 4L, 5L), indietro.inCampo)
        assertEquals(Squadra.NOI, indietro.vincitore)

        // Dopo la correzione il gioco riprende normalmente: break point, nessuna rotazione.
        val dopo = calcolaSet(set, listOf(correzione, puntoNostro), 25)
        assertEquals(13, dopo.puntiNoi)
        assertEquals(listOf(3L, 4L, 5L, 6L, 1L, 2L), dopo.inCampo)
    }

    @Test
    fun `la cronologia da lo stato dopo ogni evento`() {
        val eventi = listOf(puntoLoro, azione(5, Fondamentale.RICEZIONE, Valutazione.POSITIVA), puntoNostro)
        val passi = cronologia(set, eventi, 25)
        assertEquals(listOf(0 to 1, 0 to 1, 1 to 1), passi.map { it.puntiNoi to it.puntiLoro })
        assertEquals(calcolaSet(set, eventi, 25), passi.last())
    }

    private fun cambio(esce: Long, entra: Long) = Evento(setId = 1, tipo = TipoEvento.SOSTITUZIONE, giocatoreId = esce, entraId = entra)

    @Test
    fun `cambio e rientro seguono il regolamento`() {
        val dopoUno = calcolaSet(set, listOf(cambio(3, 7)), 25)
        assertEquals(7L, dopoUno.compagno(3))
        assertEquals(3L, dopoUno.compagno(7))
        // La riserva può uscire solo per far rientrare il titolare, il titolare rientra solo al suo posto.
        assertNull(dopoUno.irregolarita(7, 3))
        assertEquals(Irregolarita.EsceSoloPer(3), dopoUno.irregolarita(7, 8))
        assertEquals(Irregolarita.EntraSoloPer(7), dopoUno.irregolarita(4, 3))
        // Chi è già entrato non può entrare per un altro titolare.
        assertNull(dopoUno.irregolarita(4, 8))

        val rientrato = calcolaSet(set, listOf(cambio(3, 7), cambio(7, 3)), 25)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), rientrato.inCampo)
        assertEquals(Irregolarita.GiaRientrato(3, 7), rientrato.irregolarita(3, 7))
        assertEquals(Irregolarita.GiaRientrato(3, 7), rientrato.irregolarita(3, 8))
        assertEquals(Irregolarita.GiaRientrato(7, 3), rientrato.irregolarita(4, 7))
        assertEquals(2, rientrato.sostituzioni)
    }

    @Test
    fun `dopo sei cambi non se ne possono fare altri`() {
        val sei = listOf(cambio(1, 7), cambio(2, 8), cambio(3, 9), cambio(7, 1), cambio(8, 2), cambio(9, 3))
        val s = calcolaSet(set, sei, 25)
        assertEquals(CAMBI_PER_SET, s.sostituzioni)
        assertEquals(Irregolarita.CambiFiniti, s.irregolarita(4, 11))
        assertNull(calcolaSet(set, sei.dropLast(1), 25).irregolarita(4, 11))
    }
}
