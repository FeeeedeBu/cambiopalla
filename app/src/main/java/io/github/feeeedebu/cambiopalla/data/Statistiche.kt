package io.github.feeeedebu.cambiopalla.data

/*
 * Statistiche ricavate dagli eventi: niente viene salvato già calcolato, così correggere
 * o annullare un evento aggiorna anche i report. Gli indicatori sono quelli dell'analisi funzionale.
 */

/** Quante volte è stato dato ciascun simbolo per un fondamentale. */
data class Conteggio(val perSimbolo: Map<Valutazione, Int> = emptyMap()) {
    val totale: Int get() = perSimbolo.values.sum()
    operator fun get(v: Valutazione): Int = perSimbolo[v] ?: 0
    fun piu(v: Valutazione) = Conteggio(perSimbolo + (v to get(v) + 1))
    operator fun plus(altro: Conteggio) =
        Conteggio(Valutazione.entries.associateWith { get(it) + altro[it] }.filterValues { it > 0 })

    private fun quota(n: Int): Double? = if (totale == 0) null else n.toDouble() / totale

    /** (# e +) sul totale: qualità generale del fondamentale. */
    val positivita: Double? get() = quota(get(Valutazione.PERFETTA) + get(Valutazione.POSITIVA))

    /** # sul totale: per la ricezione è la "perfetta". */
    val perfetta: Double? get() = quota(get(Valutazione.PERFETTA))

    /** Efficienza d'attacco: (# − = − /) sul totale, murate comprese. */
    val efficienzaAttacco: Double? get() = quota(get(Valutazione.PERFETTA) - get(Valutazione.ERRORE) - get(Valutazione.SCARSA))

    /** Efficienza in battuta: (# + + − =) sul totale. */
    val efficienzaBattuta: Double? get() = quota(get(Valutazione.PERFETTA) + get(Valutazione.POSITIVA) - get(Valutazione.ERRORE))
}

data class StatGiocatore(
    val giocatoreId: Long,
    val fondamentali: Map<Fondamentale, Conteggio>,
    /** Set in cui è stato in campo (in formazione o entrato con un cambio). */
    val setGiocati: Int,
) {
    fun di(f: Fondamentale): Conteggio = fondamentali[f] ?: Conteggio()

    /** Attacchi vincenti + muri punto + ace. */
    val punti: Int
        get() = di(Fondamentale.ATTACCO)[Valutazione.PERFETTA] + di(Fondamentale.MURO)[Valutazione.PERFETTA] +
            di(Fondamentale.BATTUTA)[Valutazione.PERFETTA]

    /** Somma dei "=" su tutti i fondamentali. */
    val errori: Int get() = fondamentali.values.sumOf { it[Valutazione.ERRORE] }
}

/** Uno scambio concluso: chi batteva, chi l'ha vinto e in che rotazione eravamo. */
data class Scambio(
    val numeroSet: Int,
    val battevamoNoi: Boolean,
    val vinto: Boolean,
    /** "P1"…"P6": zona del palleggiatore, come si usa nello scouting. */
    val rotazione: String,
    /** Il fondamentale dell'azione che ha chiuso lo scambio; null per i punti segnati senza azione. */
    val causa: Fondamentale? = null,
    /** Per i punti segnati senza azione: come è nato il punto, se è stato indicato. */
    val causaPunto: CausaPunto? = null,
    /** "P1"…"P6": zona del palleggiatore avversario; null se nel set non è stata indicata. */
    val rotazioneLoro: String? = null,
) {
    /** Punto loro arrivato da un nostro errore: un'azione sbagliata o un fallo indicato dopo "Punto loro". */
    val nostroErrore: Boolean get() = !vinto && (causa != null || causaPunto == CausaPunto.FALLO_NOSTRO)
}

/** Cambio palla: il primo attacco dopo la nostra ricezione. Contrattacco: ogni altro attacco. */
enum class FaseAttacco(val etichetta: String) { CAMBIO_PALLA("Cambio palla"), CONTRATTACCO("Contrattacco") }

