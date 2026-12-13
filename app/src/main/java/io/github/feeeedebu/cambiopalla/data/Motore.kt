package io.github.feeeedebu.cambiopalla.data

import kotlin.math.abs

/*
 * Motore della partita: dallo stato di partenza del set e dalla lista degli eventi ricava punteggio,
 * servizio, rotazione e giocatori in campo. Niente viene salvato già calcolato: annullare un'azione
 * vuol dire solo togliere l'ultimo evento e ricalcolare.
 */

enum class Squadra { NOI, LORO }

/** Chi vince lo scambio con questa azione; null se lo scambio continua. */
fun esito(f: Fondamentale, v: Valutazione): Squadra? = when {
    v == Valutazione.ERRORE -> Squadra.LORO
    v == Valutazione.PERFETTA && f in setOf(Fondamentale.BATTUTA, Fondamentale.ATTACCO, Fondamentale.MURO) -> Squadra.NOI
    // Attacco murato e invasione a muro: punto a loro.
    v == Valutazione.SCARSA && f in setOf(Fondamentale.ATTACCO, Fondamentale.MURO) -> Squadra.LORO
    else -> null
}

fun Evento.punto(): Squadra? = when (tipo) {
    TipoEvento.AZIONE -> if (fondamentale != null && valutazione != null) esito(fondamentale, valutazione) else null
    TipoEvento.PUNTO_NOSTRO -> Squadra.NOI
    TipoEvento.PUNTO_AVVERSARIO -> Squadra.LORO
    TipoEvento.SOSTITUZIONE, TipoEvento.TIMEOUT, TipoEvento.CORREZIONE, TipoEvento.LIBERO -> null
}

/** Punti per vincere il set: si vince con almeno 2 punti di scarto. */
fun Competizione.puntiDelSet(numero: Int): Int = when (formato) {
    Formato.MEGLIO_DI_5 -> if (numero == 5) puntiTieBreak else puntiSet
    Formato.MEGLIO_DI_3 -> if (numero == 3) puntiTieBreak else puntiSet
    Formato.SET_FISSI -> puntiSet
}

/** Set che servono per vincere la partita; con i set fissi si giocano tutti. */
fun Competizione.setPerVincere(): Int = when (formato) {
    Formato.MEGLIO_DI_5 -> 3
    Formato.MEGLIO_DI_3 -> 2
    Formato.SET_FISSI -> setFissi
}

fun Competizione.partitaFinita(vintiNoi: Int, vintiLoro: Int): Boolean = when (formato) {
    Formato.MEGLIO_DI_5 -> maxOf(vintiNoi, vintiLoro) >= 3
    Formato.MEGLIO_DI_3 -> maxOf(vintiNoi, vintiLoro) >= 2
    Formato.SET_FISSI -> vintiNoi + vintiLoro >= setFissi
}

fun vincitoreSet(noi: Int, loro: Int, punti: Int): Squadra? = when {
    noi >= punti && noi - loro >= 2 -> Squadra.NOI
    loro >= punti && loro - noi >= 2 -> Squadra.LORO
    else -> null
}

/** Rotazione in senso orario dopo un cambio palla vinto: chi era in zona 2 va a battere. */
fun List<Long>.ruota(): List<Long> = drop(1) + first()

/** Cambi consentiti in ogni set dal regolamento (quelli eccezionali, per infortunio, non contano). */
const val CAMBI_PER_SET = 6

/** Time-out che ogni squadra può chiamare in un set. */
const val TIMEOUT_PER_SET = 2

sealed interface Irregolarita {
    data object CambiFiniti : Irregolarita
    /** Chi esce è legato a [compagno]: può uscire solo per farlo entrare. */
    data class EsceSoloPer(val compagno: Long) : Irregolarita
    /** Chi entra è legato a [compagno]: può entrare solo al suo posto. */
    data class EntraSoloPer(val compagno: Long) : Irregolarita
    /** [giocatore] e [compagno] hanno già fatto cambio e rientro in questo set. */
    data class GiaRientrato(val giocatore: Long, val compagno: Long) : Irregolarita
}

/** Ruota di [volte] posizioni: negative vuol dire all'indietro. */
fun List<Long>.ruota(volte: Int): List<Long> = Math.floorMod(volte, size).let { n -> drop(n) + take(n) }

