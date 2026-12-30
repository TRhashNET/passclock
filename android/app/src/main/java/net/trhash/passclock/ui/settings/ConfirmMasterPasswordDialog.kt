package net.trhash.passclock.ui.settings

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import net.trhash.passclock.ui.components.ActionDialog
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.errorMessage
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.CredentialError
import net.trhash.passclock.ui.vault.components.SecretTextField
import net.trhash.passclock.ui.vault.isMasterPasswordLongEnough
import net.trhash.passclock.ui.vault.masterPasswordError
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Cómo se comprueba que quien activa la biometría en Ajustes es la dueña de la bóveda? Con esta
 * ventana, que le pide la contraseña maestra. Sin ella, quien encontrara la bóveda abierta podría
 * activar su propia huella y entrar cuando quisiera.
 *
 * Lo escrito vive solo aquí, con `remember`, nunca con `rememberSaveable`, que lo entregaría al
 * sistema. El campo se vacía en cuanto se manda la contraseña maestra.
 *
 * # Parámetros
 *
 * - [error]: por qué no se aceptó la última contraseña maestra, o `null` si no hay.
 * - [isChecking]: si se está comprobando. Mientras tanto no se puede mandar otra.
 * - [onConfirm]: se llama con la contraseña maestra escrita, al pulsar «Continuar».
 * - [onDismiss]: se llama al cancelar.
 */
@Composable
fun ConfirmMasterPasswordDialog(
    error: CredentialError?,
    isChecking: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    // El de la pantalla. Se lee aquí fuera porque dentro de una ventana es otro (ver más abajo).
    val screenContext: Context = LocalContext.current

    // Lo escrito, solo en la ventana.
    var masterPassword by remember { mutableStateOf("") }

    // Lo que hay que corregir, debajo del campo. Desaparece al volver a escribir.
    var passwordError by remember(error) {
        mutableStateOf((error as? CredentialError.OnField)?.message)
    }

    // Si se ve. Se tapa sola al girar el móvil y al pasar la app a segundo plano.
    var isMasterPasswordVisible by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isMasterPasswordVisible = false
    }

    val confirm: () -> Unit = {
        if (!isMasterPasswordLongEnough(masterPassword)) {
            // El mismo texto que se vería si la rechazara el núcleo.
            passwordError = errorMessage(MobileException.SecretTooShortException())
        } else {
            val typedPassword: String = masterPassword

            // La contraseña maestra sale de la ventana en cuanto se manda.
            masterPassword = ""
            isMasterPasswordVisible = false

            onConfirm(typedPassword)
        }
    }

    ActionDialog(
        title = "Confirma que eres tú",
        confirmLabel = "Continuar",
        onConfirm = confirm,
        onDismiss = onDismiss,
        isConfirmEnabled = !isChecking,
        hasSecret = true,
    ) {
        Text(text = "Escribe tu contraseña maestra para activar la biometría.")

        // El campo bloquea las capturas mientras se ve lo escrito, y para eso busca la pantalla en
        // su contexto. El de una ventana no es una pantalla, así que se le da el de fuera.
        CompositionLocalProvider(LocalContext provides screenContext) {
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
                isInDialog = true,
            )
        }

        // Los errores que no son de lo que escribió la persona.
        if (error is CredentialError.OnCard) {
            ErrorCard(message = error.message, detail = error.detail)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la ventana al abrirse? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ConfirmMasterPasswordDialogPreview() {
    PassClockTheme {
        ConfirmMasterPasswordDialog(
            error = null,
            isChecking = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la ventana cuando la contraseña maestra no es correcta? Esta vista previa la dibuja
 * en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ConfirmMasterPasswordDialogErrorPreview() {
    PassClockTheme {
        ConfirmMasterPasswordDialog(
            error = masterPasswordError(MobileException.InvalidCredentialException()),
            isChecking = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
