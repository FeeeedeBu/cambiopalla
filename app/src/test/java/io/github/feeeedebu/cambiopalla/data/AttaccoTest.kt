package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AttaccoTest {

    private val comp = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_5)

    // In ricezione, palleggiatore (1) in zona 1: schiacciatore 2 in zona 2 (prima linea), opposto 5 in zona 5.
    private val set = SetPartita(id = 7, partitaId = 1, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6)
    private val ruoli = mapOf(
        1L to Ruolo.PALLEGGIATORE, 2L to Ruolo.SCHIACCIATORE, 3L to Ruolo.CENTRALE,
        4L to Ruolo.SCHIACCIATORE, 5L to Ruolo.OPPOSTO, 6L to Ruolo.CENTRALE,
    )

    private fun a(g: Long, f: Fondamentale, v: Valutazione) = Evento(setId = 7, tipo = TipoEvento.AZIONE, giocatoreId = g, fondamentale = f, valutazione = v)

    private val eventi = listOf(
        a(4, Fondamentale.RICEZIONE, Valutazione.PERFETTA),
        a(1, Fondamentale.ALZATA, Valutazione.POSITIVA),
        a(2, Fondamentale.ATTACCO, Valutazione.SUFFICIENTE), // cambio palla, rigiocato: lo scambio continua
        a(3, Fondamentale.DIFESA, Valutazione.POSITIVA),
        a(5, Fondamentale.ATTACCO, Valutazione.PERFETTA), // contrattacco da seconda linea, senza alzata registrata
        // Battiamo noi (ruotati: P6).
        a(4, Fondamentale.BATTUTA, Valutazione.NEGATIVA),
        a(4, Fondamentale.ATTACCO, Valutazione.ERRORE), // contrattacco
    )

    private val attacchi = analizzaPartita(listOf(set), mapOf(7L to eventi), ruoli, comp).attacchi

    @Test
    fun `il rigiocato non chiude lo scambio`() {
        assertEquals(null, esito(Fondamentale.ATTACCO, Valutazione.SUFFICIENTE))
        assertEquals("Rigiocato", Fondamentale.ATTACCO.descrizione(Valutazione.SUFFICIENTE))
    }

    @Test
    fun `fase, linea, ricezione e alzata di ogni attacco`() {
        assertEquals(3, attacchi.size)
        val (primo, secondo, terzo) = attacchi
        assertEquals(FaseAttacco.CAMBIO_PALLA, primo.fase)
        assertEquals(Valutazione.PERFETTA, primo.ricezione)
        assertEquals(Valutazione.POSITIVA, primo.alzata)
        assertEquals(true, primo.primaLinea)
        assertEquals(Ruolo.SCHIACCIATORE, primo.ruolo)
        assertEquals("P1", primo.rotazione)

        assertEquals(FaseAttacco.CONTRATTACCO, secondo.fase)
        assertEquals(null, secondo.ricezione)
        assertEquals(null, secondo.alzata)
        assertEquals(false, secondo.primaLinea)

        assertEquals(FaseAttacco.CONTRATTACCO, terzo.fase)
        assertEquals("P6", terzo.rotazione)
    }

    @Test
    fun `conteggio degli attacchi`() {
        val c = attacchi.conteggio()
        assertEquals(3, c.totale)
        assertEquals(0.0, c.efficienzaAttacco!!, 1e-9)
        assertEquals(2, attacchi.filter { it.fase == FaseAttacco.CONTRATTACCO }.conteggio().totale)
    }
}
