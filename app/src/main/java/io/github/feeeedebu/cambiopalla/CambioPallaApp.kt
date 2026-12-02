package io.github.feeeedebu.cambiopalla

import android.app.Application
import io.github.feeeedebu.cambiopalla.data.CambioPallaDatabase

class CambioPallaApp : Application() {
    val database: CambioPallaDatabase by lazy { CambioPallaDatabase.crea(this) }
}
