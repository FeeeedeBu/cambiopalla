package io.github.feeeedebu.cambiopalla.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferenze dell'app: restano sul telefono e non vanno nel backup, che contiene solo i dati della squadra. */
class Impostazioni(context: Context) {
    private val prefs = context.getSharedPreferences("impostazioni", Context.MODE_PRIVATE)

    private val _postiDiGioco = MutableStateFlow(prefs.getBoolean(POSTI_DI_GIOCO, false))

    /** Nello scouting live i giocatori stanno nei posti di gioco del loro ruolo invece che nelle zone della rotazione. */
    val postiDiGioco: StateFlow<Boolean> = _postiDiGioco.asStateFlow()

    fun impostaPostiDiGioco(attivo: Boolean) {
        prefs.edit { putBoolean(POSTI_DI_GIOCO, attivo) }
        _postiDiGioco.value = attivo
    }

    private val _tema = MutableStateFlow(Tema.daNome(prefs.getString(TEMA, null)))

    /** La grafica dell'app. */
    val tema: StateFlow<Tema> = _tema.asStateFlow()

    fun impostaTema(tema: Tema) {
        prefs.edit { putString(TEMA, tema.name) }
        _tema.value = tema
    }

    private val _vibrazione = MutableStateFlow(prefs.getBoolean(VIBRAZIONE, true))

    /** Nello scouting live il telefono vibra quando un'azione è stata salvata. */
    val vibrazione: StateFlow<Boolean> = _vibrazione.asStateFlow()

    fun impostaVibrazione(attiva: Boolean) {
        prefs.edit { putBoolean(VIBRAZIONE, attiva) }
        _vibrazione.value = attiva
    }

    /** Il nome della nostra squadra nei calendari importati, per riconoscerla la volta dopo. */
    var nomeSquadra: String
        get() = prefs.getString(NOME_SQUADRA, "").orEmpty()
        set(valore) = prefs.edit { putString(NOME_SQUADRA, valore) }

    private companion object {
        const val POSTI_DI_GIOCO = "posti_di_gioco"
        const val TEMA = "tema"
        const val VIBRAZIONE = "vibrazione"
        const val NOME_SQUADRA = "nome_squadra"
    }
}
