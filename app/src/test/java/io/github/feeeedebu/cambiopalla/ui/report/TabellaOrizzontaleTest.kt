package io.github.feeeedebu.cambiopalla.ui.report

import org.junit.Assert.assertEquals
import org.junit.Test

class TabellaOrizzontaleTest {

    private fun tabella(vararg larghezze: Int, aSinistra: Set<Int> = setOf(1)) =
        Tabella(intestazioni = larghezze.map { "" }, larghezze = larghezze.toList(), righe = emptyList(), aSinistra = aSinistra)

    @Test
    fun `l'avanzo va alle colonne di testo`() {
        // 40 + 100 + 4×40 = 300 dp; a 1,6 fanno 480, avanzano 120 per l'avversario.
        val l = allargata(tabella(40, 100, 40, 40, 40, 40), 600f)
        assertEquals(listOf(64f, 280f, 64f, 64f, 64f, 64f), l)
        assertEquals(600f, l.sum(), 0.01f)
    }

    @Test
    fun `una colonna di testo non diventa più di tre volte larga`() {
        val l = allargata(tabella(40, 100, 40), 2000f)
        assertEquals(listOf(64f, 480f, 64f), l)
    }

    @Test
    fun `senza colonne di testo restano allargate solo fino a 1,6`() {
        assertEquals(listOf(64f, 64f), allargata(tabella(40, 40, aSinistra = emptySet()), 1000f))
    }
}
