package io.github.feeeedebu.cambiopalla.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Una fase come la sta modificando l'utente: id 0 = nuova. */
data class FaseModificata(val id: Long, val nome: String)

class FaseConPartiteException(val fase: String) : Exception("La fase $fase ha partite")

@Dao
abstract class CalendarioDao {

    // --- Competizioni e fasi ---

    @Transaction
    @Query("SELECT * FROM competizione WHERE stagioneId = :stagioneId ORDER BY tipo = 'AMICHEVOLE', id")
    abstract fun competizioni(stagioneId: Long): Flow<List<CompetizioneConFasi>>

    @Transaction
    @Query("SELECT * FROM competizione WHERE id = :id")
    abstract suspend fun competizione(id: Long): CompetizioneConFasi?

    @Insert
    protected abstract suspend fun inserisciCompetizione(c: Competizione): Long

    @Update
    protected abstract suspend fun aggiornaCompetizione(c: Competizione)

    @Delete
    abstract suspend fun eliminaCompetizione(c: Competizione)

    @Insert
    protected abstract suspend fun inserisciFase(f: Fase): Long

    @Update
    protected abstract suspend fun aggiornaFase(f: Fase)

    @Query("DELETE FROM fase WHERE id = :id")
    protected abstract suspend fun eliminaFase(id: Long)

    @Query("SELECT COUNT(*) FROM partita WHERE faseId = :faseId")
    protected abstract suspend fun partiteNellaFase(faseId: Long): Int

    @Query("SELECT * FROM fase WHERE competizioneId = :competizioneId")
    protected abstract suspend fun fasiDi(competizioneId: Long): List<Fase>

    @Query("SELECT COUNT(*) FROM partita p JOIN fase f ON f.id = p.faseId WHERE f.competizioneId = :competizioneId")
    abstract suspend fun partiteNellaCompetizione(competizioneId: Long): Int

    /**
     * Salva la competizione e le sue fasi nell'ordine dato.
     * Le fasi tolte vengono eliminate solo se non hanno partite, altrimenti [FaseConPartiteException].
     */
    @Transaction
    open suspend fun salvaCompetizione(c: Competizione, fasi: List<FaseModificata>): Long {
        val id = if (c.id == 0L) inserisciCompetizione(c) else c.id.also { aggiornaCompetizione(c) }
        val rimaste = fasi.map { it.id }.toSet()
        fasiDi(id).filter { it.id !in rimaste }.forEach { tolta ->
            if (partiteNellaFase(tolta.id) > 0) throw FaseConPartiteException(tolta.nome)
            eliminaFase(tolta.id)
        }
        fasi.forEachIndexed { ordine, f ->
            val fase = Fase(id = f.id, competizioneId = id, nome = f.nome, ordine = ordine)
            if (f.id == 0L) inserisciFase(fase) else aggiornaFase(fase)
        }
        return id
    }

    // --- Avversari ---

    @Query("SELECT * FROM avversario WHERE stagioneId = :stagioneId ORDER BY nome COLLATE NOCASE")
    abstract fun avversari(stagioneId: Long): Flow<List<Avversario>>

    @Query("SELECT * FROM avversario WHERE stagioneId = :stagioneId AND nome = :nome COLLATE NOCASE LIMIT 1")
    protected abstract suspend fun avversarioPerNome(stagioneId: Long, nome: String): Avversario?

    @Insert
    protected abstract suspend fun inserisciAvversario(a: Avversario): Long

    /** L'avversario con questo nome (senza distinguere maiuscole), creato se non esiste. */
    @Transaction
    open suspend fun idAvversario(stagioneId: Long, nome: String): Long =
        avversarioPerNome(stagioneId, nome)?.id ?: inserisciAvversario(Avversario(stagioneId = stagioneId, nome = nome))

    // --- Partite ---

    @Query(
        """
        SELECT p.*, a.nome AS avversario, f.nome AS fase, c.id AS competizioneId, c.nome AS competizione, c.tipo AS tipo,
            (SELECT COUNT(*) FROM convocazione cv WHERE cv.partitaId = p.id) AS convocati,
            (SELECT COUNT(*) FROM set_partita s WHERE s.partitaId = p.id AND s.concluso AND s.puntiNoi > s.puntiLoro) AS setVinti,
            (SELECT COUNT(*) FROM set_partita s WHERE s.partitaId = p.id AND s.concluso AND s.puntiNoi < s.puntiLoro) AS setPersi
        FROM partita p
        JOIN fase f ON f.id = p.faseId
        JOIN competizione c ON c.id = f.competizioneId
        JOIN avversario a ON a.id = p.avversarioId
        WHERE c.stagioneId = :stagioneId
        ORDER BY p.inizio
        """,
    )
    abstract fun calendario(stagioneId: Long): Flow<List<VocePartita>>

    @Query("SELECT * FROM partita WHERE id = :id")
    abstract suspend fun partita(id: Long): Partita?

    @Query("SELECT c.* FROM competizione c JOIN fase f ON f.competizioneId = c.id JOIN partita p ON p.faseId = f.id WHERE p.id = :partitaId")
    abstract suspend fun competizioneDellaPartita(partitaId: Long): Competizione?

    @Query("SELECT competizioneId FROM fase WHERE id = :faseId")
    abstract suspend fun competizioneDellaFase(faseId: Long): Long?

    @Query("SELECT nome FROM avversario WHERE id = :id")
    abstract suspend fun nomeAvversario(id: Long): String?

    @Insert
    abstract suspend fun inserisciPartita(p: Partita): Long

    @Update
    abstract suspend fun aggiornaPartita(p: Partita)

    @Delete
    abstract suspend fun eliminaPartita(p: Partita)
}
