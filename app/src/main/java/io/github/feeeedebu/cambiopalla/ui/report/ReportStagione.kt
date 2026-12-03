package io.github.feeeedebu.cambiopalla.ui.report

import io.github.feeeedebu.cambiopalla.data.AnalisiPartita
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.StatGiocatore
import io.github.feeeedebu.cambiopalla.data.Valutazione
import io.github.feeeedebu.cambiopalla.data.numeriTimeout
import io.github.feeeedebu.cambiopalla.data.percento
import io.github.feeeedebu.cambiopalla.data.unisci

/*
 * Statistiche di più partite: la stagione (o una parte, filtrata per competizione e avversario),
 * l'andamento partita dopo partita, quello di un giocatore e il confronto tra due partite.
 * Sono report come quello della partita: la schermata e il PDF li disegnano allo stesso modo.
 */

/** Una partita giocata con lo scouting, con quello che serve per le statistiche di stagione. */
data class PartitaDellaStagione(
    val id: Long,
    /** Data breve per tabelle e grafici, es. "12/10". */
    val data: String,
    val avversario: String,
    val competizione: String,
    /** true se la partita è finita (si conta tra le vinte o le perse). */
    val conclusa: Boolean,
    val set: List<SetPartita>,
    val analisi: AnalisiPartita,
) {
    val setVinti: Int get() = set.count { it.concluso && it.puntiNoi > it.puntiLoro }
    val setPersi: Int get() = set.count { it.concluso && it.puntiNoi < it.puntiLoro }

    /** "3–1", con "…" se la partita non è finita. */
    val risultato: String get() = "$setVinti–$setPersi" + if (conclusa) "" else "…"

    /** "12/10 Rossi": per riconoscerla in un elenco o in un'intestazione. */
    val nome: String get() = "$data $avversario"
}

data class DatiStagione(
    /** Es. "Stagione 2025/26". */
    val titolo: String,
    /** I filtri applicati, es. "Campionato · contro Rossi"; vuoto se sono tutte. */
    val filtro: String,
    /** Le partite da considerare, in ordine di data. */
    val partite: List<PartitaDellaStagione>,
    /** La rosa, con il numero di maglia abituale (0 se non c'è). */
    val rosa: List<ConvocatoInCampo>,
    /** Se scelto, si aggiunge il suo andamento partita dopo partita. */
    val giocatore: ConvocatoInCampo? = null,
)

fun componiReportStagione(d: DatiStagione): Report {
    val p = d.partite
    val concluse = p.filter { it.conclusa }
    val vinte = concluse.count { it.setVinti > it.setPersi }
    val perse = concluse.count { it.setVinti < it.setPersi }
    val a = unisci(p.map { it.analisi })

    val andamento = Sezione(
        titolo = "Partita dopo partita",
        grafici = if (p.size >= 2) {
            listOf(
                Grafico.Linee(
                    etichette = p.map { it.data },
                    serie = listOf(
                        SerieLinee("Side-out", Tono.NOI, p.map { it.analisi.sideOut.quota }),
                        SerieLinee("Break-point", Tono.GIALLO, p.map { it.analisi.breakPoint.quota }),
                        SerieLinee("Ricezione positiva", Tono.NOI_TENUE, p.map { it.analisi.squadra.getValue(Fondamentale.RICEZIONE).positivita }),
                        SerieLinee("Attacco punto", Tono.LORO, p.map { it.analisi.squadra.getValue(Fondamentale.ATTACCO).perfetta }),
                    ),
                ),
            )
        } else {
            emptyList()
        },
        tabella = Tabella(
            intestazioni = listOf("Data", "Avversario", "Set", "SO", "BP", "Ric+", "Att eff", "Batt eff"),
            larghezze = listOf(34, 92, 30, 32, 32, 32, 38, 38),
            aSinistra = setOf(0, 1),
            righe = p.map { x ->
                val sq = x.analisi.squadra
                listOf(
                    x.data, x.avversario, x.risultato,
                    x.analisi.sideOut.quota.percento(), x.analisi.breakPoint.quota.percento(),
                    sq.getValue(Fondamentale.RICEZIONE).positivita.percento(),
                    sq.getValue(Fondamentale.ATTACCO).efficienzaAttacco.percento(),
                    sq.getValue(Fondamentale.BATTUTA).efficienzaBattuta.percento(),
                )
            },
        ),
        nota = "SO side-out · BP break-point · Ric+ ricezione positiva (# e +) · Att eff (# − = − /) / tot · " +
            "Batt eff (# + + − =) / tot. Nel grafico \"Attacco punto\" è la quota di attacchi vincenti.",
    )

    val setVinti = p.sumOf { it.setVinti }
    val setPersi = p.sumOf { it.setPersi }
    val sezioni = buildList {
        add(andamento)
        addAll(sezioniAnalisi(a, d.rosa))
        d.giocatore?.let { add(andamentoGiocatore(it, p)) }
    }
    return Report(
        titolo = d.titolo,
        dettagli = listOf(
            if (p.size == 1) "1 partita" else "${p.size} partite",
            d.filtro,
        ).filter { it.isNotBlank() }.joinToString(" · "),
        esito = "vinte–perse",
        setNoi = vinte,
        setLoro = perse,
        parziali = listOf("Set $setVinti–$setPersi") +
            (p.size - concluse.size).let { if (it > 0) listOf("$it in corso") else emptyList() },
        sezioni = sezioni,
        nomeFile = "Statistiche " + d.titolo.senzaSimboli() + (if (d.filtro.isBlank()) "" else " " + d.filtro.senzaSimboli()),
    )
}

