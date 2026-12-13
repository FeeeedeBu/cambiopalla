package io.github.feeeedebu.cambiopalla

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.feeeedebu.cambiopalla.ui.CambioPallaNavHost
import io.github.feeeedebu.cambiopalla.ui.comuni.impostazioni
import io.github.feeeedebu.cambiopalla.ui.theme.CambioPallaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val tema by impostazioni().tema.collectAsStateWithLifecycle()
            CambioPallaTheme(tema) {
                CambioPallaNavHost()
            }
        }
    }
}
