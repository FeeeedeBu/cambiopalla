package io.github.feeeedebu.cambiopalla.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.Stagione
import io.github.feeeedebu.cambiopalla.data.StatoGiocatore
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.data.VocePartita
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeStato {
    data object Caricamento : HomeStato
    data object NessunaStagione : HomeStato
    data class ConStagione(
        val stagione: Stagione,
        val giocatori: Int,
        val liberi: Int,
        val infortunati: Int,
        /** La prima partita non ancora giocata, se c'è. */
        val prossima: VocePartita?,
        val partite: Int,
    ) : HomeStato
}

class HomeViewModel(private val db: CambioPallaDatabase) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val stato: StateFlow<HomeStato> = db.stagioni().corrente()
        .flatMapLatest { stagione ->
            if (stagione == null) {
                flowOf(HomeStato.NessunaStagione)
            } else {
                combine(db.giocatori().rosa(stagione.id), db.calendario().calendario(stagione.id)) { rosa, partite ->
                    val inRosa = rosa.filter { it.stato != StatoGiocatore.USCITO }
                    HomeStato.ConStagione(
                        stagione = stagione,
                        giocatori = inRosa.size,
                        liberi = inRosa.count { it.ruolo == Ruolo.LIBERO },
                        infortunati = inRosa.count { it.stato == StatoGiocatore.INFORTUNATO },
                        prossima = partite.firstOrNull { it.partita.stato != StatoPartita.CONCLUSA },
                        partite = partite.size,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeStato.Caricamento)

    fun creaStagione(nome: String) {
        viewModelScope.launch { db.stagioni().creaECorrente(nome) }
    }
}
