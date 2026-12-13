package io.github.feeeedebu.cambiopalla.data

/** La grafica dell'app, da scegliere nelle impostazioni. Il nome della voce è quello salvato nelle preferenze. */
enum class Tema(val etichetta: String, val descrizione: String) {
    GIOVANILE("Giovanile", "Viola e giallo, forme morbide"),
    CAMPO("Campo", "I giocatori su un campo visto dall'alto"),
    REFERTO("Referto", "Carta e inchiostro, con i punti da sbarrare"),
    ;

    companion object {
        /** Il tema salvato; [GIOVANILE] se non c'è o se non esiste più. */
        fun daNome(nome: String?): Tema = entries.firstOrNull { it.name == nome } ?: GIOVANILE
    }
}
