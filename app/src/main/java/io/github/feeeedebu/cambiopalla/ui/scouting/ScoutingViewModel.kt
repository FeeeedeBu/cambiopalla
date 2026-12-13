package io.github.feeeedebu.cambiopalla.ui.scouting

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.CausaPunto
import io.github.feeeedebu.cambiopalla.data.Competizione
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Evento
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.Squadra
import io.github.feeeedebu.cambiopalla.data.StatoPartita
import io.github.feeeedebu.cambiopalla.data.StatoSet
import io.github.feeeedebu.cambiopalla.data.TipoEvento
import io.github.feeeedebu.cambiopalla.data.Valutazione
import io.github.feeeedebu.cambiopalla.data.Vibrazione
import io.github.feeeedebu.cambiopalla.data.analizzaPartita
import io.github.feeeedebu.cambiopalla.data.battiamoNoiProposto
import io.github.feeeedebu.cambiopalla.data.calcolaSet
import io.github.feeeedebu.cambiopalla.data.numeriTimeout
import io.github.feeeedebu.cambiopalla.data.palleggioLoroIniziale
import io.github.feeeedebu.cambiopalla.data.partitaFinita
import io.github.feeeedebu.cambiopalla.data.puntiDelSet
import io.github.feeeedebu.cambiopalla.data.setPerVincere
import io.github.feeeedebu.cambiopalla.data.vibrazione
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface FaseScouting {
    data object Caricamento : FaseScouting
    data object SenzaConvocati : FaseScouting

    /** Formazione di partenza del set [numero]; [giocati] sono i set già chiusi, da poter correggere. */
    data class Formazione(val numero: Int, val precedente: SetPartita?, val giocati: List<SetPartita>) : FaseScouting


    /** [puntiSet] è il traguardo del set in corso, [setPerVincere] quello della partita. */
    data class Live(
        val set: SetPartita,
        val stato: StatoSet,
        val ultimo: Evento?,
        val setGiocati: List<SetPartita>,
        val puntiSet: Int,
        val setPerVincere: Int,
    ) : FaseScouting

    data class Finita(val set: List<SetPartita>) : FaseScouting
}

/** Un punto appena segnato senza azione e le cause da proporre. */
data class CausaInAttesa(val evento: Evento, val opzioni: List<CausaPunto>)

/** Set vinti e persi tra quelli chiusi. */
fun List<SetPartita>.risultato(): Pair<Int, Int> =
    filter { it.concluso }.let { chiusi -> chiusi.count { it.puntiNoi > it.puntiLoro } to chiusi.count { it.puntiNoi < it.puntiLoro } }

