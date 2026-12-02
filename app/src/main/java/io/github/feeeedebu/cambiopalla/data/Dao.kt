package io.github.feeeedebu.cambiopalla.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class StagioneDao {
    @Query("SELECT * FROM stagione ORDER BY creataIl DESC")
    abstract fun tutte(): Flow<List<Stagione>>

    @Query("SELECT * FROM stagione WHERE corrente = 1 LIMIT 1")
    abstract fun corrente(): Flow<Stagione?>

    @Insert
    protected abstract suspend fun inserisci(stagione: Stagione): Long

    @Update
    abstract suspend fun aggiorna(stagione: Stagione)

    @Delete
    protected abstract suspend fun cancella(stagione: Stagione)

    @Query("UPDATE stagione SET corrente = (id = :id)")
    abstract suspend fun impostaCorrente(id: Long)

    @Query("UPDATE stagione SET corrente = (id = (SELECT id FROM stagione ORDER BY creataIl DESC LIMIT 1))")
    protected abstract suspend fun rendiCorrenteLaPiuRecente()

    /** Crea una stagione vuota e la rende corrente. */
    @Transaction
    open suspend fun creaECorrente(nome: String): Long {
        val id = inserisci(Stagione(nome = nome))
        impostaCorrente(id)
        return id
    }

    /** Elimina la stagione con tutta la sua rosa; se era la corrente, passa alla più recente rimasta. */
    @Transaction
    open suspend fun elimina(stagione: Stagione) {
        cancella(stagione)
        if (stagione.corrente) rendiCorrenteLaPiuRecente()
    }
}

@Dao
interface GiocatoreDao {
    /** Rosa ordinata per numero abituale (senza numero in fondo), poi per cognome. */
    @Query(
        """
        SELECT * FROM giocatore WHERE stagioneId = :stagioneId
        ORDER BY numeroAbituale IS NULL, numeroAbituale, cognome COLLATE NOCASE, nome COLLATE NOCASE
        """,
    )
    fun rosa(stagioneId: Long): Flow<List<Giocatore>>

    @Query("SELECT * FROM giocatore WHERE id = :id")
    suspend fun perId(id: Long): Giocatore?

    @Insert
    suspend fun inserisci(giocatore: Giocatore): Long

    @Update
    suspend fun aggiorna(giocatore: Giocatore)

    @Delete
    suspend fun elimina(giocatore: Giocatore)
}
