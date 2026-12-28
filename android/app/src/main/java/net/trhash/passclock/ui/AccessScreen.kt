package net.trhash.passclock.ui

import androidx.compose.runtime.Composable
import net.trhash.passclock.ui.components.FadingContent
import net.trhash.passclock.ui.components.LoadingScreen
import net.trhash.passclock.ui.vault.AccessState
import net.trhash.passclock.ui.vault.MasterPasswordScreen

/**
 * # Uso
 *
 * ¿Qué se ve en cada momento, desde que se toca el icono hasta que la bóveda está abierta?
 *
 * Lo que corresponde a [state], una pantalla por cada estado de [AccessState]. Con la bóveda
 * abierta muestra la app entera, con su menú de secciones: hasta ese momento no se llega a nada,
 * tampoco al generador.
 *
 * No decide nada: solo dibuja el estado y avisa de lo que pulsa la persona.
 *
 * # Parámetros
 *
 * - [state]: en qué punto está la persona.
 * - [onOpen]: se llama con la contraseña maestra escrita, para abrir la bóveda.
 * - [onRecover]: se llama para entrar con el código de recuperación.
 * - [setup]: el primer arranque. Solo se dibuja cuando todavía no hay bóveda.
 * - [recoverAccess]: la recuperación. Solo se dibuja mientras la persona recupera el acceso.
 */
@Composable
fun AccessScreen(
    state: AccessState,
    onOpen: (String) -> Unit,
    onRecover: () -> Unit,
    setup: @Composable () -> Unit,
    recoverAccess: @Composable () -> Unit,
) {
    FadingContent(state = state) { currentState ->
        // Sin `else` a propósito: si se añade un estado, la app no compila hasta que tenga su
        // pantalla.
        when (currentState) {
            is AccessState.SettingUp -> setup()

            is AccessState.Locked -> MasterPasswordScreen(
                error = currentState.error,
                onSubmit = onOpen,
                onRecover = onRecover,
            )

            is AccessState.OpeningVault -> LoadingScreen(phrase = "Abriendo tu bóveda…")

            is AccessState.RecoveringAccess -> recoverAccess()

            is AccessState.Open -> PassClockApp(vaultBridge = currentState.bridge)
        }
    }
}
