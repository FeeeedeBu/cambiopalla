package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class LiberoTest {

    // Centrali: 3 e 6. Liberi: 10 e 11.
    private val ruoli = mapOf(
        1L to Ruolo.PALLEGGIATORE, 2L to Ruolo.SCHIACCIATORE, 3L to Ruolo.CENTRALE,
        4L to Ruolo.OPPOSTO, 5L to Ruolo.SCHIACCIATORE, 6L to Ruolo.CENTRALE,
        10L to Ruolo.LIBERO, 11L to Ruolo.LIBERO,
    )

    private val set = SetPartita(id = 1, partitaId = 1, numero = 1, battiamoNoi = false, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, libero1 = 10, libero2 = 11)

    private fun libero(id: Long?, entra: Boolean) = Evento(setId = 1, tipo = TipoEvento.LIBERO, giocatoreId = id, nostro = entra)

    @Test
    fun `il libero entra al posto del centrale in seconda linea`() {
        val s = StatoSet.iniziale(set)
        assertEquals(6L, s.sostituitoDalLibero(ruoli))
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 10L), s.inCampoConLibero(ruoli))
    }

    @Test
    fun `quando il centrale batte il libero resta fuori`() {
        // Centrale 3 in zona 1: se battiamo noi batte lui, se riceviamo entra il libero.
        val ruotato = set.copy(z1 = 3, z2 = 4, z3 = 5, z4 = 6, z5 = 1, z6 = 2)
        assertNull(StatoSet.iniziale(ruotato.copy(battiamoNoi = true)).sostituitoDalLibero(ruoli))
        assertEquals(3L, StatoSet.iniziale(ruotato).sostituitoDalLibero(ruoli))
    }

    @Test
    fun `il centrale in prima linea non viene sostituito`() {
        // Centrali in zona 3 e 4 (non è una formazione classica): nessuno in seconda linea.
        val s = StatoSet.iniziale(set.copy(z4 = 6, z6 = 4))
        assertNull(s.sostituitoDalLibero(ruoli))
        assertEquals(s.inCampo, s.inCampoConLibero(ruoli))
    }

    @Test
    fun `si puo dire che il libero non entra e poi farlo rientrare`() {
        val spento = calcolaSet(set, listOf(libero(10, entra = false)), 25)
        assertFalse(spento.liberoAutomatico)
        assertNull(spento.sostituitoDalLibero(ruoli))
        val riacceso = calcolaSet(set, listOf(libero(10, entra = false), libero(10, entra = true)), 25)
        assertEquals(6L, riacceso.sostituitoDalLibero(ruoli))
    }

    @Test
    fun `scambio tra i due liberi`() {
        val s = calcolaSet(set, listOf(libero(11, entra = true)), 25)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 11L), s.inCampoConLibero(ruoli))
    }

    @Test
    fun `senza libero nel set non entra nessuno`() {
        val s = StatoSet.iniziale(set.copy(libero1 = null, libero2 = null))
        assertFalse(s.liberoAutomatico)
        assertNull(s.sostituitoDalLibero(ruoli))
    }

    @Test
    fun `il libero segue la rotazione`() {
        // Side-out vinto: si ruota, il centrale 6 va in zona 5 e resta sostituito; al servizio va il 2.
        val s = calcolaSet(set, listOf(Evento(setId = 1, tipo = TipoEvento.PUNTO_NOSTRO)), 25)
        assertEquals(listOf(2L, 3L, 4L, 5L, 6L, 1L), s.inCampo)
        assertEquals(6L, s.sostituitoDalLibero(ruoli))
        // Un altro cambio palla: il centrale 3 arriva in zona 1 al servizio, il 6 è in prima linea.
        val dopo = calcolaSet(
            set,
            List(2) { Evento(setId = 1, tipo = TipoEvento.PUNTO_NOSTRO) }.flatMapIndexed { i, e ->
                if (i == 0) listOf(e) else listOf(Evento(setId = 1, tipo = TipoEvento.PUNTO_AVVERSARIO), e)
            },
            25,
        )
        assertEquals(3L, dopo.inCampo[0])
        assertNull(dopo.sostituitoDalLibero(ruoli))
    }
}
