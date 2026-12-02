package io.github.feeeedebu.cambiopalla.ui.rosa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Giocatore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class RosaViewModel(db: CambioPallaDatabase, stagioneId: Long) : ViewModel() {

    /** null finché il database non ha risposto. */
    val rosa: StateFlow<List<Giocatore>?> = db.giocatori().rosa(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
