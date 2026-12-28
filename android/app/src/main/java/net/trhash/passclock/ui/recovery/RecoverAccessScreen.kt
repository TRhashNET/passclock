package net.trhash.passclock.ui.recovery

import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import net.trhash.passclock.R
import net.trhash.passclock.ui.components.FadingContent
import net.trhash.passclock.ui.components.LoadingScreen
import net.trhash.passclock.ui.components.MessageScreen

/**
 * # Uso
 *
 * ¿Qué pantalla se ve en cada momento mientras la persona recupera el acceso?
 *
 * La que corresponde a [state], una por cada estado de [RecoverAccessState]. No decide nada: solo
 * dibuja el estado y avisa de lo que pulsa la persona.
 *
 * # Parámetros
 *
 * - [state]: en qué punto está la persona.
 * - [typedCode]: el código que lleva escrito, sin espacios.
 * - [onTypedCodeChange]: se llama en cada cambio con lo escrito.
 * - [onFileChosen]: se llama con la dirección del archivo que eligió.
 * - [onSubmitCode]: se llama al pulsar «Continuar» con un código entero.
 * - [onLeave]: se llama al volver atrás desde el código, que es la primera pantalla.
 * - [onRetry]: se llama al pulsar «Intentar de nuevo».
 * - [onFinish]: se llama al pulsar «Entrar en mi bóveda».
 * - [newCredentials]: las pantallas de la contraseña maestra y del código de recuperación nuevos.
 */
@Composable
fun RecoverAccessScreen(
    state: RecoverAccessState,
    typedCode: String,
    onTypedCodeChange: (String) -> Unit,
    onFileChosen: (Uri) -> Unit,
    onSubmitCode: () -> Unit,
    onLeave: () -> Unit,
    onRetry: () -> Unit,
    onFinish: () -> Unit,
    newCredentials: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    FadingContent(state = state) { currentState ->
        // Sin `else` a propósito: si se añade un estado, la app no compila hasta que tenga su
        // pantalla.
        when (currentState) {
            is RecoverAccessState.EnteringCode -> EnterRecoveryCodeScreen(
                typedCode = typedCode,
                isFileRead = currentState.fileCode != null,
                error = currentState.error,
                onTypedCodeChange = onTypedCodeChange,
                onFileChosen = onFileChosen,
                onBack = onLeave,
                onSubmit = onSubmitCode,
            )

            is RecoverAccessState.ChoosingCredentials -> newCredentials()

            is RecoverAccessState.RecoveringVault -> LoadingScreen(
                phrase = currentState.step.phrase,
            )

            is RecoverAccessState.RecoveryFailed -> MessageScreen(
                icon = R.drawable.icon_shield_alert,
                iconColor = colors.error,
                message = "No fue posible cambiar tu contraseña maestra, no es tu culpa.",
                buttonLabel = "Intentar de nuevo",
                onButtonClick = onRetry,
                detail = "Por favor, inténtalo de nuevo.",
                notice = "¡Hasta que funcione, conserva tu código anterior, es el que abre tu " +
                    "bóveda!",
            )

            is RecoverAccessState.Finished -> MessageScreen(
                icon = R.drawable.icon_check,
                iconColor = colors.tertiary,
                message = "Tu bóveda está lista",
                buttonLabel = "Entrar en mi bóveda",
                onButtonClick = onFinish,
                detail = "Tu código anterior ya no sirve, puedes deshacerte de él. Conserva solo " +
                    "el nuevo.",
            )
        }
    }
}
