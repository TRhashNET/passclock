package net.trhash.passclock.ui.credentials

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import net.trhash.passclock.ui.components.ActionScreen
import net.trhash.passclock.ui.components.BackButton
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.components.StepProgress
import net.trhash.passclock.ui.errorMessage
import net.trhash.passclock.ui.setup.SetupStep
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.CredentialError
import net.trhash.passclock.ui.vault.MIN_MASTER_PASSWORD_LENGTH
import net.trhash.passclock.ui.vault.components.SecretTextField
import net.trhash.passclock.ui.vault.isMasterPasswordLongEnough
import net.trhash.passclock.ui.vault.masterPasswordError
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Dónde elige la persona su contraseña maestra? En esta pantalla, al crear la bóveda y al
 * recuperar el acceso. La escribe dos veces, para que un error al teclear no la deje fuera.
 *
 * Lo escrito vive solo en la pantalla, con `remember`, nunca con `rememberSaveable`, que lo
 * entregaría al sistema. Los campos se vacían en cuanto se manda la contraseña maestra. Si es
 * demasiado corta o las dos no coinciden, no se manda, y lo escrito sigue ahí para corregirlo.
 *
 * # Parámetros
 *
 * - [purpose]: si es para crear la bóveda o para recuperar el acceso. De ahí salen los textos.
 * - [error]: el error con el que falló el último intento, o `null` si no hay.
 * - [onBack]: se llama al volver, con la flecha o con el botón «atrás» del móvil.
 * - [onSubmit]: se llama con la contraseña maestra elegida, al pulsar «Continuar».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun NewMasterPasswordScreen(
    purpose: CredentialsPurpose,
    error: CredentialError?,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    // Lo escrito, solo en la pantalla.
    var masterPassword by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }

    // Lo que hay que corregir, debajo de cada campo. El del primero empieza con el error que dio el
    // núcleo, si era de la contraseña maestra, y desaparece al volver a escribir.
    var passwordError by remember(error) {
        mutableStateOf((error as? CredentialError.OnField)?.message)
    }
    var mismatchError by remember { mutableStateOf<String?>(null) }

    // Si se ven. Con remember se tapan solos al girar el móvil, porque la pantalla se crea de
    // nuevo; y al pasar la app a segundo plano, con el ON_STOP.
    var isMasterPasswordVisible by remember { mutableStateOf(false) }
    var isRepeatedPasswordVisible by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isMasterPasswordVisible = false
        isRepeatedPasswordVisible = false
    }

    val submit: () -> Unit = {
        if (!isMasterPasswordLongEnough(masterPassword)) {
            // El mismo texto que se vería si la rechazara el núcleo.
            passwordError = errorMessage(MobileException.SecretTooShortException())
        } else if (masterPassword != repeatedPassword) {
            mismatchError = "No coincide con la primera."
        } else {
            val chosenPassword: String = masterPassword

            // La contraseña maestra sale de la pantalla en cuanto se manda.
            masterPassword = ""
            repeatedPassword = ""
            isMasterPasswordVisible = false
            isRepeatedPasswordVisible = false

            // Cierra el teclado ya, sin esperar a que esta pantalla termine de desvanecerse.
            focusManager.clearFocus()

            onSubmit(chosenPassword)
        }
    }

    BackHandler(onBack = onBack)

    ActionScreen(
        buttonLabel = "Continuar",
        onButtonClick = submit,
        modifier = modifier,
        header = {
            BackButton(description = purpose.masterPasswordBackDescription, onClick = onBack)
        },
    ) {
        StepProgress(step = purpose.masterPasswordStep)

        ScreenHeader(
            title = purpose.masterPasswordTitle,
            subtitle = purpose.masterPasswordSubtitle,
        )

        SecretTextField(
            label = "Contraseña maestra",
            value = masterPassword,
            onValueChange = { value ->
                masterPassword = value
                passwordError = null
                mismatchError = null
            },
            isVisible = isMasterPasswordVisible,
            onToggleVisibility = { isMasterPasswordVisible = !isMasterPasswordVisible },
            helper = "Al menos $MIN_MASTER_PASSWORD_LENGTH caracteres. Mejor una frase larga que " +
                "puedas recordar.",
            error = passwordError,
        )

        SecretTextField(
            label = "Repite la contraseña maestra",
            value = repeatedPassword,
            onValueChange = { value ->
                repeatedPassword = value
                mismatchError = null
            },
            isVisible = isRepeatedPasswordVisible,
            onToggleVisibility = { isRepeatedPasswordVisible = !isRepeatedPasswordVisible },
            error = mismatchError,
        )

        // Los errores que no son de lo que escribió la persona.
        if (error is CredentialError.OnCard) {
            ErrorCard(message = error.message, detail = error.detail)
        }

        val notice: String? = purpose.masterPasswordNotice
        if (notice != null) {
            InfoNotice(message = notice)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla al llegar? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun NewMasterPasswordScreenPreview() {
    PassClockTheme {
        NewMasterPasswordScreen(
            purpose = CredentialsPurpose.CreateVault(SetupStep.entries),
            error = null,
            onBack = {},
            onSubmit = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando la contraseña maestra es demasiado corta? Esta vista previa la
 * dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun NewMasterPasswordScreenErrorPreview() {
    PassClockTheme {
        NewMasterPasswordScreen(
            purpose = CredentialsPurpose.RecoverAccess,
            error = masterPasswordError(MobileException.SecretTooShortException()),
            onBack = {},
            onSubmit = {},
        )
    }
}
