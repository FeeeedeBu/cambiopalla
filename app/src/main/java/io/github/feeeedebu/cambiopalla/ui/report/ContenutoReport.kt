package io.github.feeeedebu.cambiopalla.ui.report

import io.github.feeeedebu.cambiopalla.data.AnalisiPartita
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.Rapporto
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.Valutazione
import io.github.feeeedebu.cambiopalla.data.percento

/*
 * Il report è descritto una volta sola, come titoli, coppie voce/valore e tabelle:
 * la schermata e il PDF lo disegnano ognuno a modo suo, così mostrano sempre gli stessi numeri.
 */

/** Tabella con larghezze relative delle colonne; [gruppi] è una riga d'intestazione sopra le colonne (testo, colonne coperte). */
data class Tabella(
    val intestazioni: List<String>,
    val larghezze: List<Int>,
    val righe: List<List<String>>,
    val gruppi: List<Pair<String, Int>>? = null,
    /** Colonne allineate a sinistra (le altre sono centrate). */
    val aSinistra: Set<Int> = setOf(0),
)

data class Sezione(
    val titolo: String,
    val voci: List<Pair<String, String>> = emptyList(),
    val tabella: Tabella? = null,
    val nota: String? = null,
)

data class Report(
    val titolo: String,
    val dettagli: String,
    val risultato: String,
    val sezioni: List<Sezione>,
    /** Nome del file PDF, senza estensione. */
    val nomeFile: String,
)

data class DatiReport(
    val avversario: String,
    val quando: String,
    val dove: String,
    val competizione: String,
    val set: List<SetPartita>,
    val convocati: List<ConvocatoInCampo>,
    val analisi: AnalisiPartita,
    val dataFile: String,
)

private fun Rapporto.testo() = if (totale == 0) "–" else "${quota.percento()} ($vinti/$totale)"

