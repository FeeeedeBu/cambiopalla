package io.github.feeeedebu.cambiopalla.ui.report

import io.github.feeeedebu.cambiopalla.data.AnalisiPartita
import io.github.feeeedebu.cambiopalla.data.AttaccoAnalizzato
import io.github.feeeedebu.cambiopalla.data.FaseAttacco
import io.github.feeeedebu.cambiopalla.data.Ruolo
import io.github.feeeedebu.cambiopalla.data.conteggio
import io.github.feeeedebu.cambiopalla.data.CausaPunto
import io.github.feeeedebu.cambiopalla.data.AndamentoSet
import io.github.feeeedebu.cambiopalla.data.ConvocatoInCampo
import io.github.feeeedebu.cambiopalla.data.Fondamentale
import io.github.feeeedebu.cambiopalla.data.Rapporto
import io.github.feeeedebu.cambiopalla.data.Scambio
import io.github.feeeedebu.cambiopalla.data.SetPartita
import io.github.feeeedebu.cambiopalla.data.Squadra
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

/** I colori dei grafici, per significato: chi li disegna sceglie le tinte (chiare, scure, PDF). */
enum class Tono { NOI, NOI_TENUE, GIALLO, NEUTRO, LORO_TENUE, LORO }

/** Un pezzo di barra: quanti, di che colore e come si chiama in legenda. */
data class Parte(val valore: Int, val tono: Tono, val nome: String)

data class Barra(val etichetta: String, val parti: List<Parte>, val destra: String)

sealed interface Grafico {
    /** Il set punto per punto: lo scarto tra le squadre, con le serie più lunghe evidenziate. */
    data class Andamento(val andamento: AndamentoSet, val titolo: String, val didascalia: List<Pair<Tono, String>>) : Grafico

    /**
     * Barre orizzontali divise in parti. Con [legenda] c'è una legenda sola in alto; senza, ogni barra
     * ha sotto la sua con i valori. [normalizzate]: ogni barra è al 100%, altrimenti le lunghezze si confrontano.
     */
    data class Barre(val barre: List<Barra>, val legenda: List<Pair<String, Tono>>?, val normalizzate: Boolean) : Grafico

    /** Side-out e break-point di ogni rotazione, in percentuale. */
    data class Rotazioni(val righe: List<Triple<String, Rapporto, Rapporto>>) : Grafico

    /** Percentuali da 0 a 100% una dopo l'altra (per esempio partita dopo partita): una linea per serie. */
    data class Linee(val etichette: List<String>, val serie: List<SerieLinee>) : Grafico
}

/** Una linea del grafico: un valore per etichetta, null dove non c'è niente da contare. */
data class SerieLinee(val nome: String, val tono: Tono, val valori: List<Double?>)

/** Un numero chiave della partita, mostrato in grande. */
data class Indicatore(val etichetta: String, val valore: String, val dettaglio: String)

data class Sezione(
    val titolo: String,
    val indicatori: List<Indicatore> = emptyList(),
    val grafici: List<Grafico> = emptyList(),
    val tabella: Tabella? = null,
    val nota: String? = null,
)

