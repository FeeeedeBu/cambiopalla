package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListaConvocatiTest {

    private fun g(id: Long, cognome: String, numero: Int?, ruolo: Ruolo = Ruolo.SCHIACCIATORE, stato: StatoGiocatore = StatoGiocatore.ATTIVO) =
        Giocatore(id = id, stagioneId = 1, cognome = cognome, nome = "", ruolo = ruolo, numeroAbituale = numero, stato = stato)

    private val rosa = listOf(
        g(1, "Rossi", 7),
        g(2, "Bianchi", 10, Ruolo.LIBERO),
        g(3, "Verdi", null),
        g(4, "Neri", 3, stato = StatoGiocatore.INFORTUNATO),
        g(5, "Gialli", 9, stato = StatoGiocatore.USCITO),
    )

    private fun passata(partita: Long, giocatore: Long, numero: Int, inizio: Long, libero: Boolean = false) =
        ConvocazionePassata(partita, giocatore, numero, libero, inizio)

    @Test
    fun `prima convocazione della stagione propone tutti i disponibili con numero abituale e ruolo`() {
        val lista = proponiLista(rosa, salvate = emptyList(), passate = emptyList())
        assertEquals(OrigineLista.ROSA, lista.origine)
        assertEquals(listOf("Neri", "Rossi", "Bianchi", "Verdi"), lista.righe.map { it.giocatore.cognome })
        assertEquals(setOf(1L, 2L, 3L), lista.righe.filter { it.convocato }.map { it.giocatore.id }.toSet())
        assertTrue(lista.righe.single { it.giocatore.id == 2L }.libero)
        assertEquals("", lista.righe.single { it.giocatore.id == 3L }.numero)
    }

    @Test
    fun `senza convocazione salvata ripete la partita precedente piu vicina con i suoi numeri`() {
        val passate = listOf(
            passata(partita = 20, giocatore = 1, numero = 4, inizio = 2_000),
            passata(partita = 10, giocatore = 1, numero = 8, inizio = 1_000),
            passata(partita = 10, giocatore = 3, numero = 12, inizio = 1_000),
            passata(partita = 30, giocatore = 3, numero = 15, inizio = 9_000),
        ).perVicinanza(inizio = 5_000)
        val lista = proponiLista(rosa, salvate = emptyList(), passate = passate)
        assertEquals(OrigineLista.ALTRA_PARTITA, lista.origine)
        assertEquals(setOf(1L), lista.righe.filter { it.convocato }.map { it.giocatore.id }.toSet())
        // Rossi: maglia della partita 20, la precedente più recente. Verdi: la 10 viene prima della 30 futura.
        assertEquals("4", lista.righe.single { it.giocatore.id == 1L }.numero)
        assertEquals("12", lista.righe.single { it.giocatore.id == 3L }.numero)
    }

    @Test
    fun `la convocazione salvata vince e mostra anche chi e uscito dopo`() {
        val salvate = listOf(Convocazione(50, 5, 21, libero = false), Convocazione(50, 2, 1, libero = false))
        val lista = proponiLista(rosa, salvate, passate = emptyList())
        assertEquals(OrigineLista.SALVATA, lista.origine)
        assertEquals(setOf(2L, 5L), lista.righe.filter { it.convocato }.map { it.giocatore.id }.toSet())
        assertFalse(lista.righe.single { it.giocatore.id == 2L }.libero)
    }

    @Test
    fun `verifica segnala numeri doppi o mancanti e limiti superati`() {
        val righe = listOf(
            RigaConvocato(rosa[0], true, "7", libero = false),
            RigaConvocato(rosa[1], true, "7", libero = true),
            RigaConvocato(rosa[2], true, "", libero = true),
            RigaConvocato(rosa[3], false, "", libero = true),
        )
        val v = verificaLista(righe, maxConvocati = 2, maxLiberi = 1)
        assertEquals(3, v.convocati)
        assertEquals(2, v.liberi)
        assertEquals(setOf(7), v.numeriDoppi)
        assertEquals(4, v.problemi.size)
        assertFalse(v.ok)
    }

    @Test
    fun `lista corretta si puo salvare`() {
        val righe = listOf(RigaConvocato(rosa[0], true, "7", false), RigaConvocato(rosa[1], true, "10", true))
        assertTrue(verificaLista(righe, maxConvocati = 14, maxLiberi = 2).ok)
    }
}
