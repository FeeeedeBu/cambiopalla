package io.github.feeeedebu.cambiopalla.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Database locale: tutti i dati restano sul telefono.
 * Ogni modifica allo schema richiede di aumentare [version] e scrivere una migrazione:
 * gli amici aggiornano l'app sopra quella installata e non devono perdere i dati.
 */
@Database(
    entities = [
        Stagione::class,
        Giocatore::class,
        Competizione::class,
        Fase::class,
        Avversario::class,
        Partita::class,
        Convocazione::class,
        SetPartita::class,
        Evento::class,
    ],
    version = CambioPallaDatabase.VERSIONE,
    exportSchema = true,
    autoMigrations = [
        // 2: correzioni del punteggio (colonne puntiNoi, puntiLoro, rotazioni in evento).
        AutoMigration(from = 1, to = 2),
        // 3: come è nato il punto (causa in evento) e palleggio avversario a inizio set (palleggioLoro in set_partita).
        AutoMigration(from = 2, to = 3),
    ],
)
abstract class CambioPallaDatabase : RoomDatabase() {
    abstract fun stagioni(): StagioneDao
    abstract fun giocatori(): GiocatoreDao
    abstract fun calendario(): CalendarioDao
    abstract fun convocazioni(): ConvocazioniDao
    abstract fun scouting(): ScoutingDao

    companion object {
        /** Versione dello schema: va aumentata (con una migrazione) a ogni modifica. */
        const val VERSIONE = 3

        fun crea(context: Context): CambioPallaDatabase =
            Room.databaseBuilder(context, CambioPallaDatabase::class.java, NOME_DATABASE).build()
    }
}
