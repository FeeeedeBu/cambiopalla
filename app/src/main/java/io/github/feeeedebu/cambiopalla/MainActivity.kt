package io.github.feeeedebu.cambiopalla

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.feeeedebu.cambiopalla.ui.CambioPallaNavHost
import io.github.feeeedebu.cambiopalla.ui.theme.CambioPallaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CambioPallaTheme {
                CambioPallaNavHost()
            }
        }
    }
}