data class Report(
    val titolo: String,
    val dettagli: String,
    /** "Vittoria", "Sconfitta", "Pareggio" o "In corso". */
    val esito: String,
    val setNoi: Int,
    val setLoro: Int,
    /** Il numero grande accanto all'esito; di solito i set (o le partite) vinti e persi. */
    val grande: String = "$setNoi–$setLoro",
    /** Le pastiglie sotto il risultato, già con il testo da mostrare ("Set 1  25–21"). */
    val parziali: List<String>,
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

/** "Rossi Giorgio": il cognome da solo non basta quando in squadra ci sono omonimi. */
internal val ConvocatoInCampo.nomeCompleto: String
    get() = listOf(cognome, nome).filter { it.isNotBlank() }.joinToString(" ")

internal fun Rapporto.testo() = if (totale == 0) "–" else "${quota.percento()} ($vinti/$totale)"

private fun punteggio(noi: Int, loro: Int) = "$noi–$loro"

private fun andamento(a: AndamentoSet, set: SetPartita?): Grafico.Andamento {
    val ultimo = a.punteggi.last()
    val titolo = "Set ${a.numeroSet} · " +
        if (set?.concluso == true) punteggio(set.puntiNoi, set.puntiLoro) else "${punteggio(ultimo.noi, ultimo.loro)} in corso"
    val didascalia = listOf(Squadra.NOI to "Noi", Squadra.LORO to "Loro").mapNotNull { (chi, nome) ->
        val serie = a.serieMigliore(chi)?.takeIf { it.punti >= 2 } ?: return@mapNotNull null
        val da = a.punteggi[serie.inizio]
        val fino = a.punteggi[serie.fine]
        (if (chi == Squadra.NOI) Tono.NOI else Tono.LORO) to
            "$nome: ${serie.punti} punti di fila, da ${punteggio(da.noi, da.loro)} a ${punteggio(fino.noi, fino.loro)}"
    }
    return Grafico.Andamento(a, titolo, didascalia.ifEmpty { listOf(Tono.NEUTRO to "Nessuna serie di almeno 2 punti") })
}

/** Da dove arrivano i punti: i nostri per fondamentale, i loro per nostro errore o loro merito. */
private fun originePunti(scambi: List<Scambio>): Grafico.Barre {
    val vinti = scambi.filter { it.vinto }
    val persi = scambi.filter { !it.vinto }
    fun List<Scambio>.di(f: Fondamentale?) = count { it.causa == f }
    val noi = listOf(
        Parte(vinti.di(Fondamentale.ATTACCO), Tono.NOI, "Attacco"),
        Parte(vinti.di(Fondamentale.MURO), Tono.NOI_TENUE, "Muro"),
        Parte(vinti.di(Fondamentale.BATTUTA), Tono.GIALLO, "Ace"),
        Parte(vinti.di(null), Tono.NEUTRO, "Errori loro"),
    )
    val loro = listOf(
        Parte(persi.count { !it.nostroErrore }, Tono.LORO, "Merito loro"),
        Parte(persi.di(Fondamentale.ATTACCO), Tono.LORO_TENUE, "Errori in attacco"),
        Parte(persi.di(Fondamentale.BATTUTA), Tono.GIALLO, "Errori in battuta"),
        Parte(persi.di(Fondamentale.RICEZIONE), Tono.NOI_TENUE, "Errori in ricezione"),
        Parte(persi.count { it.nostroErrore && it.causa !in setOf(Fondamentale.ATTACCO, Fondamentale.BATTUTA, Fondamentale.RICEZIONE) },
            Tono.NEUTRO, "Altri errori nostri"),
    )
    return Grafico.Barre(
        barre = listOf(
            Barra("Punti noi", noi.filter { it.valore > 0 }, "${vinti.size}"),
            Barra("Punti loro", loro.filter { it.valore > 0 }, "${persi.size}"),
        ),
        legenda = null,
        normalizzate = false,
    )
}

private val TONI_VALUTAZIONI = listOf(
    Valutazione.PERFETTA to Tono.NOI,
    Valutazione.POSITIVA to Tono.NOI_TENUE,
    Valutazione.SUFFICIENTE to Tono.GIALLO,
    Valutazione.NEGATIVA to Tono.NEUTRO,
    Valutazione.SCARSA to Tono.LORO_TENUE,
    Valutazione.ERRORE to Tono.LORO,
)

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

    val andamenti = Sezione(
        titolo = "Andamento dei set",
        grafici = a.andamenti.map { an -> andamento(an, d.set.firstOrNull { it.numero == an.numeroSet }) },
        nota = "Sopra la linea siamo avanti noi, sotto gli avversari: più è alta o bassa, più è largo lo scarto. " +
            "Le fasce colorate sono la serie di punti di fila più lunga di ogni squadra (da 3 in su); T = timeout.",
    )

    return Report(
        titolo = "Noi – ${d.avversario}",
        dettagli = listOf(d.quando, d.dove, d.competizione).filter { it.isNotBlank() }.joinToString(" · "),
        esito = esito,
        setNoi = vinti,
        setLoro = persi,
        parziali = d.set.map { s ->
            "Set ${s.numero}  " + if (s.concluso) {
                punteggio(s.puntiNoi, s.puntiLoro)
            } else {
                a.andamenti.firstOrNull { it.numeroSet == s.numero }?.punteggi?.last()?.let { punteggio(it.noi, it.loro) + "…" } ?: "…"
            }
        },
        sezioni = listOf(andamenti, parziali) + sezioniAnalisi(a, d.convocati),
        nomeFile = "Report " + d.avversario.senzaSimboli() + " " + d.dataFile,
    )
}