data class StatoSet(
    val puntiNoi: Int,
    val puntiLoro: Int,
    val battiamoNoi: Boolean,
    /** Giocatori in campo, indice 0 = zona 1 … indice 5 = zona 6. */
    val inCampo: List<Long>,
    /** Rotazioni fatte dall'inizio del set. */
    val rotazioni: Int,
    /** Cambi fatti nel set, in ordine: (chi esce, chi entra). */
    val cambi: List<Pair<Long, Long>>,
    val timeoutNoi: Int,
    val timeoutLoro: Int,
    /** Azioni dello scambio in corso (dall'ultimo punto). */
    val scambio: List<Evento>,
    /** Set finito secondo il regolamento: va confermato prima di passare al successivo. */
    val vincitore: Squadra?,
    /** Il libero che gioca adesso; null se non c'è. */
    val libero: Long? = null,
    /** true se il libero entra da solo al posto del centrale in seconda linea. */
    val liberoAutomatico: Boolean = false,
    /** Rotazioni fatte dagli avversari dall'inizio del set: una per ogni cambio palla che vincono. */
    val rotazioniLoro: Int = 0,
) {
    val alServizio: Long? get() = if (battiamoNoi) inCampo[0] else null

    val sostituzioni: Int get() = cambi.size

    /** Con chi [giocatoreId] è legato dai cambi del set: il titolare e la sua riserva possono scambiarsi solo tra loro. */
    fun compagno(giocatoreId: Long): Long? = cambi.firstNotNullOfOrNull { (esce, entra) ->
        when (giocatoreId) {
            esce -> entra
            entra -> esce
            else -> null
        }
    }

    /** Quante volte [a] e [b] si sono dati il cambio nel set: a 2 hanno fatto cambio e rientro. */
    fun scambi(a: Long, b: Long): Int = cambi.count { it == a to b || it == b to a }

    /**
     * Perché il cambio non rispetta il regolamento (al massimo [CAMBI_PER_SET] cambi; la riserva entra una volta sola,
     * al posto di un titolare, e può uscire solo per far rientrare lui), oppure null se è regolare.
     */
    fun irregolarita(esce: Long, entra: Long): Irregolarita? {
        val compagnoEsce = compagno(esce)
        val compagnoEntra = compagno(entra)
        return when {
            sostituzioni >= CAMBI_PER_SET -> Irregolarita.CambiFiniti
            compagnoEsce != null && scambi(esce, compagnoEsce) >= 2 -> Irregolarita.GiaRientrato(esce, compagnoEsce)
            compagnoEntra != null && scambi(entra, compagnoEntra) >= 2 -> Irregolarita.GiaRientrato(entra, compagnoEntra)
            compagnoEsce != null && compagnoEsce != entra -> Irregolarita.EsceSoloPer(compagnoEsce)
            compagnoEntra != null && compagnoEntra != esce -> Irregolarita.EntraSoloPer(compagnoEntra)
            else -> null
        }
    }

    /** Il fondamentale più probabile per il prossimo tocco, da proporre già selezionato. */
    val fondamentaleProposto: Fondamentale
        get() = when (scambio.lastOrNull()?.fondamentale) {
            null -> if (battiamoNoi) Fondamentale.BATTUTA else Fondamentale.RICEZIONE
            Fondamentale.RICEZIONE, Fondamentale.DIFESA, Fondamentale.ALZATA -> Fondamentale.ATTACCO
            Fondamentale.BATTUTA, Fondamentale.ATTACCO, Fondamentale.MURO -> Fondamentale.DIFESA
        }

    /** A inizio scambio, se battiamo noi, il giocatore è per forza quello in zona 1. */
    val giocatoreProposto: Long? get() = if (scambio.isEmpty()) alServizio else null

    companion object {
        fun iniziale(set: SetPartita) = StatoSet(
            puntiNoi = 0,
            puntiLoro = 0,
            battiamoNoi = set.battiamoNoi,
            inCampo = set.formazione,
            rotazioni = 0,
            cambi = emptyList(),
            timeoutNoi = 0,
            timeoutLoro = 0,
            scambio = emptyList(),
            vincitore = null,
            libero = set.libero1 ?: set.libero2,
            liberoAutomatico = set.liberi.isNotEmpty(),
        )
    }

    /**
     * Il centrale che il libero sostituisce adesso: quello in seconda linea (zone 5, 6 e 1), tranne quando batte.
     * Null se il libero non entra (spento, assente o senza centrali in seconda linea).
     */
    fun sostituitoDalLibero(ruoli: Map<Long, Ruolo>): Long? {
        if (!liberoAutomatico || libero == null) return null
        return SECONDA_LINEA.map { inCampo[it] }
            .firstOrNull { id -> ruoli[id] == Ruolo.CENTRALE && !(battiamoNoi && id == inCampo[0]) }
    }

    /** I sei in campo davvero: come [inCampo], con il libero al posto del centrale che sostituisce. */
    fun inCampoConLibero(ruoli: Map<Long, Ruolo>): List<Long> {
        val fuori = sostituitoDalLibero(ruoli) ?: return inCampo
        return inCampo.map { if (it == fuori) libero!! else it }
    }
}

