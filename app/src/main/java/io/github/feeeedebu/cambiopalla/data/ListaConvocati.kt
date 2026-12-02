package io.github.feeeedebu.cambiopalla.data

/** Un giocatore nella lista convocati che l'utente sta preparando. */
data class RigaConvocato(
    val giocatore: Giocatore,
    val convocato: Boolean,
    /** Testo del campo numero: può essere vuoto mentre si scrive. */
    val numero: String,
    val libero: Boolean,
) {
    val numeroValido: Int? get() = numero.toIntOrNull()?.takeIf { it in 1..99 }
}

/** Da dove viene la lista proposta all'apertura, per spiegarlo all'utente. */
enum class OrigineLista {
    /** Convocazione già salvata per questa partita. */
    SALVATA,

    /** Stessi convocati della partita più vicina. */
    ALTRA_PARTITA,

    /** Prima convocazione della stagione: tutti i disponibili. */
    ROSA,
}

data class ListaProposta(val righe: List<RigaConvocato>, val origine: OrigineLista)

/**
 * Prepara la lista all'apertura della schermata.
 * Numero e libero vengono, nell'ordine: dalla convocazione salvata, dalla partita più vicina in cui il
 * giocatore è stato convocato, dal numero abituale e dal ruolo.
 *
 * @param passate convocazioni delle altre partite già ordinate con [perVicinanza].
 */
fun proponiLista(
    rosa: List<Giocatore>,
    salvate: List<Convocazione>,
    passate: List<ConvocazionePassata>,
): ListaProposta {
    val salvataPer = salvate.associateBy { it.giocatoreId }
    val ultimaPer = passate.groupBy { it.giocatoreId }.mapValues { it.value.first() }
    val partitaVicina = passate.firstOrNull()?.partitaId
    val origine = when {
        salvate.isNotEmpty() -> OrigineLista.SALVATA
        partitaVicina != null -> OrigineLista.ALTRA_PARTITA
        else -> OrigineLista.ROSA
    }
    val convocatiVicina = passate.filter { it.partitaId == partitaVicina }.map { it.giocatoreId }.toSet()

    val righe = rosa
        // Chi è fuori squadra resta visibile solo se era già stato convocato per questa partita.
        .filter { it.stato != StatoGiocatore.USCITO || it.id in salvataPer }
        .map { g ->
            val salvata = salvataPer[g.id]
            val ultima = ultimaPer[g.id]
            RigaConvocato(
                giocatore = g,
                convocato = when (origine) {
                    OrigineLista.SALVATA -> salvata != null
                    OrigineLista.ALTRA_PARTITA -> g.id in convocatiVicina && g.stato == StatoGiocatore.ATTIVO
                    OrigineLista.ROSA -> g.stato == StatoGiocatore.ATTIVO
                },
                numero = (salvata?.numero ?: ultima?.numero ?: g.numeroAbituale)?.toString().orEmpty(),
                libero = salvata?.libero ?: ultima?.libero ?: (g.ruolo == Ruolo.LIBERO),
            )
        }
        .sortedWith(
            compareBy<RigaConvocato> { it.numeroValido == null }
                .thenBy { it.numeroValido }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.giocatore.cognome },
        )
    return ListaProposta(righe, origine)
}

/** Esito dei controlli sulla lista: [problemi] vuoto = si può salvare. */
data class VerificaLista(
    val convocati: Int,
    val liberi: Int,
    /** Numeri usati da più di un convocato. */
    val numeriDoppi: Set<Int>,
    val problemi: List<String>,
) {
    val ok: Boolean get() = problemi.isEmpty()
}

fun verificaLista(righe: List<RigaConvocato>, maxConvocati: Int, maxLiberi: Int): VerificaLista {
    val scelti = righe.filter { it.convocato }
    val liberi = scelti.count { it.libero }
    val doppi = scelti.mapNotNull { it.numeroValido }.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    val senzaNumero = scelti.count { it.numeroValido == null }
    val problemi = buildList {
        if (senzaNumero == 1) add("Un convocato non ha il numero di maglia")
        if (senzaNumero > 1) add("$senzaNumero convocati non hanno il numero di maglia")
        doppi.sorted().forEach { add("Il numero $it è usato da più giocatori") }
        if (scelti.size > maxConvocati) add("Troppi convocati: ${scelti.size}, il massimo è $maxConvocati")
        if (liberi > maxLiberi) add("Troppi liberi: $liberi, il massimo è $maxLiberi")
    }
    return VerificaLista(scelti.size, liberi, doppi, problemi)
}
