package io.github.feeeedebu.cambiopalla.data

/**
 * Come vibra il telefono quando lo scouting ha salvato qualcosa. I ritmi si riconoscono senza guardare lo
 * schermo dal numero e dalla durata dei colpi: la forza cambia troppo da un telefono all'altro.
 */
enum class Vibrazione(
    val etichetta: String,
    /** Millisecondi, alternati: pausa, colpo, pausa, colpo... */
    val tempi: List<Long>,
) {
    /** Azione con lo scambio che continua, cambio, time-out, libero. */
    REGISTRATO("Registrato", listOf(0, 60)),
    PUNTO_NOI("Punto noi", listOf(0, 80, 120, 80)),
    PUNTO_LORO("Punto loro", listOf(0, 400)),
    ANNULLATO("Annullato", listOf(0, 50, 80, 50, 80, 50)),
}

/** La vibrazione per l'evento appena salvato: un ace vibra come "Punto noi", un errore nostro come "Punto loro". */
fun Evento.vibrazione(): Vibrazione = when (punto()) {
    Squadra.NOI -> Vibrazione.PUNTO_NOI
    Squadra.LORO -> Vibrazione.PUNTO_LORO
    null -> Vibrazione.REGISTRATO
}
