package net.trhash.passclock.ui.vault

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import net.trhash.passclock.R
import net.trhash.passclock.ui.components.ActionScreen
import net.trhash.passclock.ui.components.ButtonIcon
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.GlowingOutlinedButton
import net.trhash.passclock.ui.components.MessageCard
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.errorMessage
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.SecretTextField
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Dónde escribe la persona su contraseña maestra para abrir la bóveda? En esta pantalla, la
 * primera que ve cuando ya tiene una bóveda guardada. Para elegir una contraseña maestra nueva hay
 * otra, en el paquete `credentials`.
 *
 * Si activó la biometría, la ventana de Android sale sola al llegar, y queda un botón para volver a
 * abrirla. Si la biometría dejó de servir, o ya no queda ninguna registrada en el móvil, una
 * tarjeta le explica qué tiene que hacer.
 *
 * Si la olvidó, desde aquí se va a la recuperación. Cuando lo que falla es la llave del móvil, el
 * botón para ir está en la tarjeta del error, y el enlace de debajo del campo no se repite.
 *
 * Lo escrito vive solo en la pantalla, con `remember`, nunca con `rememberSaveable`, que lo
 * entregaría al sistema. El campo se vacía en cuanto se manda la contraseña maestra. Si es
 * demasiado corta, no se manda, y lo escrito sigue ahí para corregirlo.
 *
 * # Parámetros
 *
 * - [error]: el error con el que falló el último intento, o `null` si no hay.
 * - [biometricAccess]: si la bóveda se puede abrir con la biometría.
 * - [onSubmit]: se llama con la contraseña maestra escrita, al pulsar «Abrir la bóveda».
 * - [onRecover]: se llama para entrar con el código de recuperación.
 * - [onOfferBiometrics]: se llama cuando la pantalla ya está delante, si se puede usar la
 *   biometría. Quien la recibe se encarga de que la ventana salga sola una sola vez.
 * - [onUseBiometrics]: se llama al pulsar «Usar mi biometría».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun MasterPasswordScreen(
    error: CredentialError?,
    biometricAccess: BiometricAccess,
    onSubmit: (String) -> Unit,
    onRecover: () -> Unit,
    onOfferBiometrics: () -> Unit,
    onUseBiometrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    // Lo escrito, solo en la pantalla.
    var masterPassword by remember { mutableStateOf("") }

    // Lo que hay que corregir, debajo del campo. Empieza con el error que dio el núcleo, si era de
    // la contraseña maestra, y desaparece al volver a escribir.
    var passwordError by remember(error) {
        mutableStateOf((error as? CredentialError.OnField)?.message)
    }

    // Si se ve. Con remember se tapa sola al girar el móvil, porque la pantalla se crea de nuevo; y
    // al pasar la app a segundo plano, con el ON_STOP.
    var isMasterPasswordVisible by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isMasterPasswordVisible = false
    }

    // La ventana de Android, cuando la app ya está delante: antes, Android no la deja salir.
    if (biometricAccess == BiometricAccess.READY) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            onOfferBiometrics()
        }
    }

    val submit: () -> Unit = {
        if (!isMasterPasswordLongEnough(masterPassword)) {
            // El mismo texto que se vería si la rechazara el núcleo.
            passwordError = errorMessage(MobileException.SecretTooShortException())
        } else {
            val typedPassword: String = masterPassword

            // La contraseña maestra sale de la pantalla en cuanto se manda.
            masterPassword = ""
            isMasterPasswordVisible = false

            // Cierra el teclado ya, sin esperar a que esta pantalla termine de desvanecerse.
            focusManager.clearFocus()

            onSubmit(typedPassword)
        }
    }

    ActionScreen(
        buttonLabel = "Abrir la bóveda",
        onButtonClick = submit,
        modifier = modifier,
        secondaryButton = {
            if (biometricAccess == BiometricAccess.READY) {
                BiometricsButton(onClick = onUseBiometrics)
            }
        },
    ) {
        ScreenHeader(
            title = "Bóveda cerrada",
            modifier = Modifier.padding(top = 16.dp),
            subtitle = if (biometricAccess == BiometricAccess.READY) {
                "Usa tu biometría o escribe tu contraseña maestra."
            } else {
                "Escribe tu contraseña maestra para abrirla."
            },
        )

        SecretTextField(
            label = "Contraseña maestra",
            value = masterPassword,
            onValueChange = { value ->
                masterPassword = value
                passwordError = null
            },
            isVisible = isMasterPasswordVisible,
            onToggleVisibility = { isMasterPasswordVisible = !isMasterPasswordVisible },
            error = passwordError,
        )

        val offersRecovery: Boolean = error is CredentialError.OnCard && error.offersRecovery
        if (!offersRecovery) {
            TextButton(
                onClick = onRecover,
                // Sin margen a los lados, para que el texto empiece donde empieza el campo.
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colors.tertiary,
                ),
            ) {
                Text(text = "Olvidé mi contraseña maestra")
            }
        }

        // Sin `else` a propósito: si se añade un caso, la app no compila hasta decidir qué se dice.
        when (biometricAccess) {
            BiometricAccess.NOT_ACTIVATED,
            BiometricAccess.READY -> Unit

            BiometricAccess.LOST -> BiometricsCard(
                message = "Por motivos de seguridad debes activar tu biometría nuevamente.",
                detail = "Para hacerlo, ingresa con la contraseña maestra.",
            )

            BiometricAccess.NOT_ENROLLED -> BiometricsCard(
                message = "Ya no hay ninguna biometría registrada en tu móvil.",
                detail = "Ingresa con la contraseña maestra. Para volver a usarla, regístrala en " +
                    "los ajustes del móvil y actívala en Ajustes.",
            )
        }

        // Los errores que no son de lo que escribió la persona.
        if (error is CredentialError.OnCard) {
            ErrorCard(
                message = error.message,
                detail = error.detail,
                action = if (offersRecovery) {
                    { RecoverButton(onClick = onRecover) }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se vuelve a abrir la ventana de la biometría después de cerrarla? Con este botón, que va
 * encima de «Abrir la bóveda».
 *
 * # Parámetros
 *
 * - [onClick]: se llama al pulsarlo.
 */
@Composable
private fun BiometricsButton(onClick: () -> Unit) {
    GlowingOutlinedButton(
        onClick = onClick,
        isGlowing = false,
        modifier = Modifier
            .padding(start = 24.dp, top = 12.dp, end = 24.dp)
            .fillMaxWidth()
            .height(52.dp),
    ) {
        ButtonIcon(icon = R.drawable.icon_fingerprint, size = 22.dp)
        Text(text = "Usar mi biometría")
    }
}

/**
 * # Uso
 *
 * ¿Cómo se explica que la biometría ya no abre la bóveda? Con esta tarjeta, que lleva el dibujo de
 * la huella. No es la de los errores: no ha fallado nada, y la persona entra con su contraseña
 * maestra.
 *
 * # Parámetros
 *
 * - [message]: qué ha pasado.
 * - [detail]: qué tiene que hacer la persona.
 */
@Composable
private fun BiometricsCard(message: String, detail: String) {
    MessageCard(
        icon = R.drawable.icon_fingerprint,
        iconColor = MaterialTheme.colorScheme.tertiary,
        message = message,
        detail = detail,
    )
}

/**
 * # Uso
 *
 * ¿Cómo sale la persona de una llave dañada? Con este botón, que va dentro de la tarjeta del error.
 *
 * # Parámetros
 *
 * - [onClick]: se llama al pulsarlo.
 */
@Composable
private fun RecoverButton(onClick: () -> Unit) {
    GlowingOutlinedButton(
        onClick = onClick,
        isGlowing = false,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(text = "Usar mi código de recuperación")
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando ha fallado el chip del móvil? Esta vista previa la dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenChipFailedPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            error = masterPasswordError(MobileException.ChipFailedException()),
            biometricAccess = BiometricAccess.NOT_ACTIVATED,
            onSubmit = {},
            onRecover = {},
            onOfferBiometrics = {},
            onUseBiometrics = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando la llave del chip ya no existe? Esta vista previa la dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenKeyLostPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            error = masterPasswordError(MobileException.ChipKeyLostException()),
            biometricAccess = BiometricAccess.NOT_ACTIVATED,
            onSubmit = {},
            onRecover = {},
            onOfferBiometrics = {},
            onUseBiometrics = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando se puede usar la biometría? Esta vista previa la dibuja en Android
 * Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenBiometricsPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            error = null,
            biometricAccess = BiometricAccess.READY,
            onSubmit = {},
            onRecover = {},
            onOfferBiometrics = {},
            onUseBiometrics = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando la biometría dejó de servir? Esta vista previa la dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenBiometricsLostPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            error = null,
            biometricAccess = BiometricAccess.LOST,
            onSubmit = {},
            onRecover = {},
            onOfferBiometrics = {},
            onUseBiometrics = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando ya no queda ninguna biometría registrada en el móvil? Esta vista
 * previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenBiometricsNotEnrolledPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            error = null,
            biometricAccess = BiometricAccess.NOT_ENROLLED,
            onSubmit = {},
            onRecover = {},
            onOfferBiometrics = {},
            onUseBiometrics = {},
        )
    }
}
