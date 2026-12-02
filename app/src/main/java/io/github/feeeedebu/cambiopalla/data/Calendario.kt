package io.github.feeeedebu.cambiopalla.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class TipoCompetizione(val etichetta: String) {
    CAMPIONATO("Campionato"),
    COPPA("Coppa"),
    TORNEO("Torneo"),
    AMICHEVOLE("Amichevoli"),
}

enum class Formato(val etichetta: String) {
    MEGLIO_DI_5("Al meglio dei 5"),
    MEGLIO_DI_3("Al meglio dei 3"),
    SET_FISSI("Set fissi"),
}

/**
 * Campionato, coppa, torneo o "Amichevoli". Le amichevoli sono una competizione non ufficiale,
 * così i report possono includerle o escluderle con un filtro.
 */
@Entity(
    tableName = "competizione",
    foreignKeys = [
        ForeignKey(entity = Stagione::class, parentColumns = ["id"], childColumns = ["stagioneId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("stagioneId")],
)
data class Competizione(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stagioneId: Long,
    val nome: String,
    val tipo: TipoCompetizione,
    /** false per le amichevoli: escluse dai report ufficiali. */
    val ufficiale: Boolean,
    val formato: Formato,
    /** Usato solo con [Formato.SET_FISSI]. */
    val setFissi: Int = 4,
    val puntiSet: Int = 25,
    val puntiTieBreak: Int = 15,
    /** Limiti del regolamento per la lista dei convocati (di solito 14, con 2 liberi). */
    val maxConvocati: Int = 14,
    val maxLiberi: Int = 2,
) {
    val descrizioneFormato: String
        get() = when (formato) {
            Formato.MEGLIO_DI_5 -> "Al meglio dei 5 set, a $puntiSet (tie-break a $puntiTieBreak)"
            Formato.MEGLIO_DI_3 -> "Al meglio dei 3 set, a $puntiSet (terzo set a $puntiTieBreak)"
            Formato.SET_FISSI -> "$setFissi set fissi a $puntiSet"
        }
}

/** Fase o girone di una competizione (andata, ritorno, girone A, play-off...). */
@Entity(
    tableName = "fase",
    foreignKeys = [
        ForeignKey(entity = Competizione::class, parentColumns = ["id"], childColumns = ["competizioneId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("competizioneId")],
)
data class Fase(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val competizioneId: Long,
    val nome: String,
    val ordine: Int,
)

/** Fasi proposte alla creazione di una competizione. */
fun fasiSuggerite(tipo: TipoCompetizione): List<String> = when (tipo) {
    TipoCompetizione.CAMPIONATO -> listOf("Andata", "Ritorno")
    else -> listOf("Fase unica")
}

/** Archivio avversari della stagione, riusato tra andata e ritorno. */
@Entity(
    tableName = "avversario",
    foreignKeys = [
        ForeignKey(entity = Stagione::class, parentColumns = ["id"], childColumns = ["stagioneId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("stagioneId")],
)
data class Avversario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stagioneId: Long,
    val nome: String,
)

enum class StatoPartita(val etichetta: String) {
    PROGRAMMATA("Da giocare"),
    IN_CORSO("In corso"),
    CONCLUSA("Giocata"),
    RINVIATA("Rinviata"),
}

@Entity(
    tableName = "partita",
    foreignKeys = [
        ForeignKey(entity = Fase::class, parentColumns = ["id"], childColumns = ["faseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Avversario::class, parentColumns = ["id"], childColumns = ["avversarioId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("faseId"), Index("avversarioId"), Index("inizio")],
)
data class Partita(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val faseId: Long,
    val avversarioId: Long,
    /** Data e ora d'inizio, millisecondi epoch. */
    val inizio: Long,
    val inCasa: Boolean,
    val luogo: String = "",
    val giornata: Int? = null,
    val stato: StatoPartita = StatoPartita.PROGRAMMATA,
    val note: String = "",
)

/** Una partita con i nomi che servono per mostrarla in elenco. */
data class VocePartita(
    @Embedded val partita: Partita,
    val avversario: String,
    val fase: String,
    val competizioneId: Long,
    val competizione: String,
    val tipo: TipoCompetizione,
    /** Quanti giocatori sono già stati convocati (0 = convocazioni da fare). */
    val convocati: Int,
    /** Set chiusi con lo scouting, vinti e persi. */
    val setVinti: Int,
    val setPersi: Int,
)

data class CompetizioneConFasi(
    @Embedded val competizione: Competizione,
    @Relation(parentColumn = "id", entityColumn = "competizioneId")
    val fasi: List<Fase>,
) {
    val fasiOrdinate: List<Fase> get() = fasi.sortedBy { it.ordine }
}
