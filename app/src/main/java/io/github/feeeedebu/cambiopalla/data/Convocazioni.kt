package io.github.feeeedebu.cambiopalla.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

/**
 * Un giocatore convocato per una partita, con il numero di maglia che indossa in quella partita.
 * Le statistiche si legheranno al giocatore, non al numero: le maglie possono cambiare da una gara all'altra.
 */
@Entity(
    tableName = "convocazione",
    primaryKeys = ["partitaId", "giocatoreId"],
    foreignKeys = [
        ForeignKey(entity = Partita::class, parentColumns = ["id"], childColumns = ["partitaId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Giocatore::class, parentColumns = ["id"], childColumns = ["giocatoreId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("giocatoreId"), Index(value = ["partitaId", "numero"], unique = true)],
)
data class Convocazione(
    val partitaId: Long,
    val giocatoreId: Long,
    val numero: Int,
    /** Libero in questa partita: di solito chi ha il ruolo di libero, ma può cambiare. */
    val libero: Boolean,
)

/** Una convocazione di un'altra partita, con la data che serve per capire quale è la più vicina. */
data class ConvocazionePassata(
    val partitaId: Long,
    val giocatoreId: Long,
    val numero: Int,
    val libero: Boolean,
    val inizio: Long,
)

/**
 * Le convocazioni delle altre partite in ordine di vicinanza a quella che inizia a [inizio]:
 * prima le partite precedenti (dalla più recente), poi quelle successive (dalla più vicina).
 * Da qui si prendono i numeri da proporre e la lista dei convocati da ripetere.
 */
fun List<ConvocazionePassata>.perVicinanza(inizio: Long): List<ConvocazionePassata> =
    sortedWith(compareBy<ConvocazionePassata> { it.inizio > inizio }.thenBy { abs(it.inizio - inizio) })

@Dao
abstract class ConvocazioniDao {

    @Query("SELECT COUNT(*) FROM convocazione WHERE partitaId = :partitaId")
    abstract fun quanti(partitaId: Long): Flow<Int>

    @Query("SELECT * FROM convocazione WHERE partitaId = :partitaId")
    abstract suspend fun convocati(partitaId: Long): List<Convocazione>

    @Query(
        """
        SELECT c.partitaId, c.giocatoreId, c.numero, c.libero, p.inizio
        FROM convocazione c
        JOIN partita p ON p.id = c.partitaId
        JOIN giocatore g ON g.id = c.giocatoreId
        WHERE g.stagioneId = :stagioneId AND c.partitaId != :escludiPartitaId
        """,
    )
    abstract suspend fun altrePartite(stagioneId: Long, escludiPartitaId: Long): List<ConvocazionePassata>

    @Query("DELETE FROM convocazione WHERE partitaId = :partitaId")
    protected abstract suspend fun svuota(partitaId: Long)

    @Insert
    protected abstract suspend fun inserisci(c: List<Convocazione>)

    /** Sostituisce in blocco i convocati della partita. */
    @Transaction
    open suspend fun salva(partitaId: Long, convocati: List<Convocazione>) {
        svuota(partitaId)
        inserisci(convocati.map { it.copy(partitaId = partitaId) })
    }
}
