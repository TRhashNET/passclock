package net.trhash.passclock

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import net.trhash.passclock.ui.AccessScreen
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultViewModel

/**
 * # Uso
 *
 * ¿Por dónde entra Android a la app? Por esta actividad: es la ventana que abre al tocar el icono
 * de PassClock. Aplica el tema y muestra la pantalla que toca en cada momento.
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
     * ¿Qué hace la actividad al abrirse, o al crearse otra vez tras girar el móvil?
     *
     * Dibuja de borde a borde de la pantalla, con el tema de PassClock, la pantalla que corresponde
     * al estado de [vault], y conecta cada botón con lo que tiene que hacer. «Salir» cierra la app
     * del todo y la quita de las apps recientes.
     *
     * # Parámetros
     *
     * - [savedInstanceState]: lo que Android guardó de la actividad anterior, si la hubo. La app no
     *   lo lee directamente: lo usa Compose para lo que se guarda con `rememberSaveable`.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // PassClock siempre es oscura, también con el móvil en tema claro. `dark` pinta en claro la
        // hora, la batería y los botones del sistema; sin decirlo, seguirían el tema del móvil y
        // saldrían en negro sobre el fondo oscuro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            PassClockTheme {
                AccessScreen(
                    state = vault.state,
                    onCheckDevice = vault::checkDevice,
                    onCreate = vault::createVault,
                    onOpen = vault::openVault,
                    onExit = ::finishAndRemoveTask,
                )
            }
        }
    }
}
