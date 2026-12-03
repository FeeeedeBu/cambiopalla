package io.github.feeeedebu.cambiopalla.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.feeeedebu.cambiopalla.ui.backup.BackupScreen
import io.github.feeeedebu.cambiopalla.ui.calendario.ImportaCalendarioScreen
import io.github.feeeedebu.cambiopalla.ui.calendario.CalendarioScreen
import io.github.feeeedebu.cambiopalla.ui.calendario.CompetizioneScreen
import io.github.feeeedebu.cambiopalla.ui.calendario.CompetizioniScreen
import io.github.feeeedebu.cambiopalla.ui.calendario.PartitaScreen
import io.github.feeeedebu.cambiopalla.ui.convocazioni.ConvocazioniScreen
import io.github.feeeedebu.cambiopalla.ui.home.HomeScreen
import io.github.feeeedebu.cambiopalla.ui.impostazioni.ImpostazioniScreen
import io.github.feeeedebu.cambiopalla.ui.report.ReportScreen
import io.github.feeeedebu.cambiopalla.ui.scouting.AzioniScreen
import io.github.feeeedebu.cambiopalla.ui.scouting.ScoutingScreen
import io.github.feeeedebu.cambiopalla.ui.rosa.GiocatoreScreen
import io.github.feeeedebu.cambiopalla.ui.rosa.RosaScreen
import io.github.feeeedebu.cambiopalla.ui.stagioni.StagioniScreen
import io.github.feeeedebu.cambiopalla.ui.statistiche.StatisticheScreen

private object Rotte {
    const val HOME = "home"
    const val STAGIONI = "stagioni"
    const val BACKUP = "backup"
    const val IMPOSTAZIONI = "impostazioni"
    const val ROSA = "rosa/{stagioneId}"
    const val GIOCATORE = "giocatore/{stagioneId}/{giocatoreId}"
    const val CALENDARIO = "calendario/{stagioneId}"
    const val COMPETIZIONI = "competizioni/{stagioneId}"
    const val COMPETIZIONE = "competizione/{stagioneId}/{competizioneId}"
    const val PARTITA = "partita/{stagioneId}/{partitaId}"
    const val CONVOCAZIONI = "convocazioni/{stagioneId}/{partitaId}"
    const val SCOUTING = "scouting/{stagioneId}/{partitaId}"
    const val REPORT = "report/{partitaId}"
    const val AZIONI = "azioni/{partitaId}/{setId}"
    const val STATISTICHE = "statistiche/{stagioneId}"
    const val IMPORTA_CALENDARIO = "importa-calendario/{stagioneId}"

    fun rosa(stagioneId: Long) = "rosa/$stagioneId"

    /** giocatoreId = 0 per un giocatore nuovo. */
    fun giocatore(stagioneId: Long, giocatoreId: Long) = "giocatore/$stagioneId/$giocatoreId"
    fun calendario(stagioneId: Long) = "calendario/$stagioneId"
    fun competizioni(stagioneId: Long) = "competizioni/$stagioneId"

    /** competizioneId / partitaId = 0 per crearne una nuova. */
    fun competizione(stagioneId: Long, competizioneId: Long) = "competizione/$stagioneId/$competizioneId"
    fun partita(stagioneId: Long, partitaId: Long) = "partita/$stagioneId/$partitaId"
    fun convocazioni(stagioneId: Long, partitaId: Long) = "convocazioni/$stagioneId/$partitaId"
    fun scouting(stagioneId: Long, partitaId: Long) = "scouting/$stagioneId/$partitaId"
    fun report(partitaId: Long) = "report/$partitaId"
    fun azioni(partitaId: Long, setId: Long) = "azioni/$partitaId/$setId"
    fun statistiche(stagioneId: Long) = "statistiche/$stagioneId"
    fun importaCalendario(stagioneId: Long) = "importa-calendario/$stagioneId"

    /**
     * Le schermate che si possono girare in orizzontale, per leggere tabelle e grafici larghi.
     * Tutte le altre restano in verticale: nello scouting live il telefono in panchina si inclina
     * di continuo e lo schermo non deve girarsi a metà scambio.
     */
    val GIREVOLI = setOf(REPORT, STATISTICHE)
}