/** Un attacco nostro con il contesto in cui è nato: per l'efficienza per fase e la distribuzione dell'alzata. */
data class AttaccoAnalizzato(
    val giocatoreId: Long,
    val ruolo: Ruolo?,
    val valutazione: Valutazione,
    val fase: FaseAttacco,
    /** true se l'attaccante era in prima linea (zone 2, 3, 4 della rotazione); null se non era tra i sei. */
    val primaLinea: Boolean?,
    val rotazione: String,
    /** Nel cambio palla, la nostra ricezione dello scambio, se registrata. */
    val ricezione: Valutazione?,
    /** L'alzata subito prima dell'attacco, se registrata. */
    val alzata: Valutazione?,
)

/** I simboli di una lista di attacchi, per usare gli stessi indicatori dei fondamentali. */
fun List<AttaccoAnalizzato>.conteggio(): Conteggio = fold(Conteggio()) { c, a -> c.piu(a.valutazione) }

/** Il punteggio in un momento del set; [correzione] se ci si è arrivati con una correzione a mano. */
data class Punteggio(val noi: Int, val loro: Int, val correzione: Boolean = false) {
    val scarto: Int get() = noi - loro
}

/** Punti di fila di una squadra: da [punteggi][AndamentoSet.punteggi]`[inizio]` a `[fine]`. */
data class Serie(val chi: Squadra, val inizio: Int, val fine: Int) {
    val punti: Int get() = fine - inizio
}

/** Il set punto per punto, per il grafico dell'andamento. */
data class AndamentoSet(
    val numeroSet: Int,
    /** Da 0–0 in poi: un elemento per ogni punto e per ogni correzione del punteggio. */
    val punteggi: List<Punteggio>,
    /** Timeout: posizione in [punteggi] del punteggio a cui è stato chiamato, e da chi. */
    val timeout: List<Pair<Int, Squadra>> = emptyList(),
) {
    /** Le serie di punti consecutivi; una correzione interrompe la serie in corso. */
    val serie: List<Serie>
        get() {
            val out = mutableListOf<Serie>()
            var chi: Squadra? = null
            var inizio = 0
            for (i in 1 until punteggi.size) {
                val p = punteggi[i]
                val prima = punteggi[i - 1]
                val segna = when {
                    p.correzione -> null
                    p.noi == prima.noi + 1 && p.loro == prima.loro -> Squadra.NOI
                    p.loro == prima.loro + 1 && p.noi == prima.noi -> Squadra.LORO
                    else -> null
                }
                if (segna != chi) {
                    if (chi != null) out += Serie(chi, inizio, i - 1)
                    chi = segna
                    inizio = i - 1
                }
            }
            if (chi != null) out += Serie(chi, inizio, punteggi.size - 1)
            return out
        }

    /** La serie più lunga di [squadra] (a parità, la prima); null se non ha segnato. */
    fun serieMigliore(squadra: Squadra): Serie? = serie.filter { it.chi == squadra }.maxByOrNull { it.punti }
}

/** Vinti su giocati, per side-out e break-point. */
data class Rapporto(val vinti: Int = 0, val totale: Int = 0) {
    val quota: Double? get() = if (totale == 0) null else vinti.toDouble() / totale
    operator fun plus(s: Scambio) = Rapporto(vinti + if (s.vinto) 1 else 0, totale + 1)
}

