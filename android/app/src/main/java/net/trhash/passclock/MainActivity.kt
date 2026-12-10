package net.trhash.passclock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import net.trhash.passclock.ui.PassClockApp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * Punto de entrada de la app: aplica el tema y muestra la app con su menú de secciones.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PassClockTheme {
                PassClockApp()
            }
        }
    }
}
