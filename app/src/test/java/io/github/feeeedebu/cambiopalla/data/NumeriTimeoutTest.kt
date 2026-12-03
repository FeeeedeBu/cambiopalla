package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumeriTimeoutTest {

    private val comp = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_5)

    // Palleggiatore (id 1) in zona 1: si parte in P1, in ricezione.
    private val set = SetPartita(id = 7, partitaId = 1, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, libero1 = 9)
    private val ruoli = mapOf(1L to Ruolo.PALLEGGIATORE, 2L to Ruolo.SCHIACCIATORE, 4L to Ruolo.SCHIACCIATORE, 9L to Ruolo.LIBERO)

    private fun a(g: Long, f: Fondamentale, v: Valutazione) = Evento(setId = 7, tipo = TipoEvento.AZIONE, giocatoreId = g, fondamentale = f, valutazione = v)

    private val eventi = listOf(
        a(9, Fondamentale.RICEZIONE, Valutazione.PERFETTA),
        a(4, Fondamentale.ATTACCO, Valutazione.PERFETTA), // vinto in P1, si va in P6
        a(2, Fondamentale.BATTUTA, Valutazione.ERRORE), // perso al servizio
        a(9, Fondamentale.RICEZIONE, Valutazione.NEGATIVA),
        a(4, Fondamentale.ATTACCO, Valutazione.SCARSA), // murato: perso
        Evento(setId = 7, tipo = TipoEvento.PUNTO_AVVERSARIO), // merito loro
        Evento(setId = 7, tipo = TipoEvento.PUNTO_NOSTRO), // errore loro
    )

    private val numeri = numeriTimeout(analizzaPartita(listOf(set), mapOf(7L to eventi), ruoli, comp))

    @Test
    fun `punti fatti e regalati`() {
        assertEquals(1, numeri.attacco)
        assertEquals(1, numeri.puntiFatti)
        assertEquals(1, numeri.erroriLoro)
        assertEquals(2, numeri.regalati)
        assertEquals(1, numeri.meritoLoro)
        assertEquals(listOf(true, false, false, false, true), numeri.ultimi)
    }

    @Test
    fun `la rotazione critica e quella col saldo peggiore`() {
        val p6 = numeri.critica!!
        assertEquals("P6", p6.rotazione)
        assertEquals(1, p6.vinti)
        assertEquals(3, p6.persi)
        assertEquals(-2, p6.saldo)
    }

    @Test
    fun `chi da punti agli avversari`() {
        assertEquals(setOf(2L, 4L), numeri.attenzione.map { it.giocatoreId }.toSet())
        val schiacciatore = numeri.attenzione.single { it.giocatoreId == 4L }
        assertEquals(mapOf(Fondamentale.ATTACCO to 1), schiacciatore.perFondamentale)
    }

    @Test
    fun `senza scambi non ce rotazione critica`() {
        val vuoto = numeriTimeout(analizzaPartita(listOf(set), emptyMap(), ruoli, comp))
        assertNull(vuoto.critica)
        assertEquals(emptyList<Boolean>(), vuoto.ultimi)
    }
}