data class AnalisiPartita(
    val giocatori: List<StatGiocatore>,
    val scambi: List<Scambio>,
    /** Punti nostri senza un'azione registrata (errori avversari) e punti loro senza nostri errori. */
    val puntiNostriGenerici: Int,
    val puntiLoroGenerici: Int,
    val andamenti: List<AndamentoSet> = emptyList(),
    val attacchi: List<AttaccoAnalizzato> = emptyList(),
) {
    val squadra: Map<Fondamentale, Conteggio>
        get() = Fondamentale.entries.associateWith { f -> giocatori.fold(Conteggio()) { acc, g -> acc + g.di(f) } }

    /** Scambi vinti in ricezione sul totale degli scambi in ricezione. */
    val sideOut: Rapporto get() = scambi.filter { !it.battevamoNoi }.fold(Rapporto()) { r, s -> r + s }

    /** Scambi vinti al servizio sul totale degli scambi al servizio. */
    val breakPoint: Rapporto get() = scambi.filter { it.battevamoNoi }.fold(Rapporto()) { r, s -> r + s }

    fun perSet(numero: Int) = scambi.filter { it.numeroSet == numero }

    /** Side-out e break per rotazione, nell'ordine P1…P6 (e le eventuali rotazioni senza palleggiatore). */
    val perRotazione: List<Triple<String, Rapporto, Rapporto>>
        get() = scambi.groupBy { it.rotazione }.toSortedMap().map { (rot, lista) -> Triple(rot, lista.sideOut(), lista.breakPoint()) }

    /** I nostri side-out e break per ogni rotazione avversaria (zona del loro palleggiatore), dove è stata indicata. */
    val perRotazioneLoro: List<Triple<String, Rapporto, Rapporto>>
        get() = scambi.filter { it.rotazioneLoro != null }.groupBy { it.rotazioneLoro!! }.toSortedMap()
            .map { (rot, lista) -> Triple(rot, lista.sideOut(), lista.breakPoint()) }

    /** Scambi vinti e persi per ogni incrocio tra la nostra rotazione e la loro. */
    val incrocio: Map<Pair<String, String>, Rapporto>
        get() = scambi.filter { it.rotazioneLoro != null }.groupBy { it.rotazione to it.rotazioneLoro!! }
            .mapValues { (_, lista) -> lista.fold(Rapporto()) { r, s -> r + s } }

    /** Set in cui la rotazione avversaria è stata indicata, sul totale dei set con scambi. */
    val setConRotazioneLoro: Pair<Int, Int>
        get() = scambi.filter { it.rotazioneLoro != null }.map { it.numeroSet }.distinct().size to
            scambi.map { it.numeroSet }.distinct().size
}

private fun List<Scambio>.sideOut() = filter { !it.battevamoNoi }.fold(Rapporto()) { r, s -> r + s }

private fun List<Scambio>.breakPoint() = filter { it.battevamoNoi }.fold(Rapporto()) { r, s -> r + s }

/** Etichetta della rotazione: P + zona del palleggiatore; se non è chiaro chi alza, R + rotazioni dall'inizio. */
fun etichettaRotazione(stato: StatoSet, ruoli: Map<Long, Ruolo>): String {
    val palleggiatori = stato.inCampo.withIndex().filter { ruoli[it.value] == Ruolo.PALLEGGIATORE }
    return if (palleggiatori.size == 1) "P${palleggiatori.single().index + 1}" else "R${Math.floorMod(stato.rotazioni, 6) + 1}"
}

