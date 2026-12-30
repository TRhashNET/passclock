package net.trhash.passclock.ui.vault

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.ui.components.OfferBiometricsScreen
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Dónde activa la persona su biometría otra vez, cuando dejó de servir? En esta pantalla, que sale
 * justo después de abrir la bóveda con la contraseña maestra o con el código de recuperación.
 *
 * Le pide que compruebe las huellas del móvil, porque la biometría deja de servir cuando se
 * registra una nueva, y puede que no fuera suya.
 *
 * # Parámetros
 *
 * - [error]: por qué no se pudo activar en el último intento, o `null` si no hay.
 * - [onActivate]: se llama al pulsar «Activar» o «Intentar de nuevo».
 * - [onSkip]: se llama al pulsar «Ahora no».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ReactivateBiometricsScreen(
    error: CredentialError.OnCard?,
    onActivate: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OfferBiometricsScreen(
        title = "Activa tu biometría nuevamente",
        subtitle = "Tu bóveda ya está abierta. Actívala de nuevo para no escribir la contraseña " +
            "maestra cada vez.",
        skipLabel = "Ahora no",
        error = error,
        onActivate = onActivate,
        onSkip = onSkip,
        modifier = modifier,
        isJustified = true,
        notice = "Comprueba en los ajustes del móvil que todas las huellas registradas son " +
            "tuyas: cualquiera de ellas podrá abrir tu bóveda.",
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla al llegar? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ReactivateBiometricsScreenPreview() {
    PassClockTheme {
        ReactivateBiometricsScreen(error = null, onActivate = {}, onSkip = {})
    }
}