/** Per i nomi dei file: solo lettere, cifre e spazi. */
internal fun String.senzaSimboli() = replace(Regex("[^\\p{L}\\p{N} ]"), "").trim()

/**
 * Le sezioni che si ricavano dall'analisi di una o più partite: squadra, origine dei punti, valutazioni,
 * rotazioni e tabellino dei giocatori. Le usa il report della partita e quello della stagione.
 */
internal fun sezioniAnalisi(a: AnalisiPartita, convocati: List<ConvocatoInCampo>): List<Sezione> {
    val sq = a.squadra
    val vintiScambi = a.scambi.count { it.vinto }
    val persiScambi = a.scambi.size - vintiScambi
    val battuta = sq.getValue(Fondamentale.BATTUTA)
    val ricezione = sq.getValue(Fondamentale.RICEZIONE)
    val attacco = sq.getValue(Fondamentale.ATTACCO)
    val muro = sq.getValue(Fondamentale.MURO)
    val difesa = sq.getValue(Fondamentale.DIFESA)
    val squadra = Sezione(
        titolo = "Squadra",
        indicatori = listOf(
            Indicatore("Side-out", a.sideOut.quota.percento(), "${a.sideOut.vinti}/${a.sideOut.totale} in ricezione"),
            Indicatore("Break-point", a.breakPoint.quota.percento(), "${a.breakPoint.vinti}/${a.breakPoint.totale} al servizio"),
            Indicatore("Ricezione positiva", ricezione.positivita.percento(), "perfetta ${ricezione.perfetta.percento()} su ${ricezione.totale}"),
            Indicatore(
                "Attacco: efficienza",
                attacco.efficienzaAttacco.percento(),
                "${attacco.totale} attacchi: ${attacco[Valutazione.PERFETTA]} punti, " +
                    "${attacco[Valutazione.ERRORE]} errori, ${attacco[Valutazione.SCARSA]} murati",
            ),
            Indicatore(
                "Battuta: efficienza",
                battuta.efficienzaBattuta.percento(),
                "${battuta.totale} battute: ${battuta[Valutazione.PERFETTA]} ace, ${battuta[Valutazione.ERRORE]} errori",
            ),
            Indicatore("Muri punto", "${muro[Valutazione.PERFETTA]}", "difesa positiva ${difesa.positivita.percento()} su ${difesa.totale}"),
        ),
    )

    val punti = Sezione(
        titolo = "Da dove arrivano i punti",
        grafici = listOf(originePunti(a.scambi)),
        nota = "Punti noi $vintiScambi, di cui ${a.puntiNostriGenerici} su errore avversario. " +
            "Punti loro $persiScambi, di cui ${a.scambi.count { it.nostroErrore }} su nostro errore." +
            dettaglioCause(a.scambi),
    )

    val valutazioni = Sezione(
        titolo = "Valutazioni per fondamentale",
        grafici = listOf(
            Grafico.Barre(
                barre = Fondamentale.entries.mapNotNull { f ->
                    val c = sq.getValue(f).takeIf { it.totale > 0 } ?: return@mapNotNull null
                    Barra(
                        f.etichetta,
                        TONI_VALUTAZIONI.filter { (v, _) -> c[v] > 0 }.map { (v, t) -> Parte(c[v], t, v.simbolo) },
                        "${c.totale}",
                    )
                },
                legenda = TONI_VALUTAZIONI.map { (v, t) -> v.simbolo to t },
                normalizzate = true,
            ),
        ),
        nota = "# perfetta · + positiva · ! sufficiente · − negativa · / scarsa · = errore. A destra il totale dei tocchi.",
    )

    val rotazioni = Sezione(
        titolo = "Per rotazione",
        grafici = listOf(Grafico.Rotazioni(a.perRotazione)),
        nota = "P1…P6 indica la zona del palleggiatore.",
    )

    return listOfNotNull(
        squadra, punti, valutazioni, attaccoPerSituazione(a.attacchi), distribuzione(a.attacchi),
        rotazioni, rotazioneLoro(a), tabellino(a, convocati),
    )
}

