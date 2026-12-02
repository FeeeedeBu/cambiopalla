package io.github.feeeedebu.cambiopalla.ui.calendario

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Competizione
import io.github.feeeedebu.cambiopalla.data.FaseConPartiteException
import io.github.feeeedebu.cambiopalla.data.FaseModificata
import io.github.feeeedebu.cambiopalla.data.Formato
import io.github.feeeedebu.cambiopalla.data.TipoCompetizione
import io.github.feeeedebu.cambiopalla.data.fasiSuggerite
import kotlinx.coroutines.launch

/** Una riga dell'elenco fasi nel modulo; [chiave] distingue le righe nuove (id = 0) tra loro. */
data class RigaFase(val chiave: Int, val id: Long, val nome: String)

data class ModuloCompetizione(
    val nome: String = "",
    val tipo: TipoCompetizione = TipoCompetizione.CAMPIONATO,
    val ufficiale: Boolean = true,
    val formato: Formato = Formato.MEGLIO_DI_5,
    val setFissi: String = "4",
    val puntiSet: String = "25",
    val puntiTieBreak: String = "15",
    val maxConvocati: String = "14",
    val maxLiberi: String = "2",
    val fasi: List<RigaFase> = emptyList(),
) {
    val valido: Boolean
        get() = nome.isNotBlank() &&
            fasi.isNotEmpty() && fasi.all { it.nome.isNotBlank() } &&
            (puntiSet.toIntOrNull() ?: 0) > 0 &&
            (puntiTieBreak.toIntOrNull() ?: 0) > 0 &&
            (maxConvocati.toIntOrNull() ?: 0) in 6..99 &&
            (maxLiberi.toIntOrNull() ?: -1) in 0..(maxConvocati.toIntOrNull() ?: 0) &&
            (formato != Formato.SET_FISSI || (setFissi.toIntOrNull() ?: 0) in 1..9)
}

private fun formatoPredefinito(tipo: TipoCompetizione) = when (tipo) {
    TipoCompetizione.CAMPIONATO, TipoCompetizione.COPPA -> Formato.MEGLIO_DI_5
    TipoCompetizione.TORNEO -> Formato.MEGLIO_DI_3
    TipoCompetizione.AMICHEVOLE -> Formato.SET_FISSI
}

class CompetizioneViewModel(
    private val db: CambioPallaDatabase,
    private val stagioneId: Long,
    private val competizioneId: Long,
) : ViewModel() {

    val nuova = competizioneId == 0L

    private var prossimaChiave = 0

    var modulo by mutableStateOf(ModuloCompetizione(fasi = righe(fasiSuggerite(TipoCompetizione.CAMPIONATO))))
        private set

    var pronto by mutableStateOf(nuova)
        private set

    /** Messaggio d'errore da mostrare (es. fase con partite non eliminabile). */
    var errore by mutableStateOf<String?>(null)
        private set

    /** Partite già inserite: servono per avvisare prima di eliminare la competizione. */
    var partite by mutableStateOf(0)
        private set

    private var originale: Competizione? = null

    init {
        if (!nuova) {
            viewModelScope.launch {
                db.calendario().competizione(competizioneId)?.let { cf ->
                    val c = cf.competizione
                    originale = c
                    modulo = ModuloCompetizione(
                        nome = c.nome,
                        tipo = c.tipo,
                        ufficiale = c.ufficiale,
                        formato = c.formato,
                        setFissi = c.setFissi.toString(),
                        puntiSet = c.puntiSet.toString(),
                        puntiTieBreak = c.puntiTieBreak.toString(),
                        maxConvocati = c.maxConvocati.toString(),
                        maxLiberi = c.maxLiberi.toString(),
                        fasi = cf.fasiOrdinate.map { RigaFase(prossimaChiave++, it.id, it.nome) },
                    )
                    partite = db.calendario().partiteNellaCompetizione(c.id)
                }
                pronto = true
            }
        }
    }

    private fun righe(nomi: List<String>) = nomi.map { RigaFase(prossimaChiave++, 0, it) }

    fun aggiorna(trasforma: ModuloCompetizione.() -> ModuloCompetizione) {
        modulo = modulo.trasforma()
        errore = null
    }

    /** Cambiando tipo su una competizione nuova si aggiornano anche le proposte non ancora toccate. */
    fun scegliTipo(tipo: TipoCompetizione) {
        val m = modulo
        val fasiNonToccate = m.fasi.map { it.nome } == fasiSuggerite(m.tipo) && m.fasi.all { it.id == 0L }
        modulo = m.copy(
            tipo = tipo,
            ufficiale = tipo != TipoCompetizione.AMICHEVOLE,
            formato = if (nuova) formatoPredefinito(tipo) else m.formato,
            fasi = if (nuova && fasiNonToccate) righe(fasiSuggerite(tipo)) else m.fasi,
            nome = if (nuova && m.nome.isBlank() && tipo == TipoCompetizione.AMICHEVOLE) "Amichevoli" else m.nome,
        )
        errore = null
    }

    fun aggiungiFase() = aggiorna { copy(fasi = fasi + RigaFase(prossimaChiave++, 0, "")) }

    fun rinominaFase(chiave: Int, nome: String) =
        aggiorna { copy(fasi = fasi.map { if (it.chiave == chiave) it.copy(nome = nome) else it }) }

    fun togliFase(chiave: Int) = aggiorna { copy(fasi = fasi.filterNot { it.chiave == chiave }) }

    fun salva(fatto: () -> Unit) {
        val m = modulo
        if (!m.valido) return
        val c = Competizione(
            id = originale?.id ?: 0,
            stagioneId = stagioneId,
            nome = m.nome.trim(),
            tipo = m.tipo,
            ufficiale = m.ufficiale,
            formato = m.formato,
            setFissi = m.setFissi.toIntOrNull() ?: 4,
            puntiSet = m.puntiSet.toInt(),
            puntiTieBreak = m.puntiTieBreak.toInt(),
            maxConvocati = m.maxConvocati.toInt(),
            maxLiberi = m.maxLiberi.toInt(),
        )
        viewModelScope.launch {
            try {
                db.calendario().salvaCompetizione(c, m.fasi.map { FaseModificata(it.id, it.nome.trim()) })
                fatto()
            } catch (e: FaseConPartiteException) {
                errore = "La fase \"${e.fase}\" ha già delle partite: spostale o eliminale prima di togliere la fase."
            }
        }
    }

    fun elimina(fatto: () -> Unit) {
        val c = originale ?: return
        viewModelScope.launch {
            db.calendario().eliminaCompetizione(c)
            fatto()
        }
    }
}
