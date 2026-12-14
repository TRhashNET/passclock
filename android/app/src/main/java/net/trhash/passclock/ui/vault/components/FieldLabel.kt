package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué va encima de cada campo de un formulario? Esta etiqueta, con el nombre del campo
 * («Nombre»). Si el campo puede quedar vacío, lleva detrás «· opcional» en gris.
 *
 * # Parámetros
 *
 * - [text]: el nombre del campo.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [isOptional]: si el campo puede quedar vacío.
 */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, isOptional: Boolean = false) {
    val colors = MaterialTheme.colorScheme

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        if (isOptional) {
            Text(
                text = "· opcional",
                style = MaterialTheme.typography.labelLarge,
                color = colors.outline,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la etiqueta de un campo obligatorio? Esta vista previa la dibuja en Android Studio.
 */
@Preview
@Composable
private fun FieldLabelPreview() {
    PassClockTheme {
        FieldLabel(text = "Nombre")
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la etiqueta de un campo opcional? Esta vista previa la dibuja en Android Studio.
 */
@Preview
@Composable
private fun FieldLabelOptionalPreview() {
    PassClockTheme {
        FieldLabel(text = "Usuario", isOptional = true)
    }
}