/** Efficienza d'attacco in cambio palla e in contrattacco, in prima e seconda linea, secondo l'alzata. */
private fun attaccoPerSituazione(attacchi: List<AttaccoAnalizzato>): Sezione? {
    if (attacchi.isEmpty()) return null
    fun indicatore(fase: FaseAttacco): Indicatore {
        val c = attacchi.filter { it.fase == fase }.conteggio()
        return Indicatore(
            "${fase.etichetta}: efficienza",
            c.efficienzaAttacco.percento(),
            "${c.totale} attacchi, punto ${c.perfetta.percento()}",
        )
    }
    val positiva = setOf(Valutazione.PERFETTA, Valutazione.POSITIVA)
    val righe = listOf(
        "Cambio palla" to attacchi.filter { it.fase == FaseAttacco.CAMBIO_PALLA },
        "· su ricezione # +" to attacchi.filter { it.fase == FaseAttacco.CAMBIO_PALLA && it.ricezione in positiva },
        "· su ricezione ! − /" to attacchi.filter { it.fase == FaseAttacco.CAMBIO_PALLA && it.ricezione != null && it.ricezione !in positiva },
        "Contrattacco" to attacchi.filter { it.fase == FaseAttacco.CONTRATTACCO },
        "Prima linea" to attacchi.filter { it.primaLinea == true },
        "Seconda linea" to attacchi.filter { it.primaLinea == false },
        "Su alzata # +" to attacchi.filter { it.alzata in positiva },
        "Su alzata − =" to attacchi.filter { it.alzata != null && it.alzata !in positiva },
    ).filter { it.second.isNotEmpty() }
    return Sezione(
        titolo = "Attacco per situazione",
        indicatori = listOf(indicatore(FaseAttacco.CAMBIO_PALLA), indicatore(FaseAttacco.CONTRATTACCO)),
        tabella = Tabella(
            intestazioni = listOf("", "Tot", "Punto", "Rigioc.", "Err+Mur", "Eff"),
            larghezze = listOf(96, 28, 38, 38, 44, 36),
            righe = righe.map { (nome, lista) ->
                val c = lista.conteggio()
                listOf(
                    nome, "${c.totale}", c.perfetta.percento(), "${c[Valutazione.SUFFICIENTE]}",
                    "${c[Valutazione.ERRORE] + c[Valutazione.SCARSA]}", c.efficienzaAttacco.percento(),
                )
            },
        ),
        nota = "Cambio palla: il primo attacco dopo la nostra ricezione; contrattacco: tutti gli altri. " +
            "Prima o seconda linea secondo la zona in rotazione dell'attaccante. Le righe sull'alzata contano " +
            "solo gli attacchi con l'alzata registrata subito prima. Rigioc. = rigiocato (!): coperto o rimandato facile.",
    )
}

/** A chi va la palla: la quota di attacchi per ruolo, in generale, per ricezione e per rotazione. */
private fun distribuzione(attacchi: List<AttaccoAnalizzato>): Sezione? {
    if (attacchi.isEmpty()) return null
    val gruppi = listOf(
        "Schiacc." to setOf(Ruolo.SCHIACCIATORE),
        "Opposto" to setOf(Ruolo.OPPOSTO),
        "Centrali" to setOf(Ruolo.CENTRALE),
        "Altri" to setOf(Ruolo.PALLEGGIATORE, Ruolo.LIBERO, null),
    ).filter { (_, ruoli) -> attacchi.any { it.ruolo in ruoli } }
    val cambioPalla = attacchi.filter { it.fase == FaseAttacco.CAMBIO_PALLA }
    val righe = listOf(
        "Tutti gli attacchi" to attacchi,
        "Cambio palla" to cambioPalla,
        "Contrattacco" to attacchi.filter { it.fase == FaseAttacco.CONTRATTACCO },
    ) + listOf(
        "Ricezione #" to setOf(Valutazione.PERFETTA),
        "Ricezione +" to setOf(Valutazione.POSITIVA),
        "Ricezione ! −" to setOf(Valutazione.SUFFICIENTE, Valutazione.NEGATIVA),
    ).map { (nome, v) -> nome to cambioPalla.filter { it.ricezione in v } } +
        attacchi.map { it.rotazione }.distinct().sorted().map { rot -> "In $rot" to attacchi.filter { it.rotazione == rot } }
    return Sezione(
        titolo = "Distribuzione dell'alzata",
        tabella = Tabella(
            intestazioni = listOf("", "Att.") + gruppi.map { it.first },
            larghezze = listOf(96, 30) + gruppi.map { 62 },
            righe = righe.filter { it.second.isNotEmpty() }.map { (nome, lista) ->
                listOf(nome, "${lista.size}") + gruppi.map { (_, ruoli) ->
                    val n = lista.count { it.ruolo in ruoli }
                    if (n == 0) "" else "${Math.round(n * 100.0 / lista.size)}% · ${lista.filter { it.ruolo in ruoli }.conteggio().efficienzaAttacco.percento()}"
                }
            },
        ),
        nota = "In ogni riga la quota degli attacchi andati a ciascun ruolo e, dopo il punto, la loro efficienza. " +
            "Le righe sulla ricezione contano solo il cambio palla con la ricezione registrata.",
    )
}