/** I numeri di un giocatore in ogni partita in cui è stato in campo. */
private fun andamentoGiocatore(g: ConvocatoInCampo, partite: List<PartitaDellaStagione>): Sezione {
    val sue = partite.mapNotNull { p -> p.analisi.giocatori.firstOrNull { it.giocatoreId == g.giocatoreId }?.let { p to it } }
        .filter { (_, s) -> s.setGiocati > 0 || s.fondamentali.isNotEmpty() }
    fun StatGiocatore.quota(f: Fondamentale, q: (io.github.feeeedebu.cambiopalla.data.Conteggio) -> Double?) = q(di(f))
    return Sezione(
        titolo = "Andamento di ${g.nomeCompleto}",
        grafici = if (sue.size >= 2) {
            listOf(
                Grafico.Linee(
                    etichette = sue.map { it.first.data },
                    serie = listOf(
                        SerieLinee("Ricezione positiva", Tono.NOI, sue.map { it.second.quota(Fondamentale.RICEZIONE) { c -> c.positivita } }),
                        SerieLinee("Attacco punto", Tono.LORO, sue.map { it.second.quota(Fondamentale.ATTACCO) { c -> c.perfetta } }),
                        SerieLinee("Battuta positiva", Tono.GIALLO, sue.map { it.second.quota(Fondamentale.BATTUTA) { c -> c.positivita } }),
                    ),
                ),
            )
        } else {
            emptyList()
        },
        tabella = Tabella(
            intestazioni = listOf("Data", "Avversario", "Set", "Pti", "Err", "Batt eff", "Ric+", "Att eff"),
            larghezze = listOf(34, 92, 24, 24, 24, 38, 32, 38),
            aSinistra = setOf(0, 1),
            righe = sue.map { (p, s) ->
                val b = s.di(Fondamentale.BATTUTA)
                val r = s.di(Fondamentale.RICEZIONE)
                val at = s.di(Fondamentale.ATTACCO)
                listOf(
                    p.data, p.avversario, "${s.setGiocati}", "${s.punti}", "${s.errori}",
                    if (b.totale > 0) b.efficienzaBattuta.percento() else "",
                    if (r.totale > 0) r.positivita.percento() else "",
                    if (at.totale > 0) at.efficienzaAttacco.percento() else "",
                )
            },
        ),
        nota = if (sue.isEmpty()) "Nessuna partita in campo tra quelle scelte." else null,
    )
}

/** Due partite una accanto all'altra: gli stessi indicatori, per vedere cosa è cambiato. */
fun componiConfronto(a: PartitaDellaStagione, b: PartitaDellaStagione): Report {
    val righe = listOf(
        "Risultato" to { p: PartitaDellaStagione -> p.risultato },
        "Punti fatti–persi" to { p -> p.analisi.scambi.count { it.vinto }.let { v -> "$v–${p.analisi.scambi.size - v}" } },
        "Side-out" to { p -> p.analisi.sideOut.testo() },
        "Break-point" to { p -> p.analisi.breakPoint.testo() },
        "Ricezione positiva" to { p -> p.analisi.squadra.getValue(Fondamentale.RICEZIONE).positivita.percento() },
        "Ricezione perfetta" to { p -> p.analisi.squadra.getValue(Fondamentale.RICEZIONE).perfetta.percento() },
        "Attacco: efficienza" to { p -> p.analisi.squadra.getValue(Fondamentale.ATTACCO).efficienzaAttacco.percento() },
        "Attacco: punti" to { p -> p.analisi.squadra.getValue(Fondamentale.ATTACCO).let { c -> "${c[Valutazione.PERFETTA]}/${c.totale}" } },
        "Battuta: efficienza" to { p -> p.analisi.squadra.getValue(Fondamentale.BATTUTA).efficienzaBattuta.percento() },
        "Ace" to { p -> "${p.analisi.squadra.getValue(Fondamentale.BATTUTA)[Valutazione.PERFETTA]}" },
        "Errori in battuta" to { p -> "${p.analisi.squadra.getValue(Fondamentale.BATTUTA)[Valutazione.ERRORE]}" },
        "Muri punto" to { p -> "${p.analisi.squadra.getValue(Fondamentale.MURO)[Valutazione.PERFETTA]}" },
        "Punti regalati" to { p -> "${numeriTimeout(p.analisi).regalati}" },
        "Errori loro" to { p -> "${numeriTimeout(p.analisi).erroriLoro}" },
        "Rotazione critica" to { p -> numeriTimeout(p.analisi).critica?.let { r -> "${r.rotazione} (${if (r.saldo > 0) "+" else ""}${r.saldo})" } ?: "–" },
    )
    val confronto = Sezione(
        titolo = "Confronto",
        tabella = Tabella(
            intestazioni = listOf("", a.nome, b.nome),
            larghezze = listOf(100, 90, 90),
            righe = righe.map { (voce, valore) -> listOf(voce, valore(a), valore(b)) },
        ),
        nota = "Side-out e break-point con gli scambi vinti sul totale. Punti regalati: punti loro su un nostro errore.",
    )
    val rotazioni = listOf(a, b).map { p ->
        Sezione(titolo = "Rotazioni: ${p.nome}", grafici = listOf(Grafico.Rotazioni(p.analisi.perRotazione)))
    }
    return Report(
        titolo = "Confronto tra due partite",
        dettagli = "${a.nome} · ${b.nome}",
        esito = "partite a confronto",
        grande = "2",
        setNoi = a.setVinti,
        setLoro = a.setPersi,
        parziali = listOf("${a.nome}  ${a.risultato}", "${b.nome}  ${b.risultato}"),
        sezioni = listOf(confronto) + rotazioni,
        nomeFile = "Confronto " + a.nome.senzaSimboli() + " " + b.nome.senzaSimboli(),
    )
}
