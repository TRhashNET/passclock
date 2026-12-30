package net.trhash.passclock.ui.settings

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.ui.components.ActionDialog
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué ve la persona antes de quitar la biometría? Esta ventana, que le dice cómo entrará a partir
 * de ahora y le pide que lo confirme.
 *
 * # Parámetros
 *
 * - [onConfirm]: se llama al pulsar «Quitar».
 * - [onDismiss]: se llama al cancelar.
 */
@Composable
fun RemoveBiometricsDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ActionDialog(
        title = "¿Quitar la biometría?",
        confirmLabel = "Quitar",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        // Justificado, pero sin `justifiedText`: con líneas tan cortas, partir las palabras se nota
        // más que los huecos.
        val textStyle: TextStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Justify)

        Text(
            text = "Desde ahora tendrás que escribir la contraseña maestra para ingresar a la " +
                "bóveda.",
            style = textStyle,
        )
        Text(text = "No te preocupes, puedes reactivarlo cuando quieras.", style = textStyle)
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la ventana? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun RemoveBiometricsDialogPreview() {
    PassClockTheme {
        RemoveBiometricsDialog(onConfirm = {}, onDismiss = {})
    }
}
