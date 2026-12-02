package io.github.feeeedebu.cambiopalla.ui.stagioni

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Stagione
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StagioniViewModel(private val db: CambioPallaDatabase) : ViewModel() {

    /** null finché il database non ha risposto. */
    val stagioni: StateFlow<List<Stagione>?> = db.stagioni().tutte()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun crea(nome: String) {
        viewModelScope.launch { db.stagioni().creaECorrente(nome) }
    }

    fun rendiCorrente(stagione: Stagione) {
        viewModelScope.launch { db.stagioni().impostaCorrente(stagione.id) }
    }

    fun rinomina(stagione: Stagione, nome: String) {
        viewModelScope.launch { db.stagioni().aggiorna(stagione.copy(nome = nome)) }
    }

    fun elimina(stagione: Stagione) {
        viewModelScope.launch { db.stagioni().elimina(stagione) }
    }
}
