package io.github.feeeedebu.cambiopalla.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class Fondamentale(val etichetta: String, val breve: String) {
    BATTUTA("Battuta", "Batt"),
    RICEZIONE("Ricezione", "Ric"),
    ATTACCO("Attacco", "Att"),
    MURO("Muro", "Muro"),
    DIFESA("Difesa", "Dif"),
    ALZATA("Alzata", "Alz"),
    ;

    /** Significato del simbolo per questo fondamentale; null se il simbolo non si usa. */
    fun descrizione(v: Valutazione): String? = DESCRIZIONI.getValue(this)[v]

    fun valutazioni(): List<Valutazione> = Valutazione.entries.filter { descrizione(it) != null }

    private companion object {
        val DESCRIZIONI: Map<Fondamentale, Map<Valutazione, String>> = mapOf(
            BATTUTA to mapOf(
                Valutazione.PERFETTA to "Ace",
                Valutazione.POSITIVA to "Ricez. loro scarsa",
                Valutazione.NEGATIVA to "Ricez. loro buona",
                Valutazione.SCARSA to "Free ball",
                Valutazione.ERRORE to "Errore",
            ),
            RICEZIONE to mapOf(
                Valutazione.PERFETTA to "Perfetta",
                Valutazione.POSITIVA to "Buona",
                Valutazione.SUFFICIENTE to "No primo tempo",
                Valutazione.NEGATIVA to "Palla alta",
                Valutazione.SCARSA to "Rimandata di là",
                Valutazione.ERRORE to "Errore",
            ),
            ATTACCO to mapOf(
                Valutazione.PERFETTA to "Punto",
                Valutazione.POSITIVA to "Loro in difficoltà",
                // Coperto da noi dopo il muro, o rigiocato di là come palla facile: lo scambio continua.
                Valutazione.SUFFICIENTE to "Rigiocato",
                Valutazione.NEGATIVA to "Difeso",
                Valutazione.SCARSA to "Murato",
                Valutazione.ERRORE to "Errore",
            ),
            MURO to mapOf(
                Valutazione.PERFETTA to "Punto",
                Valutazione.POSITIVA to "Ripreso da noi",
                Valutazione.NEGATIVA to "Ripreso da loro",
                Valutazione.SCARSA to "Invasione",
                Valutazione.ERRORE to "Mani-out",
            ),
            DIFESA to mapOf(
                Valutazione.PERFETTA to "Perfetta",
                Valutazione.POSITIVA to "Buona",
                Valutazione.NEGATIVA to "Scarsa",
                Valutazione.SCARSA to "Rimandata di là",
                Valutazione.ERRORE to "Errore",
            ),
            ALZATA to mapOf(
                Valutazione.PERFETTA to "Perfetta",
                Valutazione.POSITIVA to "Buona",
                Valutazione.NEGATIVA to "Scarsa",
                Valutazione.ERRORE to "Errore",
            ),
        )
    }
}

/**
 * Come è nato un punto segnato senza un'azione di un nostro giocatore (i pulsanti Punto noi e Punto loro).
 * [nostro] dice a chi va il punto. Facoltativo: se non si indica, il punto resta "non indicato".
 */
enum class CausaPunto(val etichetta: String, val nostro: Boolean) {
    ERRORE_BATTUTA_LORO("Errore in battuta", true),
    ERRORE_ATTACCO_LORO("Errore in attacco", true),
    FALLO_LORO("Fallo loro", true),
    ATTACCO_LORO("Attacco", false),
    ACE_LORO("Ace", false),
    MURO_LORO("Muro", false),
    FALLO_NOSTRO("Fallo nostro", false),
    ;

    companion object {
        /**
         * Le cause possibili per un punto di [squadra], dato com'era lo scambio: l'ace e l'errore in battuta
         * solo se lo scambio era appena cominciato con la battuta giusta, niente muro loro subito dopo la nostra battuta.
         */
        fun possibili(squadra: Squadra, battiamoNoi: Boolean, scambioVuoto: Boolean): List<CausaPunto> = when (squadra) {
            Squadra.NOI -> listOfNotNull(
                ERRORE_BATTUTA_LORO.takeIf { !battiamoNoi && scambioVuoto },
                ERRORE_ATTACCO_LORO,
                FALLO_LORO,
            )
            Squadra.LORO -> listOfNotNull(
                ATTACCO_LORO,
                ACE_LORO.takeIf { !battiamoNoi && scambioVuoto },
                MURO_LORO.takeIf { !(battiamoNoi && scambioVuoto) },
                FALLO_NOSTRO,
            )
        }
    }
}

/** Scala a 6 simboli dello scouting di pallavolo. */
enum class Valutazione(val simbolo: String) {
    PERFETTA("#"),
    POSITIVA("+"),
    SUFFICIENTE("!"),
    NEGATIVA("-"),
    SCARSA("/"),
    ERRORE("="),
}

enum class TipoEvento {
    /** Tocco di un nostro giocatore: fondamentale + valutazione. */
    AZIONE,

    /** Punto nostro senza un'azione registrata (es. errore in battuta avversario). */
    PUNTO_NOSTRO,

    /** Punto avversario senza un nostro errore registrato. */
    PUNTO_AVVERSARIO,

    /** Esce [Evento.giocatoreId], entra [Evento.entraId]. */
    SOSTITUZIONE,
    TIMEOUT,

