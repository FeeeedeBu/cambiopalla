package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StatisticheTest {

    private val comp = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_5)

    // Palleggiatore (id 1) in zona 1 a inizio set: rotazione P1. Riceviamo noi.
    private val set = SetPartita(id = 7, partitaId = 1, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, libero1 = 9)
    private val ruoli = mapOf(1L to Ruolo.PALLEGGIATORE, 2L to Ruolo.SCHIACCIATORE, 4L to Ruolo.SCHIACCIATORE, 9L to Ruolo.LIBERO)

    private fun a(g: Long, f: Fondamentale, v: Valutazione) = Evento(setId = 7, tipo = TipoEvento.AZIONE, giocatoreId = g, fondamentale = f, valutazione = v)

    private val eventi = listOf(
        // Scambio 1 (ricezione, P1): ricezione # del libero, attacco # di 4 -> side-out vinto, si ruota in P6.
        a(9, Fondamentale.RICEZIONE, Valutazione.PERFETTA),
        a(4, Fondamentale.ATTACCO, Valutazione.PERFETTA),
        // Scambio 2 (servizio, P6): battuta = di 2 -> break perso.
        a(2, Fondamentale.BATTUTA, Valutazione.ERRORE),
        // Scambio 3 (ricezione, P6): ricezione - , attacco murato di 4 -> side-out perso.
        a(9, Fondamentale.RICEZIONE, Valutazione.NEGATIVA),
        a(4, Fondamentale.ATTACCO, Valutazione.SCARSA),
        // Scambio 4 (ricezione, P6): punto loro senza nostri errori.
        Evento(setId = 7, tipo = TipoEvento.PUNTO_AVVERSARIO),
        Evento(setId = 7, tipo = TipoEvento.SOSTITUZIONE, giocatoreId = 3, entraId = 8),
        // Scambio 5 (ricezione, P6): errore in battuta loro.
        Evento(setId = 7, tipo = TipoEvento.PUNTO_NOSTRO),
    )

    private val analisi = analizzaPartita(listOf(set), mapOf(7L to eventi), ruoli, comp)

    @Test
    fun `tabellino per giocatore`() {
        val schiacciatore = analisi.giocatori.single { it.giocatoreId == 4L }
        assertEquals(2, schiacciatore.di(Fondamentale.ATTACCO).totale)
        assertEquals(1, schiacciatore.punti)
        assertEquals(0, schiacciatore.errori)
        assertEquals(0.0, schiacciatore.di(Fondamentale.ATTACCO).efficienzaAttacco!!, 0.001)
        assertEquals(1, analisi.giocatori.single { it.giocatoreId == 2L }.errori)
        val libero = analisi.giocatori.single { it.giocatoreId == 9L }
        assertEquals(0.5, libero.di(Fondamentale.RICEZIONE).perfetta!!, 0.001)
        assertEquals(1, libero.setGiocati)
        assertEquals(1, analisi.giocatori.single { it.giocatoreId == 8L }.setGiocati)
    }

    @Test
    fun `side-out, break e rotazioni`() {
        assertEquals(5, analisi.scambi.size)
        assertEquals(Rapporto(vinti = 2, totale = 4), analisi.sideOut)
        assertEquals(Rapporto(vinti = 0, totale = 1), analisi.breakPoint)
        assertEquals(listOf("P1", "P6"), analisi.perRotazione.map { it.first })
        assertEquals(Rapporto(1, 1), analisi.perRotazione.first().second)
        assertEquals(1, analisi.puntiNostriGenerici)
        assertEquals(1, analisi.puntiLoroGenerici)
    }

    @Test
    fun `indicatori di squadra`() {
        val battuta = Conteggio().piu(Valutazione.PERFETTA).piu(Valutazione.POSITIVA).piu(Valutazione.ERRORE).piu(Valutazione.NEGATIVA)
        assertEquals(0.25, battuta.efficienzaBattuta!!, 0.001)
        assertEquals(0.5, battuta.positivita!!, 0.001)
        assertEquals("25%", battuta.efficienzaBattuta.percento())
        assertEquals("–", Conteggio().positivita.percento())
        assertEquals(2, analisi.squadra.getValue(Fondamentale.RICEZIONE).totale)
    }
    @Test
    fun `andamento punto a punto e serie di punti consecutivi`() {
        val andamento = analisi.andamenti.single()
        assertEquals(
            listOf(Punteggio(0, 0), Punteggio(1, 0), Punteggio(1, 1), Punteggio(1, 2), Punteggio(1, 3), Punteggio(2, 3)),
            andamento.punteggi,
        )
        assertEquals(
            listOf(Serie(Squadra.NOI, 0, 1), Serie(Squadra.LORO, 1, 4), Serie(Squadra.NOI, 4, 5)),
            andamento.serie,
        )
        assertEquals(3, andamento.serieMigliore(Squadra.LORO)!!.punti)
        assertEquals(Fondamentale.ATTACCO, analisi.scambi.first().causa)
        assertEquals(null, analisi.scambi.last().causa)
    }

    @Test
    fun `timeout e correzioni nell'andamento`() {
        val eventi = listOf(
            Evento(setId = 7, tipo = TipoEvento.PUNTO_NOSTRO),
            Evento(setId = 7, tipo = TipoEvento.TIMEOUT, nostro = false),
            Evento(setId = 7, tipo = TipoEvento.PUNTO_NOSTRO),
            // Allineamento al referto: un punto saltato.
            Evento(setId = 7, tipo = TipoEvento.CORREZIONE, puntiNoi = 3, puntiLoro = 0, nostro = true, rotazioni = 0),
            Evento(setId = 7, tipo = TipoEvento.PUNTO_NOSTRO),
        )
        val andamento = analizzaPartita(listOf(set), mapOf(7L to eventi), ruoli, comp).andamenti.single()
        assertEquals(
            listOf(Punteggio(0, 0), Punteggio(1, 0), Punteggio(2, 0), Punteggio(3, 0, correzione = true), Punteggio(4, 0)),
            andamento.punteggi,
        )
        assertEquals(listOf(1 to Squadra.LORO), andamento.timeout)
        // La correzione spezza la serie: 2 punti di fila, poi un altro.
        assertEquals(listOf(Serie(Squadra.NOI, 0, 2), Serie(Squadra.NOI, 3, 4)), andamento.serie)
        assertEquals(2, andamento.serieMigliore(Squadra.NOI)!!.punti)
        assertEquals(null, andamento.serieMigliore(Squadra.LORO))
    }
}
