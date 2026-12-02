package io.github.feeeedebu.cambiopalla.ui.convocazioni

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Convocazione
import io.github.feeeedebu.cambiopalla.data.OrigineLista
import io.github.feeeedebu.cambiopalla.data.RigaConvocato
import io.github.feeeedebu.cambiopalla.data.StatoGiocatore
import io.github.feeeedebu.cambiopalla.data.VerificaLista
import io.github.feeeedebu.cambiopalla.data.perVicinanza
import io.github.feeeedebu.cambiopalla.data.proponiLista
import io.github.feeeedebu.cambiopalla.data.verificaLista
import io.github.feeeedebu.cambiopalla.ui.comuni.dataOraBreve
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ConvocazioniViewModel(
    private val db: CambioPallaDatabase,
    private val stagioneId: Long,
    private val partitaId: Long,
) : ViewModel() {

    var pronto by mutableStateOf(false)
        private set

    var righe by mutableStateOf<List<RigaConvocato>>(emptyList())
        private set

    var origine by mutableStateOf(OrigineLista.ROSA)
        private set

    /** "Contro Volley Rossi" e "sab 5 dic · 18:00 · in casa". */
    var titolo by mutableStateOf("")
        private set
    var sottotitolo by mutableStateOf("")
        private set

    var maxConvocati by mutableStateOf(14)
        private set
    var maxLiberi by mutableStateOf(2)
        private set

    val verifica: VerificaLista get() = verificaLista(righe, maxConvocati, maxLiberi)

    init {
        viewModelScope.launch {
            val partita = db.calendario().partita(partitaId)
            if (partita != null) {
                db.calendario().competizioneDellaPartita(partitaId)?.let {
                    maxConvocati = it.maxConvocati
                    maxLiberi = it.maxLiberi
                }
                titolo = db.calendario().nomeAvversario(partita.avversarioId).orEmpty()
                sottotitolo = partita.inizio.dataOraBreve() + if (partita.inCasa) " · in casa" else " · in trasferta"
                val proposta = proponiLista(
                    rosa = db.giocatori().rosa(stagioneId).first(),
                    salvate = db.convocazioni().convocati(partitaId),
                    passate = db.convocazioni().altrePartite(stagioneId, partitaId).perVicinanza(partita.inizio),
                )
                righe = proposta.righe
                origine = proposta.origine
            }
            pronto = true
        }
    }

    fun cambia(giocatoreId: Long, trasforma: RigaConvocato.() -> RigaConvocato) {
        righe = righe.map { if (it.giocatore.id == giocatoreId) it.trasforma() else it }
    }

    /** Convoca tutti i disponibili (non infortunati) o nessuno. */
    fun tutti(convoca: Boolean) {
        righe = righe.map { it.copy(convocato = convoca && it.giocatore.stato == StatoGiocatore.ATTIVO) }
    }

    fun salva(fatto: () -> Unit) {
        if (!verifica.ok) return
        val convocati = righe.filter { it.convocato }.map {
            Convocazione(partitaId = partitaId, giocatoreId = it.giocatore.id, numero = it.numeroValido!!, libero = it.libero)
        }
        viewModelScope.launch {
            db.convocazioni().salva(partitaId, convocati)
            fatto()
        }
    }
}
