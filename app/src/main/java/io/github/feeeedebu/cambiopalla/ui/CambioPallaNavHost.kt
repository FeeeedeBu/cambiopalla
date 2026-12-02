package io.github.feeeedebu.cambiopalla.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.feeeedebu.cambiopalla.ui.home.HomeScreen
import io.github.feeeedebu.cambiopalla.ui.rosa.GiocatoreScreen
import io.github.feeeedebu.cambiopalla.ui.rosa.RosaScreen
import io.github.feeeedebu.cambiopalla.ui.stagioni.StagioniScreen

private object Rotte {
    const val HOME = "home"
    const val STAGIONI = "stagioni"
    const val ROSA = "rosa/{stagioneId}"
    const val GIOCATORE = "giocatore/{stagioneId}/{giocatoreId}"

    fun rosa(stagioneId: Long) = "rosa/$stagioneId"

    /** giocatoreId = 0 per un giocatore nuovo. */
    fun giocatore(stagioneId: Long, giocatoreId: Long) = "giocatore/$stagioneId/$giocatoreId"
}

@Composable
fun CambioPallaNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Rotte.HOME) {
        composable(Rotte.HOME) {
            HomeScreen(
                onApriStagioni = { nav.navigate(Rotte.STAGIONI) },
                onApriRosa = { nav.navigate(Rotte.rosa(it)) },
            )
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
    }
}
