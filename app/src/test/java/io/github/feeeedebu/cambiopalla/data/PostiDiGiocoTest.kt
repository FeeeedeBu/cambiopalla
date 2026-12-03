package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PostiDiGiocoTest {

    // 5-1 classico: palleggiatore 1, banda 2, centrale 3, opposto 4, banda 5, centrale 6.
    private val ruoli = mapOf(
        1L to Ruolo.PALLEGGIATORE,
        2L to Ruolo.SCHIACCIATORE,
        3L to Ruolo.CENTRALE,
        4L to Ruolo.OPPOSTO,
        5L to Ruolo.SCHIACCIATORE,
        6L to Ruolo.CENTRALE,
    )
    private val p1 = listOf(1L, 2L, 3L, 4L, 5L, 6L)

    /** Il giocatore in ogni posto, da posto 1 a posto 6. */
    private fun posti(inCampo: List<Long>, inRicezione: Boolean) = postiDiGioco(inCampo, ruoli, inRicezione)

    @Test
    fun `in tutte le rotazioni banda in 4, centrale in 3, diagonale in 2`() {
        // Le rotazioni in ordine di gioco: P1, P6, P5, P4, P3, P2.
        (0 until 6).map { p1.ruota(it) }.forEach { campo ->
            val p = posti(campo, inRicezione = false)
            assertEquals(Ruolo.SCHIACCIATORE, ruoli[p[3]])
            assertEquals(Ruolo.CENTRALE, ruoli[p[2]])
            assertEquals(setOf(Ruolo.PALLEGGIATORE, Ruolo.OPPOSTO), setOf(ruoli[p[1]], ruoli[p[0]]))
            assertEquals(Ruolo.SCHIACCIATORE, ruoli[p[5]])
            assertEquals(Ruolo.CENTRALE, ruoli[p[4]])
            assertEquals(p.toSet(), campo.toSet())
        }
    }

    @Test
    fun `P1 in battuta fa il cambio di posto in prima linea`() {
        // Zone: 1 P, 2 banda, 3 centrale, 4 opposto, 5 banda, 6 centrale.
        assertEquals(listOf(1L, 4L, 3L, 2L, 6L, 5L), posti(p1, inRicezione = false))
    }

    @Test
    fun `P1 in ricezione la banda resta in posto 2`() {
        assertEquals(listOf(1L, 2L, 3L, 4L, 6L, 5L), posti(p1, inRicezione = true))
    }

    @Test
    fun `P4 in ricezione il palleggiatore va in posto 2`() {
        val p4 = p1.ruota(3) // zone: 1 opposto, 2 banda, 3 centrale, 4 palleggiatore, 5 banda, 6 centrale
        assertEquals(listOf(4L, 1L, 6L, 5L, 3L, 2L), posti(p4, inRicezione = true))
    }

    @Test
    fun `una linea senza un giocatore per tipo resta nelle zone`() {
        val dueBande = ruoli + (3L to Ruolo.SCHIACCIATORE)
        // Prima linea (zone 2, 3, 4) con due bande: resta com'è; la seconda linea si sistema lo stesso.
        assertEquals(listOf(1L, 2L, 3L, 4L, 6L, 5L), postiDiGioco(p1, dueBande, inRicezione = false))
        assertEquals(p1, postiDiGioco(p1, emptyMap(), inRicezione = false))
    }
}
