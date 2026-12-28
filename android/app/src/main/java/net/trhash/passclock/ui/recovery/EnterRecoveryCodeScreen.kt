package net.trhash.passclock.ui.recovery

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.components.ActionScreen
import net.trhash.passclock.ui.components.BackButton
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.components.Step
import net.trhash.passclock.ui.components.StepProgress
import net.trhash.passclock.ui.credentials.RECOVERY_CODE_LENGTH
import net.trhash.passclock.ui.credentials.SAMPLE_RECOVERY_CODE
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.CredentialError

/**
 * # Uso
 *
 * ¿Cómo vuelve a entrar quien olvidó su contraseña maestra? Desde esta pantalla, con el código de
 * recuperación: sube el archivo que guardó o lo escribe a mano.
 *
 * Cuando el archivo ya se leyó, el campo desaparece, porque no hay nada que escribir. El código del
 * archivo no se enseña.
 *
 * # Parámetros
 *
 * - [typedCode]: lo que lleva escrito la persona, sin espacios. No lo guarda esta pantalla, para
 *   que al girar el móvil no haya que empezar de nuevo.
 * - [isFileRead]: si ya se leyó el código de un archivo.
 * - [error]: el error con el que falló el último intento, o `null` si no hay.
 * - [onTypedCodeChange]: se llama en cada cambio con lo escrito.
 * - [onFileChosen]: se llama con la dirección del archivo que eligió la persona.
 * - [onBack]: se llama al volver, con la flecha o con el botón «atrás» del móvil.
 * - [onSubmit]: se llama al pulsar «Continuar», si hay un código entero.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun EnterRecoveryCodeScreen(
    typedCode: String,
    isFileRead: Boolean,
    error: CredentialError?,
    onTypedCodeChange: (String) -> Unit,
    onFileChosen: (Uri) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    // Lo que hay que corregir, debajo del campo. Empieza con el error que dio el núcleo, si era del
    // código, y desaparece al volver a escribir.
    var codeError by remember(error) {
        mutableStateOf((error as? CredentialError.OnField)?.message)
    }

    val submit: () -> Unit = {
        if (!isFileRead && typedCode.length < RECOVERY_CODE_LENGTH) {
            codeError = "Al código le faltan caracteres: son $RECOVERY_CODE_LENGTH."
        } else {
            focusManager.clearFocus()
            onSubmit()
        }
    }

    BackHandler(onBack = onBack)

    ActionScreen(
        buttonLabel = "Continuar",
        onButtonClick = submit,
        modifier = modifier,
        header = { BackButton(description = "Volver a la bóveda cerrada", onClick = onBack) },
    ) {
        StepProgress(step = Step(number = 1, total = 3, title = "Tu código"))

        ScreenHeader(
            title = "Vuelve a entrar con tu código",
            subtitle = "Sube el archivo que guardaste o escribe el código a mano.",
        )

        UploadRecoveryCodeCard(isFileRead = isFileRead, onFileChosen = onFileChosen)

        // Los errores que no son de lo que escribió la persona, como un archivo que no se lee.
        if (error is CredentialError.OnCard) {
            ErrorCard(message = error.message, detail = error.detail)
        }

        if (!isFileRead) {
            TypeItDivider()

            RecoveryCodeField(
                value = typedCode,
                onValueChange = { value ->
                    onTypedCodeChange(value)
                    codeError = null
                },
                error = codeError,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se separan las dos formas de dar el código? Con una línea que lleva en medio «o escríbelo».
 */
@Composable
private fun TypeItDivider() {
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.surfaceVariant)
        Text(
            text = "o escríbelo",
            color = colors.outline,
            style = MaterialTheme.typography.bodyMedium,
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.surfaceVariant)
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla con el código a medio escribir? Esta vista previa la dibuja en Android
 * Studio con un código de mentira.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun EnterRecoveryCodeScreenTypingPreview() {
    PassClockTheme {
        EnterRecoveryCodeScreen(
            typedCode = SAMPLE_RECOVERY_CODE.take(38),
            isFileRead = false,
            error = null,
            onTypedCodeChange = {},
            onFileChosen = {},
            onBack = {},
            onSubmit = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando el código ya se leyó de un archivo? Esta vista previa la dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun EnterRecoveryCodeScreenFilePreview() {
    PassClockTheme {
        EnterRecoveryCodeScreen(
            typedCode = "",
            isFileRead = true,
            error = null,
            onTypedCodeChange = {},
            onFileChosen = {},
            onBack = {},
            onSubmit = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando el archivo está corrupto? Esta vista previa la dibuja en Android
 * Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun EnterRecoveryCodeScreenCorruptFilePreview() {
    PassClockTheme {
        EnterRecoveryCodeScreen(
            typedCode = "",
            isFileRead = false,
            error = CredentialError.OnCard(
                message = "El archivo está corrupto.",
                detail = "Escribe el código a mano.",
            ),
            onTypedCodeChange = {},
            onFileChosen = {},
            onBack = {},
            onSubmit = {},
        )
    }
}
