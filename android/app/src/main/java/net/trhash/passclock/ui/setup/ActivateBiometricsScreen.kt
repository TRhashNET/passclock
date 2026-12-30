package net.trhash.passclock.ui.setup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.biometric.BiometricAnswer
import net.trhash.passclock.ui.components.OfferBiometricsScreen
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.CredentialError
import net.trhash.passclock.ui.vault.activationError

/**
 * # Uso
 *
 * ¿Qué puede hacer la persona si no se pudo activar la biometría en el primer arranque? Lo dice
 * este texto. Es distinto del de Ajustes porque aquí, además, se puede saltar el paso.
 */
const val SETUP_FAILURE_DETAIL = "Tu bóveda ya está creada. Inténtalo de nuevo o salta este " +
    "paso: podrás activarla más tarde en Ajustes."

/**
 * # Uso
 *
 * ¿Dónde activa la persona la biometría la primera vez? En esta pantalla, el último paso del primer
 * arranque. «Activar» abre la ventana de Android que la pide, y «Saltar» entra en la bóveda sin
 * activarla.
 *
 * # Parámetros
 *
 * - [steps]: los pasos que se hacen en este móvil, para decir cuál es este.
 * - [error]: por qué no se pudo activar en el último intento, o `null` si no hay.
 * - [onActivate]: se llama al pulsar «Activar» o «Intentar de nuevo».
 * - [onSkip]: se llama al pulsar «Saltar».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ActivateBiometricsScreen(
    steps: List<SetupStep>,
    error: CredentialError.OnCard?,
    onActivate: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OfferBiometricsScreen(
        title = "Abre con tu biometría",
        subtitle = "Así no tendrás que escribir la contraseña maestra cada vez que abras la " +
            "bóveda.",
        skipLabel = "Saltar",
        error = error,
        onActivate = onActivate,
        onSkip = onSkip,
        modifier = modifier,
        step = setupProgress(SetupStep.BIOMETRICS, steps),
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla al llegar? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ActivateBiometricsScreenPreview() {
    PassClockTheme {
        ActivateBiometricsScreen(
            steps = SetupStep.entries,
            error = null,
            onActivate = {},
            onSkip = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando no se pudo activar? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ActivateBiometricsScreenFailedPreview() {
    PassClockTheme {
        ActivateBiometricsScreen(
            steps = SetupStep.entries,
            error = activationError(BiometricAnswer.FAILED, SETUP_FAILURE_DETAIL),
            onActivate = {},
            onSkip = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla después de cinco intentos fallidos? Esta vista previa la dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ActivateBiometricsScreenLockedPreview() {
    PassClockTheme {
        ActivateBiometricsScreen(
            steps = SetupStep.entries,
            error = activationError(BiometricAnswer.LOCKED_FOR_A_MOMENT, SETUP_FAILURE_DETAIL),
            onActivate = {},
            onSkip = {},
        )
    }
}