@Composable
fun CambioPallaNavHost() {
    val nav = rememberNavController()
    val activity = LocalActivity.current
    val voce by nav.currentBackStackEntryAsState()
    val route = voce?.destination?.route
    LaunchedEffect(route) {
        // USER segue il telefono ma rispetta il blocco della rotazione scelto da chi lo usa.
        activity?.requestedOrientation =
            if (route in Rotte.GIREVOLI) ActivityInfo.SCREEN_ORIENTATION_USER else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
    NavHost(navController = nav, startDestination = Rotte.HOME) {
        composable(Rotte.HOME) {
            HomeScreen(
                onApriStagioni = { nav.navigate(Rotte.STAGIONI) },
                onApriBackup = { nav.navigate(Rotte.BACKUP) },
                onApriImpostazioni = { nav.navigate(Rotte.IMPOSTAZIONI) },
                onApriRosa = { nav.navigate(Rotte.rosa(it)) },
                onApriCalendario = { nav.navigate(Rotte.calendario(it)) },
                onApriStatistiche = { nav.navigate(Rotte.statistiche(it)) },
                onScouting = { stagioneId, partitaId -> nav.navigate(Rotte.scouting(stagioneId, partitaId)) },
            )
        }
        composable(Rotte.BACKUP) {
            BackupScreen(onIndietro = { nav.popBackStack() })
        }
        composable(Rotte.IMPOSTAZIONI) {
            ImpostazioniScreen(onIndietro = { nav.popBackStack() })
        }
        composable(Rotte.STAGIONI) {
            StagioniScreen(onIndietro = { nav.popBackStack() })
        }
        composable(
            Rotte.ROSA,
            arguments = listOf(navArgument("stagioneId") { type = NavType.LongType }),
        ) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            RosaScreen(
                stagioneId = stagioneId,
                onIndietro = { nav.popBackStack() },
                onApriGiocatore = { nav.navigate(Rotte.giocatore(stagioneId, it)) },
            )
        }
        composable(
            Rotte.GIOCATORE,
            arguments = listOf(
                navArgument("stagioneId") { type = NavType.LongType },
                navArgument("giocatoreId") { type = NavType.LongType },
            ),
        ) { voce ->
            GiocatoreScreen(
                stagioneId = voce.arguments!!.getLong("stagioneId"),
                giocatoreId = voce.arguments!!.getLong("giocatoreId"),
                onFatto = { nav.popBackStack() },
            )
        }
        composable(Rotte.CALENDARIO, arguments = listOf(argId("stagioneId"))) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            CalendarioScreen(
                stagioneId = stagioneId,
                onIndietro = { nav.popBackStack() },
                onApriCompetizioni = { nav.navigate(Rotte.competizioni(stagioneId)) },
                onNuovaCompetizione = { nav.navigate(Rotte.competizione(stagioneId, 0L)) },
                onApriPartita = { nav.navigate(Rotte.partita(stagioneId, it)) },
                onImporta = { nav.navigate(Rotte.importaCalendario(stagioneId)) },
            )
        }
        composable(Rotte.IMPORTA_CALENDARIO, arguments = listOf(argId("stagioneId"))) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            ImportaCalendarioScreen(
                stagioneId = stagioneId,
                onIndietro = { nav.popBackStack() },
                onNuovaCompetizione = { nav.navigate(Rotte.competizione(stagioneId, 0L)) },
            )
        }
        composable(Rotte.COMPETIZIONI, arguments = listOf(argId("stagioneId"))) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            CompetizioniScreen(
                stagioneId = stagioneId,
                onIndietro = { nav.popBackStack() },
                onApriCompetizione = { nav.navigate(Rotte.competizione(stagioneId, it)) },
            )
        }
        composable(Rotte.COMPETIZIONE, arguments = listOf(argId("stagioneId"), argId("competizioneId"))) { voce ->
            CompetizioneScreen(
                stagioneId = voce.arguments!!.getLong("stagioneId"),
                competizioneId = voce.arguments!!.getLong("competizioneId"),
                onFatto = { nav.popBackStack() },
            )
        }
        composable(Rotte.PARTITA, arguments = listOf(argId("stagioneId"), argId("partitaId"))) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            val partitaId = voce.arguments!!.getLong("partitaId")
            PartitaScreen(
                stagioneId = stagioneId,
                partitaId = partitaId,
                onFatto = { nav.popBackStack() },
                onApriConvocati = { nav.navigate(Rotte.convocazioni(stagioneId, partitaId)) },
                onScouting = { nav.navigate(Rotte.scouting(stagioneId, partitaId)) },
            )
        }
        composable(Rotte.CONVOCAZIONI, arguments = listOf(argId("stagioneId"), argId("partitaId"))) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            ConvocazioniScreen(
                stagioneId = stagioneId,
                partitaId = voce.arguments!!.getLong("partitaId"),
                onFatto = { nav.popBackStack() },
                onApriRosa = { nav.navigate(Rotte.rosa(stagioneId)) },
            )
        }
        composable(Rotte.SCOUTING, arguments = listOf(argId("stagioneId"), argId("partitaId"))) { voce ->
            val stagioneId = voce.arguments!!.getLong("stagioneId")
            val partitaId = voce.arguments!!.getLong("partitaId")
            ScoutingScreen(
                partitaId = partitaId,
                onIndietro = { nav.popBackStack() },
                onApriConvocati = { nav.navigate(Rotte.convocazioni(stagioneId, partitaId)) },
                onApriReport = { nav.navigate(Rotte.report(partitaId)) },
                onApriAzioni = { setId -> nav.navigate(Rotte.azioni(partitaId, setId)) },
            )
        }
        composable(Rotte.AZIONI, arguments = listOf(argId("partitaId"), argId("setId"))) { voce ->
            AzioniScreen(
                partitaId = voce.arguments!!.getLong("partitaId"),
                setId = voce.arguments!!.getLong("setId"),
                onIndietro = { nav.popBackStack() },
            )
        }
        composable(Rotte.STATISTICHE, arguments = listOf(argId("stagioneId"))) { voce ->
            StatisticheScreen(stagioneId = voce.arguments!!.getLong("stagioneId"), onIndietro = { nav.popBackStack() })
        }
        composable(Rotte.REPORT, arguments = listOf(argId("partitaId"))) { voce ->
            ReportScreen(partitaId = voce.arguments!!.getLong("partitaId"), onIndietro = { nav.popBackStack() })
        }
    }
}

private fun argId(nome: String) = navArgument(nome) { type = NavType.LongType }
