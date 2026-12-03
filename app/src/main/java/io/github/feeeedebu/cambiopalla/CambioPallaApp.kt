package io.github.feeeedebu.cambiopalla

import android.app.Application
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase
import io.github.feeeedebu.cambiopalla.data.Impostazioni

class CambioPallaApp : Application() {
    val database: CambioPallaDatabase by lazy { CambioPallaDatabase.crea(this) }
    val impostazioni: Impostazioni by lazy { Impostazioni(this) }
}
