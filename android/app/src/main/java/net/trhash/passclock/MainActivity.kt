package net.trhash.passclock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import net.trhash.passclock.ui.PassClockApp
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultViewModel

/**
 * # Uso
 *
 * ¿Por dónde entra Android a la app? Por esta actividad: es la ventana que abre al tocar el icono
 * de PassClock. Aplica el tema y muestra la app con su menú de secciones.
 */
class MainActivity : ComponentActivity() {

    /**
     * La bóveda, guardada en su `ViewModel` y no en la pantalla. Al girar el móvil, Android destruye
     * esta actividad y crea otra, pero `by viewModels()` le entrega a la nueva el mismo `ViewModel`,
     * con la misma bóveda dentro.
     */
    private val vault: VaultViewModel by viewModels()

    /**
     * # Uso
     *
     * ¿Qué hace la actividad al abrirse, o al crearse otra vez tras girar el móvil? Dibuja la app
     * de borde a borde de la pantalla, con el tema de PassClock, y le entrega la bóveda.
     *
     * # Parámetros
     *
     * - [savedInstanceState]: lo que Android guardó de la actividad anterior, si la hubo. La app no
     *   lo lee directamente: lo usa Compose para lo que se guarda con `rememberSaveable`.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PassClockTheme {
                PassClockApp(vaultBridge = vault.bridge)
            }
        }
    }
}