fun analizzaPartita(
    set: List<SetPartita>,
    eventi: Map<Long, List<Evento>>,
    ruoli: Map<Long, Ruolo>,
    competizione: Competizione,
): AnalisiPartita {
    val conteggi = mutableMapOf<Long, MutableMap<Fondamentale, Conteggio>>()
    val inCampoNelSet = mutableMapOf<Long, MutableSet<Int>>()
    val scambi = mutableListOf<Scambio>()
    var nostri = 0
    var loro = 0
    val andamenti = mutableListOf<AndamentoSet>()
    val attacchi = mutableListOf<AttaccoAnalizzato>()

    for (s in set) {
        val punti = competizione.puntiDelSet(s.numero)
        val punteggi = mutableListOf(Punteggio(0, 0))
        val timeout = mutableListOf<Pair<Int, Squadra>>()
        // I sei di partenza giocano il set; i liberi solo se hanno toccato palla.
        s.formazione.forEach { inCampoNelSet.getOrPut(it) { mutableSetOf() } += s.numero }
        var stato = StatoSet.iniziale(s)
        for (e in eventi[s.id].orEmpty()) {
            if (e.tipo == TipoEvento.AZIONE && e.giocatoreId != null && e.fondamentale != null && e.valutazione != null) {
                val mappa = conteggi.getOrPut(e.giocatoreId) { mutableMapOf() }
                mappa[e.fondamentale] = (mappa[e.fondamentale] ?: Conteggio()).piu(e.valutazione)
                inCampoNelSet.getOrPut(e.giocatoreId) { mutableSetOf() } += s.numero
                if (e.fondamentale == Fondamentale.ATTACCO) attacchi += stato.attacco(e.giocatoreId, e.valutazione, ruoli)
            }
            if (e.tipo == TipoEvento.SOSTITUZIONE && e.entraId != null) inCampoNelSet.getOrPut(e.entraId) { mutableSetOf() } += s.numero
            if (e.tipo == TipoEvento.PUNTO_NOSTRO) nostri++
            if (e.tipo == TipoEvento.PUNTO_AVVERSARIO) loro++
            val chi = e.punto()
            if (chi != null) {
                scambi += Scambio(
                    numeroSet = s.numero,
                    battevamoNoi = stato.battiamoNoi,
                    vinto = chi == Squadra.NOI,
                    rotazione = etichettaRotazione(stato, ruoli),
                    causa = e.fondamentale,
                    causaPunto = e.causa,
                    rotazioneLoro = palleggioLoro(s.palleggioLoro, stato.rotazioniLoro)?.let { "P$it" },
                )
            }
            if (e.tipo == TipoEvento.TIMEOUT) timeout += (punteggi.size - 1) to (if (e.nostro == true) Squadra.NOI else Squadra.LORO)
            stato = stato.applica(e, punti)
            val ultimo = punteggi.last()
            if (stato.puntiNoi != ultimo.noi || stato.puntiLoro != ultimo.loro) {
                punteggi += Punteggio(stato.puntiNoi, stato.puntiLoro, correzione = e.tipo == TipoEvento.CORREZIONE)
            }
        }
        andamenti += AndamentoSet(s.numero, punteggi, timeout)
    }

    val giocatori = (conteggi.keys + inCampoNelSet.keys).map { id ->
        StatGiocatore(id, conteggi[id].orEmpty(), inCampoNelSet[id]?.size ?: 0)
    }
    return AnalisiPartita(giocatori, scambi, nostri, loro, andamenti, attacchi)
}

/** L'attacco di [giocatoreId] nello scambio com'è adesso, prima di registrarlo. */
private fun StatoSet.attacco(giocatoreId: Long, v: Valutazione, ruoli: Map<Long, Ruolo>): AttaccoAnalizzato {
    val primo = scambio.none { it.fondamentale == Fondamentale.ATTACCO }
    val fase = if (!battiamoNoi && primo) FaseAttacco.CAMBIO_PALLA else FaseAttacco.CONTRATTACCO
    val zona = inCampo.indexOf(giocatoreId)
    return AttaccoAnalizzato(
        giocatoreId = giocatoreId,
        ruolo = ruoli[giocatoreId],
        valutazione = v,
        fase = fase,
        primaLinea = if (zona < 0) null else zona in 1..3,
        rotazione = etichettaRotazione(this, ruoli),
        ricezione = if (fase == FaseAttacco.CAMBIO_PALLA) scambio.lastOrNull { it.fondamentale == Fondamentale.RICEZIONE }?.valutazione else null,
        alzata = scambio.lastOrNull()?.takeIf { it.fondamentale == Fondamentale.ALZATA }?.valutazione,
    )
}

/**
 * Più partite messe insieme, per le statistiche di stagione: si sommano i tocchi e i set giocati di ogni giocatore
 * e si mettono in fila gli scambi. L'andamento punto per punto resta della singola partita.
 */
fun unisci(analisi: List<AnalisiPartita>): AnalisiPartita {
    val giocatori = analisi.flatMap { it.giocatori }.groupBy { it.giocatoreId }.map { (id, lista) ->
        StatGiocatore(
            giocatoreId = id,
            fondamentali = Fondamentale.entries.associateWith { f -> lista.fold(Conteggio()) { acc, g -> acc + g.di(f) } }
                .filterValues { it.totale > 0 },
            setGiocati = lista.sumOf { it.setGiocati },
        )
    }
    return AnalisiPartita(
        giocatori = giocatori,
        scambi = analisi.flatMap { it.scambi },
        puntiNostriGenerici = analisi.sumOf { it.puntiNostriGenerici },
        puntiLoroGenerici = analisi.sumOf { it.puntiLoroGenerici },
        attacchi = analisi.flatMap { it.attacchi },
    )
}

/** "54%" oppure "–" se non c'è nulla da contare. */
fun Double?.percento(): String = this?.let { "${Math.round(it * 100)}%" } ?: "–"
