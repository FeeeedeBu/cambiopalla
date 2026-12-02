package io.github.feeeedebu.cambiopalla.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File
import java.time.LocalDate

/*
 * Backup completo: è una copia del database SQLite dell'app.
 * Si salva dove si vuole (telefono, Drive...) e si ripristina sostituendo tutti i dati.
 */

const val NOME_DATABASE = "cambiopalla.db"

fun nomeFileBackup(oggi: LocalDate = LocalDate.now()) = "cambiopalla-backup-$oggi.db"

/** Cosa c'è in un file di backup, da mostrare prima di ripristinarlo. */
data class ContenutoBackup(val versione: Int, val stagioni: Int, val giocatori: Int, val partite: Int, val eventi: Int)

sealed interface EsitoVerifica {
    data class Valido(val contenuto: ContenutoBackup) : EsitoVerifica
    data class NonValido(val motivo: String) : EsitoVerifica
}

/** Un backup fatto con una versione più nuova dell'app non si può aprire con questa. */
fun versioneCompatibile(versioneFile: Int, versioneApp: Int): Boolean = versioneFile in 1..versioneApp

/** Scrive tutti i dati in [destinazione], dopo aver riversato nel file principale le scritture in sospeso. */
fun esportaBackup(context: Context, db: CambioPallaDatabase, destinazione: Uri) {
    db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
    val sorgente = context.getDatabasePath(NOME_DATABASE)
    val uscita = context.contentResolver.openOutputStream(destinazione) ?: error("Impossibile scrivere il file")
    uscita.use { out -> sorgente.inputStream().use { it.copyTo(out) } }
}

/** Copia nella cache il file scelto dall'utente e controlla che sia un backup di Cambio Palla leggibile. */
fun preparaRipristino(context: Context, origine: Uri): Pair<File, EsitoVerifica> {
    val copia = File(context.cacheDir, "ripristino.db")
    val ingresso = context.contentResolver.openInputStream(origine) ?: return copia to EsitoVerifica.NonValido("Impossibile leggere il file")
    ingresso.use { inp -> copia.outputStream().use { inp.copyTo(it) } }
    return copia to verificaBackup(copia)
}

fun verificaBackup(file: File): EsitoVerifica = try {
    SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
        fun conta(tabella: String): Int = db.rawQuery("SELECT COUNT(*) FROM $tabella", null).use { c -> c.moveToFirst(); c.getInt(0) }
        val versione = db.version
        when {
            !versioneCompatibile(versione, CambioPallaDatabase.VERSIONE) -> EsitoVerifica.NonValido(
                "Il backup viene da una versione più recente dell'app: aggiorna Cambio Palla e riprova.",
            )
            else -> EsitoVerifica.Valido(
                ContenutoBackup(versione, conta("stagione"), conta("giocatore"), conta("partita"), conta("evento")),
            )
        }
    }
} catch (e: Exception) {
    EsitoVerifica.NonValido("Il file non è un backup di Cambio Palla.")
}

/**
 * Sostituisce il database con il backup. Prima salva una copia dei dati attuali nella memoria dell'app,
 * così un ripristino sbagliato si può ancora recuperare. Dopo va riavviata l'app.
 */
fun ripristina(context: Context, db: CambioPallaDatabase, backup: File) {
    val attuale = context.getDatabasePath(NOME_DATABASE)
    db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
    db.close()
    if (attuale.exists()) attuale.copyTo(File(context.filesDir, "prima-del-ripristino.db"), overwrite = true)
    listOf("", "-wal", "-shm", "-journal").forEach { File(attuale.path + it).delete() }
    backup.copyTo(attuale, overwrite = true)
    backup.delete()
}
