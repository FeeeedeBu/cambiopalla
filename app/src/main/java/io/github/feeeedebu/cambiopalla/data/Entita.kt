package io.github.feeeedebu.cambiopalla.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Una stagione sportiva. Ogni stagione parte vuota: nessun dato viene ereditato dagli anni precedenti. */
@Entity(tableName = "stagione")
data class Stagione(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    /** La stagione su cui lavora l'app; ce n'è sempre al massimo una. */
    val corrente: Boolean = false,
    val creataIl: Long = System.currentTimeMillis(),
)

enum class Ruolo(val etichetta: String, val sigla: String) {
    PALLEGGIATORE("Palleggiatore", "P"),
    OPPOSTO("Opposto", "O"),
    SCHIACCIATORE("Schiacciatore", "S"),
    CENTRALE("Centrale", "C"),
    LIBERO("Libero", "L"),
}

enum class StatoGiocatore(val etichetta: String) {
    ATTIVO("Disponibile"),
    INFORTUNATO("Infortunio"),
    USCITO("Fuori squadra"),
}

/**
 * Un giocatore della rosa di una stagione.
 * Il numero di maglia vero si decide partita per partita in convocazione:
 * [numeroAbituale] serve solo a precompilarlo.
 */
@Entity(
    tableName = "giocatore",
    foreignKeys = [
        ForeignKey(
            entity = Stagione::class,
            parentColumns = ["id"],
            childColumns = ["stagioneId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("stagioneId")],
)
data class Giocatore(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stagioneId: Long,
    val cognome: String,
    val nome: String,
    val ruolo: Ruolo,
    val numeroAbituale: Int?,
    val stato: StatoGiocatore = StatoGiocatore.ATTIVO,
    val note: String = "",
) {
    val nomeCompleto: String get() = listOf(cognome, nome).filter { it.isNotBlank() }.joinToString(" ")
}

/** Nome proposto per una nuova stagione: da luglio in poi si parte con quella che inizia quest'anno. */
fun nomeStagioneSuggerito(oggi: LocalDate = LocalDate.now()): String {
    val inizio = if (oggi.monthValue >= 7) oggi.year else oggi.year - 1
    val fine = ((inizio + 1) % 100).toString().padStart(2, '0')
    return "$inizio/$fine"
}
