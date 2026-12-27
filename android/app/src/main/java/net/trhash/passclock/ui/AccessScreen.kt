package net.trhash.passclock.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import net.trhash.passclock.R
import net.trhash.passclock.ui.components.LoadingScreen
import net.trhash.passclock.ui.components.MessageScreen
import net.trhash.passclock.ui.vault.AccessState
import net.trhash.passclock.ui.vault.CreationStep
import net.trhash.passclock.ui.vault.MasterPasswordScreen

/**
 * # Uso
 *
 * ¿Cuánto tarda en desvanecerse la pantalla que se va? Un cuarto de segundo.
 */
private const val FADE_OUT_MILLIS = 250

/**
 * # Uso
 *
 * ¿Cuánto tarda en aparecer la pantalla que llega? 0,4 segundos.
 */
private const val FADE_IN_MILLIS = 400

/**
 * # Uso
 *
 * ¿Qué pantalla se ve en cada momento, desde que se toca el icono hasta que la bóveda está abierta?
 *
 * La que corresponde a [state], una por cada estado de [AccessState]. Con la bóveda abierta muestra
 * la app entera, con su menú de secciones: hasta ese momento no se llega a nada, tampoco al
 * generador.
 *
 * El cambio de una pantalla a otra sigue estos pasos:
 *
 * 1. La que se va se desvanece hasta dejar solo el fondo.
 * 2. Se dibuja la que llega, todavía invisible. La primera vez el móvil tarda un momento en
 *    hacerlo, y si se viera, la animación daría un tirón.
 * 3. La que llega aparece poco a poco.
 *
 * No decide nada: solo dibuja el estado y avisa de lo que pulsa la persona.
 *
 * # Parámetros
 *
 * - [state]: en qué punto está la persona.
 * - [onCheckDevice]: se llama al pulsar «Intentar de nuevo».
 * - [onCreate]: se llama con la contraseña maestra elegida, para crear la bóveda.
 * - [onOpen]: se llama con la contraseña maestra escrita, para abrir la bóveda.
 * - [onExit]: se llama al pulsar «Salir», cuando el móvil no puede usar PassClock.
 */
@Composable
fun AccessScreen(
    state: AccessState,
    onCheckDevice: () -> Unit,
    onCreate: (String) -> Unit,
    onOpen: (String) -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    // La pantalla que se está dibujando. Va un poco por detrás de `state`: no cambia hasta que la
    // anterior se ha desvanecido.
    var shownState by remember { mutableStateOf(state) }
    val opacity = remember { Animatable(1f) }

    LaunchedEffect(state) {
        if (shownState::class != state::class) {
            // 1. Desvanecer la que se va.
            opacity.animateTo(0f, tween(FADE_OUT_MILLIS))

            // 2. Dibujar la que llega, y esperar a que esté lista antes de empezar a mostrarla.
            shownState = state
            withFrameNanos { }
        } else {
            // La misma pantalla con otros datos, como las tres frases de crear la bóveda: cambia sin
            // desvanecerse, para que los aros no vuelvan a empezar.
            shownState = state
        }

        // 3. Mostrarla.
        opacity.animateTo(1f, tween(FADE_IN_MILLIS))
    }

    // El fondo de la app va fuera de lo que se desvanece: sin él se vería el fondo claro de la
    // ventana.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .graphicsLayer { alpha = opacity.value },
    ) {
        // Sin `else` a propósito: si se añade un estado, la app no compila hasta que tenga su
        // pantalla.
        when (val currentState = shownState) {
            // La primera vez
            is AccessState.CheckingDevice -> LoadingScreen(phrase = "Comprobando tu móvil…")

            is AccessState.DeviceNotSupported -> MessageScreen(
                icon = R.drawable.ic_shield_cross,
                iconColor = colors.error,
                message = "Este dispositivo no cuenta con los requisitos de seguridad necesarios " +
                    "para usar la aplicación.",
                buttonLabel = "Salir",
                onButtonClick = onExit,
            )

            is AccessState.DeviceCheckFailed -> MessageScreen(
                icon = R.drawable.ic_shield_alert,
                iconColor = colors.onSurfaceVariant,
                message = "No fue posible verificar si el dispositivo cumple con los requisitos de " +
                    "seguridad.",
                buttonLabel = "Intentar de nuevo",
                onButtonClick = onCheckDevice,
                detail = "Por favor, inténtalo de nuevo. Si el problema persiste, por favor, " +
                    "reinicia el móvil.",
            )

            is AccessState.ChoosingPassword -> MasterPasswordScreen(
                vaultExists = false,
                error = currentState.error,
                onSubmit = onCreate,
            )

            is AccessState.CreatingVault -> LoadingScreen(
                phrase = currentState.step.phrase,
                isDone = currentState.step == CreationStep.READY,
            )

            // Vuelve a comprobar el móvil, que crea la llave otra vez si era ella la que faltaba.
            is AccessState.CreationFailed -> MessageScreen(
                icon = R.drawable.ic_shield_alert,
                iconColor = colors.error,
                message = "No fue posible generar una contraseña maestra segura, no es tu culpa.",
                buttonLabel = "Intentar de nuevo",
                onButtonClick = onCheckDevice,
                detail = "Por favor, inténtalo nuevamente. Si el problema persiste, por favor, " +
                    "reinicia el móvil.",
            )

            // Las demás veces
            is AccessState.Locked -> MasterPasswordScreen(
                vaultExists = true,
                error = currentState.error,
                onSubmit = onOpen,
            )

            is AccessState.OpeningVault -> LoadingScreen(phrase = "Abriendo tu bóveda…")

            // Dentro
            is AccessState.Open -> PassClockApp(vaultBridge = currentState.bridge)
        }
    }
}
