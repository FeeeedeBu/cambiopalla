package io.github.feeeedebu.cambiopalla.ui.rosa

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Giocatore
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.StatoGiocatore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Campi del modulo giocatore, così come li sta scrivendo l'utente. */
data class ModuloGiocatore(
    val cognome: String = "",
    val nome: String = "",
    val numero: String = "",
    val ruolo: Ruolo? = null,
    val stato: StatoGiocatore = StatoGiocatore.ATTIVO,
    val note: String = "",
) {
    val valido: Boolean get() = cognome.isNotBlank() && ruolo != null
}

/**
 * Crea un nuovo giocatore ([giocatoreId] = 0) o modifica uno esistente.
 */
class GiocatoreViewModel(
    private val db: CambioPallaDatabase,
    private val stagioneId: Long,
    private val giocatoreId: Long,
) : ViewModel() {

    val nuovo: Boolean = giocatoreId == 0L

    var modulo by mutableStateOf(ModuloGiocatore())
        private set

    /** false finché, in modifica, non è stato caricato il giocatore. */
    var pronto by mutableStateOf(nuovo)
        private set

    private var originale: Giocatore? = null

    /** false se il giocatore ha già set o azioni registrate: le statistiche non devono perdere pezzi. */
    var eliminabile by mutableStateOf(true)
        private set

    /** Il resto della rosa, per avvisare dei numeri già usati. */
    val rosa: StateFlow<List<Giocatore>> = db.giocatori().rosa(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (!nuovo) {
            viewModelScope.launch {
                db.giocatori().perId(giocatoreId)?.let { g ->
                    originale = g
                    eliminabile = !db.scouting().giocatoreUsato(g.id)
                    modulo = ModuloGiocatore(
                        cognome = g.cognome,
                        nome = g.nome,
                        numero = g.numeroAbituale?.toString() ?: "",
                        ruolo = g.ruolo,
                        stato = g.stato,
                        note = g.note,
                    )
                }
                pronto = true
            }
        }
    }

    fun aggiorna(trasforma: ModuloGiocatore.() -> ModuloGiocatore) {
        modulo = modulo.trasforma()
    }

    /** Il compagno che ha già lo stesso numero abituale, se c'è. */
    fun numeroGiaUsatoDa(rosa: List<Giocatore>): Giocatore? {
        val numero = modulo.numero.toIntOrNull() ?: return null
        return rosa.firstOrNull {
            it.id != giocatoreId && it.numeroAbituale == numero && it.stato != StatoGiocatore.USCITO
        }
    }

    fun salva(fatto: () -> Unit) {
        val m = modulo
        val ruolo = m.ruolo ?: return
        if (!m.valido) return
        viewModelScope.launch {
            val giocatore = Giocatore(
                id = originale?.id ?: 0,
                stagioneId = stagioneId,
                cognome = m.cognome.trim(),
                nome = m.nome.trim(),
                ruolo = ruolo,
                numeroAbituale = m.numero.toIntOrNull(),
                stato = m.stato,
                note = m.note.trim(),
            )
            if (originale == null) db.giocatori().inserisci(giocatore) else db.giocatori().aggiorna(giocatore)
            fatto()
        }
    }

    fun elimina(fatto: () -> Unit) {
        val g = originale ?: return
        viewModelScope.launch {
            db.giocatori().elimina(g)
            fatto()
        }
    }
}