    /**
     * Correzione a mano: porta il punteggio a [Evento.puntiNoi]–[Evento.puntiLoro], dà il servizio
     * a chi indica [Evento.nostro] (true = battiamo noi) e ruota di [Evento.rotazioni] posizioni.
     */
    CORREZIONE,

    /**
     * Scelta sul libero, valida dal momento in cui si registra: [Evento.giocatoreId] è il libero che gioca,
     * [Evento.nostro] true se entra da solo al posto del centrale in seconda linea, false se non entra.
     * Nel database il tipo è salvato come testo: aggiungerlo non cambia lo schema.
     */
    LIBERO,
}

/**
 * Un set giocato con lo scouting. La formazione è quella di partenza:
 * il punteggio e le posizioni durante il set si ricalcolano dagli eventi.
 */
@Entity(
    tableName = "set_partita",
    foreignKeys = [
        ForeignKey(entity = Partita::class, parentColumns = ["id"], childColumns = ["partitaId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["partitaId", "numero"], unique = true)],
)
data class SetPartita(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partitaId: Long,
    val numero: Int,
    /** true se il primo servizio del set è nostro. */
    val battiamoNoi: Boolean,
    /** Giocatori nelle zone 1–6 a inizio set (zona 1 = chi batte). */
    val z1: Long,
    val z2: Long,
    val z3: Long,
    val z4: Long,
    val z5: Long,
    val z6: Long,
    val libero1: Long? = null,
    val libero2: Long? = null,
    /** Zona (1–6) del palleggiatore avversario a inizio set; null se non si sa. Dalla versione 3 del database. */
    val palleggioLoro: Int? = null,
    val concluso: Boolean = false,
    /** Punteggio finale, scritto alla chiusura del set per mostrare i risultati senza ricalcolare. */
    val puntiNoi: Int = 0,
    val puntiLoro: Int = 0,
) {
    val formazione: List<Long> get() = listOf(z1, z2, z3, z4, z5, z6)
    val liberi: List<Long> get() = listOfNotNull(libero1, libero2)
}

@Entity(
    tableName = "evento",
    foreignKeys = [
        ForeignKey(entity = SetPartita::class, parentColumns = ["id"], childColumns = ["setId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("setId"), Index("giocatoreId")],
)
data class Evento(
    /** Crescente: l'ordine degli eventi nel set. */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val setId: Long,
    val tipo: TipoEvento,
    val ora: Long = System.currentTimeMillis(),
    val giocatoreId: Long? = null,
    val fondamentale: Fondamentale? = null,
    val valutazione: Valutazione? = null,
    /** Per le sostituzioni: chi entra. */
    val entraId: Long? = null,
    /** Per i timeout: true se chiamato da noi. Per le correzioni: true se dopo battiamo noi. */
    val nostro: Boolean? = null,
    /** Per le correzioni: il punteggio giusto. */
    val puntiNoi: Int? = null,
    val puntiLoro: Int? = null,
    /** Per le correzioni: posizioni da ruotare, positive come dopo un cambio palla, negative all'indietro. */
    val rotazioni: Int? = null,
    /** Per i punti senza azione: come è nato il punto, se indicato. Dalla versione 3 del database. */
    val causa: CausaPunto? = null,
)

/** Un convocato con i dati che servono in campo. */
data class ConvocatoInCampo(
    val giocatoreId: Long,
    val numero: Int,
    val libero: Boolean,
    val cognome: String,
    val nome: String,
    val ruolo: Ruolo,
)

@Dao
abstract class ScoutingDao {

    @Query(
        """
        SELECT c.giocatoreId, c.numero, c.libero, g.cognome, g.nome, g.ruolo
        FROM convocazione c JOIN giocatore g ON g.id = c.giocatoreId
        WHERE c.partitaId = :partitaId
        ORDER BY c.numero
        """,
    )
    abstract fun convocati(partitaId: Long): Flow<List<ConvocatoInCampo>>

    @Query("SELECT * FROM set_partita WHERE partitaId = :partitaId ORDER BY numero")
    abstract fun set(partitaId: Long): Flow<List<SetPartita>>

    @Insert
    abstract suspend fun inserisciSet(s: SetPartita): Long

    @Update
    abstract suspend fun aggiornaSet(s: SetPartita)

    @Query("SELECT * FROM evento WHERE setId = :setId ORDER BY id")
    abstract fun eventi(setId: Long): Flow<List<Evento>>

    @Insert
    abstract suspend fun inserisciEvento(e: Evento): Long

    @Update
    abstract suspend fun aggiornaEvento(e: Evento)

    @Query("SELECT * FROM set_partita WHERE id = :id")
    abstract fun setPartita(id: Long): Flow<SetPartita?>

    @Query("SELECT * FROM evento WHERE setId = :setId ORDER BY id DESC LIMIT 1")
    abstract suspend fun ultimoEvento(setId: Long): Evento?

    @Delete
    abstract suspend fun eliminaEvento(e: Evento)

    @Query("UPDATE partita SET stato = :stato WHERE id = :partitaId")
    abstract suspend fun impostaStato(partitaId: Long, stato: StatoPartita)

    /** true se il giocatore compare in qualche set o evento: allora non si può cancellare. */
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM evento WHERE giocatoreId = :id OR entraId = :id)
            OR EXISTS(SELECT 1 FROM set_partita WHERE :id IN (z1, z2, z3, z4, z5, z6, libero1, libero2))
        """,
    )
    abstract suspend fun giocatoreUsato(id: Long): Boolean
}