/** [vibra] si chiama sempre a salvataggio finito: chi sente la vibrazione sa che il dato c'è. */
class ScoutingViewModel(
    private val db: CambioPallaDatabase,
    private val partitaId: Long,
    private val vibra: (Vibrazione) -> Unit,
) : ViewModel() {

    private val scouting = db.scouting()

    var avversario by mutableStateOf("")
        private set

    val convocati: StateFlow<List<ConvocatoInCampo>> = scouting.convocati(partitaId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val competizione = flow {
        avversario = db.calendario().partita(partitaId)?.let { db.calendario().nomeAvversario(it.avversarioId) }.orEmpty()
        emit(db.calendario().competizioneDellaPartita(partitaId))
    }

    private var competizioneCaricata: Competizione? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val fase: StateFlow<FaseScouting> = combine(scouting.set(partitaId), scouting.convocati(partitaId), competizione) { set, conv, comp ->
        Triple(set, conv, comp)
    }.flatMapLatest { (set, conv, comp) ->
        competizioneCaricata = comp
        val aperto = set.lastOrNull { !it.concluso }
        val (vinti, persi) = set.risultato()
        when {
            comp == null -> flowOf(FaseScouting.Caricamento)
            aperto != null -> scouting.eventi(aperto.id).map { eventi ->
                val puntiSet = comp.puntiDelSet(aperto.numero)
                FaseScouting.Live(aperto, calcolaSet(aperto, eventi, puntiSet), eventi.lastOrNull(), set, puntiSet, comp.setPerVincere())
            }
            set.isNotEmpty() && comp.partitaFinita(vinti, persi) -> flowOf(FaseScouting.Finita(set))
            conv.isEmpty() -> flowOf(FaseScouting.SenzaConvocati)
            else -> flowOf(FaseScouting.Formazione(set.size + 1, set.lastOrNull(), set))
        }
    }.onEach { if (it is FaseScouting.Formazione) preparaFormazione(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FaseScouting.Caricamento)

    // --- Formazione di partenza ---

    /** Zone 1–6 (indice 0 = zona 1). */
    var zone by mutableStateOf(List<Long?>(6) { null })
        private set
    var liberi by mutableStateOf<List<Long>>(emptyList())
        private set
    var battiamoNoi by mutableStateOf(true)
        private set

    /** Zona del palleggiatore avversario a inizio set (1–6); null se non si sa. */
    var palleggioLoro by mutableStateOf<Int?>(null)
    private var formazionePreparata = 0

    private fun preparaFormazione(f: FaseScouting.Formazione) {
        if (f.numero == formazionePreparata) return
        formazionePreparata = f.numero
        val conv = convocati.value.map { it.giocatoreId }.toSet()
        val prec = f.precedente
        zone = prec?.formazione?.map { id -> id.takeIf { it in conv } } ?: List(6) { null }
        liberi = prec?.liberi?.filter { it in conv } ?: convocati.value.filter { it.libero }.map { it.giocatoreId }.take(2)
        battiamoNoi = battiamoNoiProposto(prec)
        // Di solito gli avversari ripartono con la stessa formazione del set prima.
        palleggioLoro = prec?.palleggioLoro
    }

    /** Mette il giocatore nella zona; se era già in un'altra zona i due si scambiano di posto. */
    fun assegnaZona(indice: Int, giocatoreId: Long) {
        val nuove = zone.toMutableList()
        val prima = nuove.indexOf(giocatoreId)
        if (prima >= 0) nuove[prima] = nuove[indice]
        nuove[indice] = giocatoreId
        zone = nuove
        liberi = liberi - giocatoreId
    }

    fun cambiaLibero(giocatoreId: Long) {
        liberi = if (giocatoreId in liberi) liberi - giocatoreId else (liberi + giocatoreId).takeLast(2)
        zone = zone.map { if (it == giocatoreId) null else it }
    }

    fun scegliServizio(noi: Boolean) {
        battiamoNoi = noi
    }

    val formazioneCompleta: Boolean get() = zone.all { it != null } && zone.toSet().size == 6

    fun iniziaSet(numero: Int) {
        if (!formazioneCompleta) return
        val z = zone.map { it!! }
        viewModelScope.launch {
            scouting.inserisciSet(
                SetPartita(
                    partitaId = partitaId, numero = numero, battiamoNoi = battiamoNoi,
                    z1 = z[0], z2 = z[1], z3 = z[2], z4 = z[3], z5 = z[4], z6 = z[5],
                    libero1 = liberi.getOrNull(0), libero2 = liberi.getOrNull(1),
                    palleggioLoro = palleggioLoro,
                ),
            )
            scouting.impostaStato(partitaId, StatoPartita.IN_CORSO)
        }
    }

    // --- Live ---

    /** Giocatore toccato dall'utente; se null vale quello proposto (chi batte). */
    var giocatoreScelto by mutableStateOf<Long?>(null)
        private set

    /** Fondamentale cambiato dall'utente; se null vale quello proposto dallo scambio. */
    var fondamentaleScelto by mutableStateOf<Fondamentale?>(null)
        private set

    fun scegliGiocatore(id: Long) {
        giocatoreScelto = if (giocatoreScelto == id) null else id
    }

    fun scegliFondamentale(f: Fondamentale) {
        fondamentaleScelto = f
    }

    private fun azzeraScelte() {
        giocatoreScelto = null
        fondamentaleScelto = null
    }

    private fun registra(set: SetPartita, e: Evento) {
        azzeraScelte()
        causaInAttesa = null
        viewModelScope.launch {
            scouting.inserisciEvento(e.copy(setId = set.id))
            vibra(e.vibrazione())
        }
    }

    fun azione(set: SetPartita, giocatoreId: Long, f: Fondamentale, v: Valutazione) =
        registra(set, Evento(setId = set.id, tipo = TipoEvento.AZIONE, giocatoreId = giocatoreId, fondamentale = f, valutazione = v))

    /** Il punto appena segnato con Punto noi / Punto loro, per chiedere come è nato; null se non c'è niente da chiedere. */
    var causaInAttesa by mutableStateOf<CausaInAttesa?>(null)
        private set

    /** Punto senza un'azione nostra; [prima] è lo stato del set prima del punto, per proporre solo le cause possibili. */
    fun punto(set: SetPartita, squadra: Squadra, prima: StatoSet) {
        val e = Evento(setId = set.id, tipo = if (squadra == Squadra.NOI) TipoEvento.PUNTO_NOSTRO else TipoEvento.PUNTO_AVVERSARIO)
        azzeraScelte()
        causaInAttesa = null
        viewModelScope.launch {
            val id = scouting.inserisciEvento(e)
            vibra(e.vibrazione())
            causaInAttesa = CausaInAttesa(e.copy(id = id), CausaPunto.possibili(squadra, prima.battiamoNoi, prima.scambio.isEmpty()))
        }
    }

    fun impostaCausa(causa: CausaPunto) {
        val attesa = causaInAttesa ?: return
        causaInAttesa = null
        viewModelScope.launch {
            scouting.aggiornaEvento(attesa.evento.copy(causa = causa))
            vibra(Vibrazione.REGISTRATO)
        }
    }

    fun lasciaCausa() {
        causaInAttesa = null
    }

    /** Il loro palleggiatore adesso è in zona [adesso] (null = non si sa): si ricalcola dove partiva a inizio set. */
    fun impostaPalleggioLoro(set: SetPartita, adesso: Int?, rotazioniLoro: Int) {
        viewModelScope.launch {
            val attuale = scouting.setPartita(set.id).first() ?: return@launch
            scouting.aggiornaSet(attuale.copy(palleggioLoro = adesso?.let { palleggioLoroIniziale(it, rotazioniLoro) }))
            vibra(Vibrazione.REGISTRATO)
        }
    }

    fun sostituzione(set: SetPartita, esce: Long, entra: Long) =
        registra(set, Evento(setId = set.id, tipo = TipoEvento.SOSTITUZIONE, giocatoreId = esce, entraId = entra))

    /** Da adesso gioca [liberoId] al posto del centrale in seconda linea ([entra]), oppure il libero non entra. */
    fun libero(set: SetPartita, liberoId: Long?, entra: Boolean) =
        registra(set, Evento(setId = set.id, tipo = TipoEvento.LIBERO, giocatoreId = liberoId, nostro = entra))

    fun timeout(set: SetPartita, nostro: Boolean) =
        registra(set, Evento(setId = set.id, tipo = TipoEvento.TIMEOUT, nostro = nostro))

    fun annulla(set: SetPartita) {
        azzeraScelte()
        causaInAttesa = null
        viewModelScope.launch {
            scouting.ultimoEvento(set.id)?.let {
                scouting.eliminaEvento(it)
                vibra(Vibrazione.ANNULLATO)
            }
        }
    }

    /** I numeri del pannello time-out; null finché non sono stati calcolati. */
    var numeri by mutableStateOf<NumeriLive?>(null)
        private set

    /** Ricalcola i numeri del set [aperto] e dell'intera partita dagli eventi salvati. */
    fun aggiornaNumeri(aperto: SetPartita) {
        val comp = competizioneCaricata ?: return
        viewModelScope.launch {
            val set = scouting.set(partitaId).first()
            val eventi = set.associate { it.id to scouting.eventi(it.id).first() }
            val ruoli = convocati.value.associate { it.giocatoreId to it.ruolo }
            val questo = set.firstOrNull { it.id == aperto.id } ?: aperto
            numeri = withContext(Dispatchers.Default) {
                NumeriLive(
                    set = numeriTimeout(analizzaPartita(listOf(questo), eventi, ruoli, comp)),
                    partita = numeriTimeout(analizzaPartita(set, eventi, ruoli, comp)),
                )
            }
        }
    }

    fun chiudiSet(live: FaseScouting.Live) {
        val chiuso = live.set.copy(concluso = true, puntiNoi = live.stato.puntiNoi, puntiLoro = live.stato.puntiLoro)
        azzeraScelte()
        causaInAttesa = null
        viewModelScope.launch {
            scouting.aggiornaSet(chiuso)
            val (vinti, persi) = live.setGiocati.map { if (it.id == chiuso.id) chiuso else it }.risultato()
            if (competizioneCaricata?.partitaFinita(vinti, persi) == true) scouting.impostaStato(partitaId, StatoPartita.CONCLUSA)
            vibra(Vibrazione.REGISTRATO)
        }
    }
}
