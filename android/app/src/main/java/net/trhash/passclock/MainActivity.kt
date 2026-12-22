package net.trhash.passclock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import net.trhash.passclock.ui.PassClockApp
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.MasterPasswordScreen
import net.trhash.passclock.ui.vault.VaultViewModel
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Por dónde entra Android a la app? Por esta actividad: es la ventana que abre al tocar el icono
 * de PassClock. Aplica el tema y muestra la pantalla de la contraseña maestra o, con la bóveda ya
 * abierta, la app con su menú de secciones.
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
     * Dibuja de borde a borde de la pantalla, con el tema de PassClock, de acuerdo con los
     * siguientes pasos:
     *
     * 1. Mientras la bóveda no esté abierta, muestra la pantalla de la contraseña maestra, que la
     *    crea o la abre.
     * 2. Con la bóveda abierta, muestra la app y le entrega la bóveda.
     *
     * Toda la app queda detrás de la contraseña maestra, también el generador: es lo mínimo para
     * probar en el móvil, y se revisa con el primer arranque completo.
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
                // En una variable, porque Kotlin no deja comprobar null directamente sobre una
                // propiedad que puede cambiar entre la comprobación y el uso.
                val bridge: VaultBridge? = vault.bridge

                if (bridge == null) {
                    // 1. Sin bóveda abierta: la pantalla de la contraseña maestra.
                    MasterPasswordScreen(
                        vaultExists = vault.vaultExists,
                        isWorking = vault.isWorking,
                        error = vault.error,
                        onCreate = vault::createVault,
                        onOpen = vault::openVault,
                    )
                } else {
                    // 2. Con la bóveda abierta: la app.
                    PassClockApp(vaultBridge = bridge)
                }
            }
        }
    }
}
