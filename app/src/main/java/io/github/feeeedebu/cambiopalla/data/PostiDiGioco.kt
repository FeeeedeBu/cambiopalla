package io.github.feeeedebu.cambiopalla.data

/*
 * Posti di gioco: dopo il servizio i giocatori lasciano la zona della rotazione e vanno nel posto del loro ruolo.
 * Lo scout li trova sempre nello stesso punto dello schermo: la banda in 4, il centrale in 3, l'opposto o il
 * palleggiatore in 2, e dietro palleggiatore o opposto in 1, banda in 6, centrale (o libero) in 5.
 */

/** Il "tipo" di giocatore in una linea: in ogni linea della rotazione classica ce n'è uno per tipo. */
private enum class Tipo { BANDA, CENTRO, DIAGONALE }

private val Ruolo.tipo: Tipo
    get() = when (this) {
        Ruolo.SCHIACCIATORE -> Tipo.BANDA
        Ruolo.CENTRALE, Ruolo.LIBERO -> Tipo.CENTRO
        Ruolo.PALLEGGIATORE, Ruolo.OPPOSTO -> Tipo.DIAGONALE
    }

// Indici di inCampo: 0 = zona 1 … 5 = zona 6.
private val PRIMA_LINEA = mapOf(Tipo.BANDA to 3, Tipo.CENTRO to 2, Tipo.DIAGONALE to 1)
private val SECONDA_LINEA = mapOf(Tipo.DIAGONALE to 0, Tipo.BANDA to 5, Tipo.CENTRO to 4)

/**
 * I giocatori in [inCampo] spostati nei posti di gioco, con lo stesso ordine (indice 0 = posto 1 … 5 = posto 6).
 *
 * In P1 in ricezione la prima linea resta com'è: la banda attacca da posto 2 e l'opposto da posto 4.
 * Una linea che non ha esattamente un giocatore per tipo (ruoli mancanti o formazione non classica) resta
 * nelle zone della rotazione: meglio una disposizione vera che una inventata.
 */
fun postiDiGioco(inCampo: List<Long>, ruoli: Map<Long, Ruolo>, inRicezione: Boolean): List<Long> {
    if (inCampo.size != 6) return inCampo
    val posti = inCampo.toMutableList()
    val p1 = inCampo.withIndex().filter { ruoli[it.value] == Ruolo.PALLEGGIATORE }.map { it.index } == listOf(0)
    if (!(inRicezione && p1)) sistema(inCampo, posti, PRIMA_LINEA, ruoli)
    sistema(inCampo, posti, SECONDA_LINEA, ruoli)
    return posti
}

private fun sistema(inCampo: List<Long>, posti: MutableList<Long>, linea: Map<Tipo, Int>, ruoli: Map<Long, Ruolo>) {
    val perTipo = linea.values.map { inCampo[it] }.groupBy { ruoli[it]?.tipo }
    if (Tipo.entries.any { perTipo[it]?.size != 1 }) return
    linea.forEach { (tipo, indice) -> posti[indice] = perTipo.getValue(tipo).single() }
}
