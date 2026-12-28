package net.trhash.passclock.ui.setup

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import net.trhash.passclock.R
import net.trhash.passclock.ui.components.FadingContent
import net.trhash.passclock.ui.components.LoadingScreen
import net.trhash.passclock.ui.components.MessageScreen
import net.trhash.passclock.ui.intro.IntroScreen

/**
 * # Uso
 *
 * ¿Qué pantalla se ve en cada momento del primer arranque?
 *
 * La que corresponde a [state], una por cada estado de [SetupState]. No decide nada: solo dibuja el
 * estado y avisa de lo que pulsa la persona.
 *
 * # Parámetros
 *
 * - [state]: en qué punto está la persona.
 * - [onCheckDevice]: se llama al pulsar «Intentar de nuevo».
 * - [onFinishIntroduction]: se llama al pulsar «Saltar» o «Empezar» en la introducción.
 * - [onStartSetup]: se llama al pulsar «Continuar» en la pantalla de los pasos.
 * - [onExit]: se llama al pulsar «Salir», cuando el móvil no puede usar PassClock.
 * - [newCredentials]: las pantallas de la contraseña maestra y del código de recuperación.
 */
@Composable
fun SetupScreen(
    state: SetupState,
    onCheckDevice: () -> Unit,
    onFinishIntroduction: () -> Unit,
    onStartSetup: () -> Unit,
    onExit: () -> Unit,
    newCredentials: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    FadingContent(state = state) { currentState ->
        // Sin `else` a propósito: si se añade un estado, la app no compila hasta que tenga su
        // pantalla.
        when (currentState) {
            is SetupState.CheckingDevice -> LoadingScreen(phrase = "Comprobando tu móvil…")

            is SetupState.DeviceNotSupported -> MessageScreen(
                icon = R.drawable.icon_shield_cross,
                iconColor = colors.error,
                message = "Este dispositivo no cuenta con los requisitos de seguridad necesarios " +
                    "para usar la aplicación.",
                buttonLabel = "Salir",
                onButtonClick = onExit,
            )

            is SetupState.DeviceCheckFailed -> MessageScreen(
                icon = R.drawable.icon_shield_alert,
                iconColor = colors.onSurfaceVariant,
                message = "No fue posible verificar si el dispositivo cumple con los requisitos " +
                    "de seguridad.",
                buttonLabel = "Intentar de nuevo",
                onButtonClick = onCheckDevice,
                detail = "Por favor, inténtalo de nuevo. Si el problema persiste, por favor, " +
                    "reinicia el móvil.",
            )

            is SetupState.Introduction -> IntroScreen(onFinish = onFinishIntroduction)

            is SetupState.SetupSteps -> SetupStepsScreen(onContinue = onStartSetup)

            is SetupState.ChoosingCredentials -> newCredentials()

            is SetupState.CreatingVault -> LoadingScreen(
                phrase = currentState.step.phrase,
                isDone = currentState.step == CreationStep.READY,
            )

            // Vuelve a comprobar el móvil, que crea la llave otra vez si era ella la que faltaba.
            is SetupState.CreationFailed -> MessageScreen(
                icon = R.drawable.icon_shield_alert,
                iconColor = colors.error,
                message = "No fue posible generar una contraseña maestra segura, no es tu culpa.",
                buttonLabel = "Intentar de nuevo",
                onButtonClick = onCheckDevice,
                detail = "Por favor, inténtalo nuevamente. Si el problema persiste, por favor, " +
                    "reinicia el móvil.",
            )
        }
    }
}