fun componiReport(d: DatiReport): Report {
    val a = d.analisi
    val chiusi = d.set.filter { it.concluso }
    val vinti = chiusi.count { it.puntiNoi > it.puntiLoro }
    val persi = chiusi.count { it.puntiNoi < it.puntiLoro }
    val inCorso = d.set.any { !it.concluso }
    val esito = when {
        inCorso -> "In corso"
        vinti > persi -> "Vittoria"
        vinti < persi -> "Sconfitta"
        else -> "Pareggio"
    }

    val parziali = Sezione(
        titolo = "Parziali",
        tabella = Tabella(
            intestazioni = listOf("Set", "Punteggio", "Side-out", "Break-point"),
            larghezze = listOf(28, 60, 80, 80),
            righe = d.set.map { s ->
                val scambi = a.perSet(s.numero)
                val so = scambi.filter { !it.battevamoNoi }.fold(Rapporto()) { r, x -> r + x }
                val bp = scambi.filter { it.battevamoNoi }.fold(Rapporto()) { r, x -> r + x }
                val noi = scambi.count { it.vinto }
                val loro = scambi.size - noi
                listOf("${s.numero}", if (s.concluso) "${s.puntiNoi}–${s.puntiLoro}" else "$noi–$loro in corso", so.testo(), bp.testo())
            },
        ),
    )

    val sq = a.squadra
    val vintiScambi = a.scambi.count { it.vinto }
    val persiScambi = a.scambi.size - vintiScambi
    val battuta = sq.getValue(Fondamentale.BATTUTA)
    val ricezione = sq.getValue(Fondamentale.RICEZIONE)
    val attacco = sq.getValue(Fondamentale.ATTACCO)
    val muro = sq.getValue(Fondamentale.MURO)
    val squadra = Sezione(
        titolo = "Squadra",
        voci = listOf(
            "Side-out (punti in ricezione)" to a.sideOut.testo(),
            "Break-point (punti al servizio)" to a.breakPoint.testo(),
            "Ricezione positiva / perfetta" to "${ricezione.positivita.percento()} / ${ricezione.perfetta.percento()} su ${ricezione.totale}",
            "Attacco: efficienza" to "${attacco.efficienzaAttacco.percento()} su ${attacco.totale} (punti ${attacco[Valutazione.PERFETTA]}, " +
                "errori ${attacco[Valutazione.ERRORE]}, murati ${attacco[Valutazione.SCARSA]})",
            "Battuta: efficienza" to "${battuta.efficienzaBattuta.percento()} su ${battuta.totale} (ace ${battuta[Valutazione.PERFETTA]}, " +
                "errori ${battuta[Valutazione.ERRORE]})",
            "Muri punto" to "${muro[Valutazione.PERFETTA]}",
            "Punti nostri" to "$vintiScambi, di cui ${a.puntiNostriGenerici} su errore avversario",
            "Punti loro" to "$persiScambi, di cui ${persiScambi - a.puntiLoroGenerici} su nostro errore",
        ),
    )

    val rotazioni = Sezione(
        titolo = "Per rotazione",
        tabella = Tabella(
            intestazioni = listOf("Rotazione", "Side-out", "Break-point"),
            larghezze = listOf(60, 90, 90),
            righe = a.perRotazione.map { (rot, so, bp) -> listOf(rot, so.testo(), bp.testo()) },
        ),
        nota = "P1…P6 indica la zona del palleggiatore.",
    )

    val perId = a.giocatori.associateBy { it.giocatoreId }
    val giocatori = d.convocati.filter { perId[it.giocatoreId]?.let { s -> s.setGiocati > 0 || s.fondamentali.isNotEmpty() } == true }
    val tabellino = Sezione(
        titolo = "Giocatori",
        tabella = Tabella(
            gruppi = listOf("" to 5, "Battuta" to 4, "Ricezione" to 4, "Attacco" to 5, "Muro" to 1, "Difesa" to 2),
            intestazioni = listOf(
                "N°", "Giocatore", "Set", "Pti", "Err",
                "Tot", "Ace", "Err", "Eff",
                "Tot", "#", "Pos", "Err",
                "Tot", "Pti", "Err", "Mur", "Eff",
                "Pti",
                "Tot", "Pos",
            ),
            larghezze = listOf(18, 74, 18, 20, 20, 20, 20, 20, 26, 20, 26, 26, 20, 20, 20, 20, 20, 26, 20, 20, 26),
            aSinistra = setOf(1),
            righe = giocatori.map { c ->
                val s = perId.getValue(c.giocatoreId)
                val b = s.di(Fondamentale.BATTUTA)
                val r = s.di(Fondamentale.RICEZIONE)
                val at = s.di(Fondamentale.ATTACCO)
                val m = s.di(Fondamentale.MURO)
                val df = s.di(Fondamentale.DIFESA)
                fun n(x: Int) = if (x == 0) "" else "$x"
                listOf(
                    "${c.numero}", c.cognome, "${s.setGiocati}", n(s.punti), n(s.errori),
                    n(b.totale), n(b[Valutazione.PERFETTA]), n(b[Valutazione.ERRORE]), if (b.totale > 0) b.efficienzaBattuta.percento() else "",
                    n(r.totale), if (r.totale > 0) r.perfetta.percento() else "", if (r.totale > 0) r.positivita.percento() else "", n(r[Valutazione.ERRORE]),
                    n(at.totale), n(at[Valutazione.PERFETTA]), n(at[Valutazione.ERRORE]), n(at[Valutazione.SCARSA]),
                    if (at.totale > 0) at.efficienzaAttacco.percento() else "",
                    n(m[Valutazione.PERFETTA]),
                    n(df.totale), if (df.totale > 0) df.positivita.percento() else "",
                )
            },
        ),
        nota = "Eff battuta = (# + + − =) / tot · Eff attacco = (# − = − /) / tot · Pos = (# + +) / tot",
    )

    return Report(
        titolo = "Noi – ${d.avversario}",
        dettagli = listOf(d.quando, d.dove, d.competizione).filter { it.isNotBlank() }.joinToString(" · "),
        risultato = "$esito $vinti–$persi",
        sezioni = listOf(parziali, squadra, rotazioni, tabellino),
        nomeFile = "Report " + d.avversario.replace(Regex("[^\\p{L}\\p{N} ]"), "").trim() + " " + d.dataFile,
    )
}
