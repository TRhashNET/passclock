package net.trhash.passclock.ui.credentials

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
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
import net.trhash.passclock.ui.components.ActionScreen
import net.trhash.passclock.ui.components.BackButton
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.components.StepProgress
import net.trhash.passclock.ui.setup.SetupStep
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se sabe si la persona guardó su código de recuperación? En esta pantalla se le piden los 8
 * últimos caracteres, con el código ya oculto: para escribirlos tiene que mirar su papel o su
 * archivo.
 *
 * Volver atrás es lo mismo que decir que no lo guardó: en los dos casos se genera otro código, para
 * que nadie pase la comprobación mirando el anterior (decisión 0013).
 *
 * Lo escrito vive solo en la pantalla, con `remember`, nunca con `rememberSaveable`, que lo
 * entregaría al sistema.
 *
 * # Parámetros
 *
 * - [purpose]: si es para crear la bóveda o para recuperar el acceso. De ahí sale el paso.
 * - [onConfirm]: se llama con lo escrito al pulsar «Continuar», si están los 8 caracteres. Devuelve
 *   `true` si coinciden con el final del código, y entonces sigue adelante quien la recibe.
 * - [onRegenerate]: se llama para generar otro código, con la flecha, con el botón «atrás» del
 *   móvil o con «No lo guardé, generar otro código».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ConfirmRecoveryCodeScreen(
    purpose: CredentialsPurpose,
    onConfirm: (String) -> Boolean,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    // Lo escrito y lo que hay que corregir, que desaparece al volver a escribir.
    var typed by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val submit: () -> Unit = {
        if (typed.length < CONFIRMATION_LENGTH) {
            error = "Faltan caracteres: son $CONFIRMATION_LENGTH."
        } else if (!onConfirm(typed)) {
            error = "No coincide. Revisa el código que guardaste."
        } else {
            // Lo escrito sale de la pantalla en cuanto deja de hacer falta.
            typed = ""

            // Cierra el teclado ya, sin esperar a que esta pantalla termine de desvanecerse.
            focusManager.clearFocus()
        }
    }

    BackHandler(onBack = onRegenerate)

    ActionScreen(
        buttonLabel = "Continuar",
        onButtonClick = submit,
        modifier = modifier,
        header = {
            BackButton(description = "Volver y generar otro código", onClick = onRegenerate)
        },
    ) {
        StepProgress(step = purpose.recoveryCodeStep)

        ScreenHeader(
            title = "Comprueba que lo guardaste",
            subtitle = "Escribe los $CONFIRMATION_LENGTH últimos caracteres de tu código. " +
                "Míralos en tu papel o en tu archivo.",
        )

        ConfirmationField(
            value = typed,
            onValueChange = { value ->
                typed = value
                error = null
            },
            error = error,
        )

        TextButton(
            onClick = onRegenerate,
            // Sin margen a los lados, para que el texto empiece donde empiezan las casillas.
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.tertiary,
            ),
        ) {
            Text(text = "No lo guardé, generar otro código")
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la confirmación al llegar? Esta vista previa la dibuja en Android Studio. En el modo
 * interactivo se puede escribir: «Continuar» avisa de que faltan caracteres o de que no coinciden.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ConfirmRecoveryCodeScreenPreview() {
    PassClockTheme {
        ConfirmRecoveryCodeScreen(
            purpose = CredentialsPurpose.CreateVault(SetupStep.entries),
            onConfirm = { false },
            onRegenerate = {},
        )
    }
}
