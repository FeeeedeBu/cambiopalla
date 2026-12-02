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
    TipoEvento.SOSTITUZIONE, TipoEvento.TIMEOUT, TipoEvento.CORREZIONE -> null
}

/** Punti per vincere il set: si vince con almeno 2 punti di scarto. */
fun Competizione.puntiDelSet(numero: Int): Int = when (formato) {
    Formato.MEGLIO_DI_5 -> if (numero == 5) puntiTieBreak else puntiSet
    Formato.MEGLIO_DI_3 -> if (numero == 3) puntiTieBreak else puntiSet
    Formato.SET_FISSI -> puntiSet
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
    val sostituzioni: Int,
    val timeoutNoi: Int,
    val timeoutLoro: Int,
    /** Azioni dello scambio in corso (dall'ultimo punto). */
    val scambio: List<Evento>,
    /** Set finito secondo il regolamento: va confermato prima di passare al successivo. */
    val vincitore: Squadra?,
) {
    val alServizio: Long? get() = if (battiamoNoi) inCampo[0] else null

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
            sostituzioni = 0,
            timeoutNoi = 0,
            timeoutLoro = 0,
            scambio = emptyList(),
            vincitore = null,
        )
    }
}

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
                scambio = emptyList(),
                vincitore = vincitoreSet(puntiNoi, loro, puntiPerVincere),
            )
        }
        e.tipo == TipoEvento.AZIONE -> copy(scambio = scambio + e)
        e.tipo == TipoEvento.SOSTITUZIONE -> {
            val i = inCampo.indexOf(e.giocatoreId)
            if (i < 0 || e.entraId == null) this
            else copy(inCampo = inCampo.toMutableList().also { it[i] = e.entraId }, sostituzioni = sostituzioni + 1)
        }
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

/** Chi batte per primo nel set [numero]: si alterna, il primo set (e il tie-break) li decide il sorteggio. */
fun battiamoNoiProposto(precedente: SetPartita?): Boolean = precedente?.let { !it.battiamoNoi } ?: true

/** Il vantaggio da mostrare accanto al punteggio, es. "+3". */
fun scarto(noi: Int, loro: Int): String = if (noi == loro) "" else (if (noi > loro) "+" else "−") + abs(noi - loro)
