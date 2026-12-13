package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TemaTest {

    @Test
    fun `il tema salvato si ritrova dal nome`() {
        Tema.entries.forEach { assertEquals(it, Tema.daNome(it.name)) }
    }

    @Test
    fun `senza preferenza o con un tema che non esiste piu si usa Giovanile`() {
        assertEquals(Tema.GIOVANILE, Tema.daNome(null))
        assertEquals(Tema.GIOVANILE, Tema.daNome("NEON"))
    }

    @Test
    fun `i set per vincere dipendono dal formato`() {
        fun set(formato: Formato, fissi: Int = 4) =
            Competizione(stagioneId = 1, nome = "", tipo = TipoCompetizione.entries.first(), ufficiale = true, formato = formato, setFissi = fissi).setPerVincere()
        assertEquals(3, set(Formato.MEGLIO_DI_5))
        assertEquals(2, set(Formato.MEGLIO_DI_3))
        assertEquals(5, set(Formato.SET_FISSI, fissi = 5))
    }
}
