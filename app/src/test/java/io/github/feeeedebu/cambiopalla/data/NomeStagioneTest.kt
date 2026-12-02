package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class NomeStagioneTest {
    @Test
    fun `da luglio si propone la stagione che inizia quest'anno`() {
        assertEquals("2026/27", nomeStagioneSuggerito(LocalDate.of(2026, 7, 1)))
        assertEquals("2026/27", nomeStagioneSuggerito(LocalDate.of(2026, 12, 2)))
    }

    @Test
    fun `fino a giugno si propone la stagione iniziata l'anno prima`() {
        assertEquals("2025/26", nomeStagioneSuggerito(LocalDate.of(2026, 6, 30)))
    }

    @Test
    fun `cambio di secolo con due cifre`() {
        assertEquals("2099/00", nomeStagioneSuggerito(LocalDate.of(2099, 9, 1)))
    }
}
