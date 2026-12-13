package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VibrazioneTest {

    private fun azione(f: Fondamentale, v: Valutazione) =
        Evento(setId = 1, tipo = TipoEvento.AZIONE, giocatoreId = 1, fondamentale = f, valutazione = v).vibrazione()

    @Test
    fun `il punto vibra allo stesso modo dal pulsante e dalla valutazione`() {
        assertEquals(Vibrazione.PUNTO_NOI, Evento(setId = 1, tipo = TipoEvento.PUNTO_NOSTRO).vibrazione())
        assertEquals(Vibrazione.PUNTO_NOI, azione(Fondamentale.BATTUTA, Valutazione.PERFETTA))
        assertEquals(Vibrazione.PUNTO_LORO, Evento(setId = 1, tipo = TipoEvento.PUNTO_AVVERSARIO).vibrazione())
        assertEquals(Vibrazione.PUNTO_LORO, azione(Fondamentale.RICEZIONE, Valutazione.ERRORE))
        assertEquals(Vibrazione.PUNTO_LORO, azione(Fondamentale.ATTACCO, Valutazione.SCARSA))
    }

    @Test
    fun `quello che non chiude lo scambio e solo registrato`() {
        assertEquals(Vibrazione.REGISTRATO, azione(Fondamentale.RICEZIONE, Valutazione.PERFETTA))
        listOf(TipoEvento.SOSTITUZIONE, TipoEvento.TIMEOUT, TipoEvento.LIBERO).forEach {
            assertEquals(Vibrazione.REGISTRATO, Evento(setId = 1, tipo = it).vibrazione())
        }
    }

    @Test
    fun `i ritmi partono subito, finiscono in fretta e sono diversi tra loro`() {
        Vibrazione.entries.forEach {
            assertEquals(0L, it.tempi.first())
            // Pausa e colpo vanno a coppie; sotto i 50 ms molti motorini non fanno in tempo a partire.
            assertEquals(0, it.tempi.size % 2)
            assertTrue(it.tempi.drop(1).all { ms -> ms >= 50 })
            // Non deve coprire l'azione dopo.
            assertTrue(it.tempi.sum() <= 400)
        }
        assertEquals(Vibrazione.entries.size, Vibrazione.entries.map { it.tempi }.toSet().size)
    }
}
