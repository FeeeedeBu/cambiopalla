package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuntoERotazioneLoroTest {

    private val comp = Competizione(stagioneId = 1, nome = "x", tipo = TipoCompetizione.CAMPIONATO, ufficiale = true, formato = Formato.MEGLIO_DI_5)
    private val ruoli = mapOf(1L to Ruolo.PALLEGGIATORE, 4L to Ruolo.SCHIACCIATORE)

    private fun punto(noi: Boolean, causa: CausaPunto? = null) =
        Evento(setId = 7, tipo = if (noi) TipoEvento.PUNTO_NOSTRO else TipoEvento.PUNTO_AVVERSARIO, causa = causa)

    @Test
    fun `ace ed errore in battuta solo a scambio appena cominciato con la loro battuta`() {
        val ricezione = CausaPunto.possibili(Squadra.LORO, battiamoNoi = false, scambioVuoto = true)
        assertTrue(CausaPunto.ACE_LORO in ricezione)
        assertTrue(CausaPunto.ERRORE_BATTUTA_LORO in CausaPunto.possibili(Squadra.NOI, battiamoNoi = false, scambioVuoto = true))

        val dopoRicezione = CausaPunto.possibili(Squadra.LORO, battiamoNoi = false, scambioVuoto = false)
        assertFalse(CausaPunto.ACE_LORO in dopoRicezione)
        assertFalse(CausaPunto.ERRORE_BATTUTA_LORO in CausaPunto.possibili(Squadra.NOI, battiamoNoi = true, scambioVuoto = true))
    }

    @Test
    fun `niente muro loro subito dopo la nostra battuta`() {
        assertFalse(CausaPunto.MURO_LORO in CausaPunto.possibili(Squadra.LORO, battiamoNoi = true, scambioVuoto = true))
        assertTrue(CausaPunto.MURO_LORO in CausaPunto.possibili(Squadra.LORO, battiamoNoi = true, scambioVuoto = false))
        assertTrue(CausaPunto.possibili(Squadra.NOI, true, false).all { it.nostro })
        assertTrue(CausaPunto.possibili(Squadra.LORO, true, false).none { it.nostro })
    }

    @Test
    fun `il palleggiatore avversario scende di zona a ogni loro cambio palla`() {
        assertEquals(3, palleggioLoro(3, 0))
        assertEquals(2, palleggioLoro(3, 1))
        assertEquals(1, palleggioLoro(3, 2))
        assertEquals(6, palleggioLoro(3, 3))
        assertEquals(3, palleggioLoro(3, 6))
        assertEquals(null, palleggioLoro(null, 2))
        // Indicato a metà set: si risale alla zona di partenza.
        (1..6).forEach { adesso ->
            (0..8).forEach { giri -> assertEquals(adesso, palleggioLoro(palleggioLoroIniziale(adesso, giri), giri)) }
        }
    }

    @Test
    fun `rotazione avversaria e incrocio nel report`() {
        // Battiamo noi in P1, loro partono col palleggiatore in zona 1.
        val set = SetPartita(id = 7, partitaId = 1, numero = 1, battiamoNoi = true, z1 = 1, z2 = 2, z3 = 3, z4 = 4, z5 = 5, z6 = 6, palleggioLoro = 1)
        val eventi = listOf(
            punto(noi = true, CausaPunto.ERRORE_ATTACCO_LORO), // break in P1 contro P1
            punto(noi = false, CausaPunto.ATTACCO_LORO), // perso in P1 contro P1: loro ruotano in P6
            punto(noi = true, CausaPunto.FALLO_LORO), // side-out vinto in P1 contro P6: noi andiamo in P6
            punto(noi = false, CausaPunto.FALLO_NOSTRO), // perso in P6 contro P6: loro in P5
        )
        val a = analizzaPartita(listOf(set), mapOf(7L to eventi), ruoli, comp)
        assertEquals(listOf("P1", "P1", "P6", "P6"), a.scambi.map { it.rotazioneLoro })
        assertEquals(listOf(CausaPunto.ERRORE_ATTACCO_LORO, CausaPunto.ATTACCO_LORO, CausaPunto.FALLO_LORO, CausaPunto.FALLO_NOSTRO), a.scambi.map { it.causaPunto })
        assertEquals(Rapporto(1, 2), a.incrocio["P1" to "P1"])
        assertEquals(Rapporto(1, 1), a.incrocio["P1" to "P6"])
        assertEquals(Rapporto(0, 1), a.incrocio["P6" to "P6"])
        assertEquals(1 to 1, a.setConRotazioneLoro)
        // Il fallo nostro è un nostro errore, l'attacco loro no.
        assertEquals(listOf(false, false, false, true), a.scambi.map { it.nostroErrore })

        val numeri = numeriTimeout(a)
        assertEquals(1, numeri.regalati)
        assertEquals(1, numeri.meritoLoro)
    }
}
