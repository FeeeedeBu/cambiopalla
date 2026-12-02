package io.github.feeeedebu.cambiopalla.data

import android.content.Context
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
    version = 1,
    exportSchema = true,
)
abstract class CambioPallaDatabase : RoomDatabase() {
    abstract fun stagioni(): StagioneDao
    abstract fun giocatori(): GiocatoreDao
    abstract fun calendario(): CalendarioDao
    abstract fun convocazioni(): ConvocazioniDao
    abstract fun scouting(): ScoutingDao

    companion object {
        fun crea(context: Context): CambioPallaDatabase =
            Room.databaseBuilder(context, CambioPallaDatabase::class.java, "cambiopalla.db").build()
    }
}
