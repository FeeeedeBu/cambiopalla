package io.github.feeeedebu.cambiopalla.ui.calendario

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.Avversario
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.CompetizioneConFasi
import io.github.feeeedebu.cambiopalla.data.Partita
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.ui.comuni.comeDataOra
import io.github.feeeedebu.cambiopalla.ui.comuni.comeMillis
import io.github.feeeedebu.cambiopalla.ui.comuni.prossimoSabato
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class ModuloPartita(
    val competizioneId: Long? = null,
    val faseId: Long? = null,
    val avversario: String = "",
    val data: LocalDate = prossimoSabato().toLocalDate(),
    val ora: LocalTime = prossimoSabato().toLocalTime(),
    val inCasa: Boolean = true,
    val luogo: String = "",
    val giornata: String = "",
    val stato: StatoPartita = StatoPartita.PROGRAMMATA,
    val note: String = "",
) {
    val valido: Boolean get() = competizioneId != null && faseId != null && avversario.isNotBlank()
}

class PartitaViewModel(
    private val db: CambioPallaDatabase,
    private val stagioneId: Long,
    private val partitaId: Long,
) : ViewModel() {

    val nuova = partitaId == 0L

    var modulo by mutableStateOf(ModuloPartita())
        private set

    var pronto by mutableStateOf(false)
        private set

    private var originale: Partita? = null

    val competizioni: StateFlow<List<CompetizioneConFasi>> = db.calendario().competizioni(stagioneId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val avversari: StateFlow<List<Avversario>> = db.calendario().avversari(stagioneId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Giocatori convocati: si aggiorna quando si torna dalla schermata convocazioni. */
    val convocati: StateFlow<Int> = (if (nuova) flowOf(0) else db.convocazioni().quanti(partitaId))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        viewModelScope.launch {
            val elenco = db.calendario().competizioni(stagioneId).first()
            if (nuova) {
                // Con una sola competizione (e una sola fase) non serve scegliere.
                elenco.singleOrNull()?.let { scegliCompetizione(it) }
            } else {
                db.calendario().partita(partitaId)?.let { p ->
                    originale = p
                    val inizio = p.inizio.comeDataOra()
                    modulo = ModuloPartita(
                        competizioneId = db.calendario().competizioneDellaFase(p.faseId),
                        faseId = p.faseId,
                        avversario = db.calendario().nomeAvversario(p.avversarioId).orEmpty(),
                        data = inizio.toLocalDate(),
                        ora = inizio.toLocalTime(),
                        inCasa = p.inCasa,
                        luogo = p.luogo,
                        giornata = p.giornata?.toString().orEmpty(),
                        stato = p.stato,
                        note = p.note,
                    )
                }
            }
            pronto = true
        }
    }

    fun aggiorna(trasforma: ModuloPartita.() -> ModuloPartita) {
        modulo = modulo.trasforma()
    }

    fun scegliCompetizione(c: CompetizioneConFasi) {
        val fasi = c.fasiOrdinate
        modulo = modulo.copy(
            competizioneId = c.competizione.id,
            faseId = fasi.firstOrNull { it.id == modulo.faseId }?.id ?: fasi.firstOrNull()?.id,
        )
    }

    fun salva(fatto: () -> Unit) {
        val m = modulo
        val faseId = m.faseId ?: return
        if (!m.valido) return
        viewModelScope.launch {
            val avversarioId = db.calendario().idAvversario(stagioneId, m.avversario.trim())
            val p = Partita(
                id = originale?.id ?: 0,
                faseId = faseId,
                avversarioId = avversarioId,
                inizio = m.data.atTime(m.ora).comeMillis(),
                inCasa = m.inCasa,
                luogo = m.luogo.trim(),
                giornata = m.giornata.toIntOrNull(),
                stato = m.stato,
                note = m.note.trim(),
            )
            if (originale == null) db.calendario().inserisciPartita(p) else db.calendario().aggiornaPartita(p)
            fatto()
        }
    }

    fun elimina(fatto: () -> Unit) {
        val p = originale ?: return
        viewModelScope.launch {
            db.calendario().eliminaPartita(p)
            fatto()
        }
    }
}
