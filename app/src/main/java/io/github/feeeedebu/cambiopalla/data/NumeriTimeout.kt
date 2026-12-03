package io.github.feeeedebu.cambiopalla.data

/*
 * I numeri da guardare al time-out: quello che serve per decidere in trenta secondi.
 * Si ricavano dall'analisi del set in corso o dell'intera partita, come il report.
 */

/** Scambi vinti e persi in una rotazione, con side-out e break. */
data class SaldoRotazione(val rotazione: String, val sideOut: Rapporto, val breakPoint: Rapporto) {
    val vinti: Int get() = sideOut.vinti + breakPoint.vinti
    val persi: Int get() = sideOut.totale + breakPoint.totale - vinti
    val saldo: Int get() = vinti - persi
}

/** Un giocatore che ha dato punti agli avversari: quanti in tutto e con quali fondamentali. */
data class PuntiRegalati(val giocatoreId: Long, val punti: Int, val perFondamentale: Map<Fondamentale, Int>)

data class NumeriTimeout(
    /** Punti nostri con un'azione vincente. */
    val attacco: Int,
    val muro: Int,
    val ace: Int,
    /** Punti nostri senza un'azione nostra: errori degli avversari. */
    val erroriLoro: Int,
    /** Punti loro arrivati da un nostro errore registrato (azione sbagliata o fallo). */
    val regalati: Int,
    /** Punti loro senza un nostro errore: merito loro. */
    val meritoLoro: Int,
    /** Gli ultimi scambi (al massimo 10), dal più vecchio: true se vinto da noi. */
    val ultimi: List<Boolean>,
    val sideOut: Rapporto,
    val breakPoint: Rapporto,
    val rotazioni: List<SaldoRotazione>,
    /** La rotazione che rende meno (saldo più basso); null se non c'è ancora nessuno scambio. */
    val critica: SaldoRotazione?,
    /** Chi ha dato più punti agli avversari, al massimo tre, dal peggiore. */
    val attenzione: List<PuntiRegalati>,
) {
    val puntiFatti: Int get() = attacco + muro + ace
}

/** I punti che il giocatore ha dato agli avversari, fondamentale per fondamentale (errori, murate, invasioni…). */
fun StatGiocatore.puntiRegalati(): PuntiRegalati {
    val perFondamentale = fondamentali.mapValues { (f, c) ->
        Valutazione.entries.filter { esito(f, it) == Squadra.LORO }.sumOf { c[it] }
    }.filterValues { it > 0 }
    return PuntiRegalati(giocatoreId, perFondamentale.values.sum(), perFondamentale)
}

fun numeriTimeout(a: AnalisiPartita): NumeriTimeout {
    val vinti = a.scambi.filter { it.vinto }
    val persi = a.scambi.filter { !it.vinto }
    val rotazioni = a.perRotazione.map { (rot, so, bp) -> SaldoRotazione(rot, so, bp) }
    return NumeriTimeout(
        attacco = vinti.count { it.causa == Fondamentale.ATTACCO },
        muro = vinti.count { it.causa == Fondamentale.MURO },
        ace = vinti.count { it.causa == Fondamentale.BATTUTA },
        erroriLoro = vinti.count { it.causa == null },
        regalati = persi.count { it.nostroErrore },
        meritoLoro = persi.count { !it.nostroErrore },
        ultimi = a.scambi.takeLast(10).map { it.vinto },
        sideOut = a.sideOut,
        breakPoint = a.breakPoint,
        rotazioni = rotazioni,
        // A parità di saldo pesa di più la rotazione con più scambi persi.
        critica = rotazioni.minWithOrNull(compareBy<SaldoRotazione> { it.saldo }.thenByDescending { it.persi }),
        attenzione = a.giocatori.map { it.puntiRegalati() }.filter { it.punti > 0 }
            .sortedByDescending { it.punti }.take(3),
    )
}