/** Come sono nati i punti segnati senza azione, quando è stato indicato: " Errori loro: 2 in battuta…". */
private fun dettaglioCause(scambi: List<Scambio>): String {
    val generici = scambi.filter { it.causa == null }
    fun parte(titolo: String, nostro: Boolean): String? {
        val questi = generici.filter { it.vinto == nostro }
        if (questi.none { it.causaPunto != null }) return null
        val voci = CausaPunto.entries.filter { it.nostro == nostro }.mapNotNull { c ->
            questi.count { it.causaPunto == c }.takeIf { it > 0 }?.let { "$it ${c.etichetta.lowercase()}" }
        } + questi.count { it.causaPunto == null }.let { n -> if (n > 0) listOf("$n non indicati") else emptyList() }
        return "$titolo: ${voci.joinToString(", ")}."
    }
    return listOfNotNull(parte("Punti noi senza azione", true), parte("Punti loro senza azione", false))
        .joinToString("") { " $it" }
}

/** Side-out e break contro ogni rotazione avversaria e l'incrocio con la nostra; null se non è mai stata indicata. */
private fun rotazioneLoro(a: AnalisiPartita): Sezione? {
    val loro = a.perRotazioneLoro.takeIf { it.isNotEmpty() } ?: return null
    val colonne = (1..6).map { "P$it" }
    val incrocio = a.incrocio
    val (conDato, setTotali) = a.setConRotazioneLoro
    return Sezione(
        titolo = "Rotazione avversaria",
        grafici = listOf(Grafico.Rotazioni(loro)),
        tabella = Tabella(
            intestazioni = listOf("Noi ↓ Loro →") + colonne,
            larghezze = listOf(52) + List(6) { 34 },
            righe = a.perRotazione.map { it.first }.filter { nostra -> colonne.any { incrocio.containsKey(nostra to it) } }.map { nostra ->
                listOf(nostra) + colonne.map { l -> incrocio[nostra to l]?.let { r -> "${r.vinti}/${r.totale}" } ?: "" }
            },
        ),
        nota = "Qui P1…P6 è la zona del palleggiatore avversario; side-out e break sono i nostri. " +
            "Nella tabella gli scambi vinti sul totale, con la nostra rotazione (righe) contro la loro (colonne). " +
            (if (conDato < setTotali) "Indicata in $conDato set su $setTotali." else ""),
    )
}

private fun tabellino(a: AnalisiPartita, convocati: List<ConvocatoInCampo>): Sezione {
    val perId = a.giocatori.associateBy { it.giocatoreId }
    val giocatori = convocati.filter { perId[it.giocatoreId]?.let { s -> s.setGiocati > 0 || s.fondamentali.isNotEmpty() } == true }
    return Sezione(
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
            // Giocatore largo: ci va anche il nome (in squadra ci possono essere padre e figlio, stesse iniziali).
            larghezze = listOf(18, 89, 18, 20, 20, 20, 20, 20, 30, 20, 26, 26, 20, 20, 20, 20, 20, 30, 20, 20, 26),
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
                    if (c.numero > 0) "${c.numero}" else "", c.nomeCompleto, "${s.setGiocati}", n(s.punti), n(s.errori),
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
}
