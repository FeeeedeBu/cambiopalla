package io.github.feeeedebu.cambiopalla

import android.app.Application
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Impostazioni
import io.github.feeeedebu.cambiopalla.data.Vibratore

class CambioPallaApp : Application() {
    val database: CambioPallaDatabase by lazy { CambioPallaDatabase.crea(this) }
    val impostazioni: Impostazioni by lazy { Impostazioni(this) }
    val vibratore: Vibratore by lazy { Vibratore(this, impostazioni) }
}