/** Indici di [StatoSet.inCampo] della seconda linea: zona 5, zona 6, zona 1. */
private val SECONDA_LINEA = listOf(4, 5, 0)

fun calcolaSet(set: SetPartita, eventi: List<Evento>, puntiPerVincere: Int): StatoSet =
    eventi.fold(StatoSet.iniziale(set)) { s, e -> s.applica(e, puntiPerVincere) }

/** Lo stato dopo ciascun evento, nello stesso ordine: serve per mostrare il punteggio accanto a ogni azione. */
fun cronologia(set: SetPartita, eventi: List<Evento>, puntiPerVincere: Int): List<StatoSet> =
    eventi.runningFold(StatoSet.iniziale(set)) { s, e -> s.applica(e, puntiPerVincere) }.drop(1)

internal fun StatoSet.applica(e: Evento, puntiPerVincere: Int): StatoSet {
    val punto = e.punto()
    return when {
        punto == Squadra.NOI -> {
            val sideOut = !battiamoNoi
            val noi = puntiNoi + 1
            copy(
                puntiNoi = noi,
                battiamoNoi = true,
                inCampo = if (sideOut) inCampo.ruota() else inCampo,
                rotazioni = if (sideOut) rotazioni + 1 else rotazioni,
                scambio = emptyList(),
                vincitore = vincitoreSet(noi, puntiLoro, puntiPerVincere),
            )
        }
        punto == Squadra.LORO -> {
            val loro = puntiLoro + 1
            copy(
                puntiLoro = loro,
                battiamoNoi = false,
                // Se battevamo noi, il punto è un loro cambio palla: ruotano.
                rotazioniLoro = if (battiamoNoi) rotazioniLoro + 1 else rotazioniLoro,
                scambio = emptyList(),
                vincitore = vincitoreSet(puntiNoi, loro, puntiPerVincere),
            )
        }
        e.tipo == TipoEvento.AZIONE -> copy(scambio = scambio + e)
        e.tipo == TipoEvento.SOSTITUZIONE -> {
            val i = inCampo.indexOf(e.giocatoreId)
            if (i < 0 || e.entraId == null) this
            else copy(inCampo = inCampo.toMutableList().also { it[i] = e.entraId }, cambi = cambi + (e.giocatoreId!! to e.entraId))
        }
        e.tipo == TipoEvento.LIBERO -> copy(libero = e.giocatoreId, liberoAutomatico = e.nostro ?: true)
        e.tipo == TipoEvento.TIMEOUT -> if (e.nostro == true) copy(timeoutNoi = timeoutNoi + 1) else copy(timeoutLoro = timeoutLoro + 1)
        e.tipo == TipoEvento.CORREZIONE -> {
            val noi = e.puntiNoi ?: puntiNoi
            val loro = e.puntiLoro ?: puntiLoro
            val giri = e.rotazioni ?: 0
            copy(
                puntiNoi = noi,
                puntiLoro = loro,
                battiamoNoi = e.nostro ?: battiamoNoi,
                inCampo = inCampo.ruota(giri),
                rotazioni = rotazioni + giri,
                scambio = emptyList(),
                vincitore = vincitoreSet(noi, loro, puntiPerVincere),
            )
        }
        else -> this
    }
}

/**
 * Zona (1–6) del palleggiatore avversario dopo [rotazioniLoro] rotazioni, se a inizio set era in [iniziale].
 * Ruotando la zona scende: chi è in zona 2 va in zona 1, chi è in zona 1 va in zona 6.
 */
fun palleggioLoro(iniziale: Int?, rotazioniLoro: Int): Int? = iniziale?.let { Math.floorMod(it - 1 - rotazioniLoro, 6) + 1 }

/** Il contrario di [palleggioLoro]: dove partiva il loro palleggiatore, se dopo [rotazioniLoro] rotazioni è in [adesso]. */
fun palleggioLoroIniziale(adesso: Int, rotazioniLoro: Int): Int = Math.floorMod(adesso - 1 + rotazioniLoro, 6) + 1

/** Chi batte per primo nel set [numero]: si alterna, il primo set (e il tie-break) li decide il sorteggio. */
fun battiamoNoiProposto(precedente: SetPartita?): Boolean = precedente?.let { !it.battiamoNoi } ?: true

/** Il vantaggio da mostrare accanto al punteggio, es. "+3". */
fun scarto(noi: Int, loro: Int): String = if (noi == loro) "" else (if (noi > loro) "+" else "−") + abs(noi - loro)
