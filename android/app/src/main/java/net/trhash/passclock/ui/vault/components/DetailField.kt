package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
 * ¿Cómo se muestra un dato en el detalle de una entrada, como su usuario? Con este campo: la
 * etiqueta en gris («Usuario») y, debajo, su valor.
 *
 * El valor se muestra entero aunque ocupe varias líneas: el detalle es el sitio donde se lee
 * completo.
 *
 * # Parámetros
 *
 * - [label]: la etiqueta del campo.
 * - [value]: el valor que se muestra.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun DetailField(label: String, value: String, modifier: Modifier = Modifier) {
    DetailField(label = label, modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se muestra un dato cuyo valor no es un texto sin más? Con esta versión del campo: la
 * etiqueta en gris y, debajo, lo que dibuje quien la usa. La usa [SecretDetailField], que pinta su
 * valor tapado o en letra monoespaciada.
 *
 * # Parámetros
 *
 * - [label]: la etiqueta del campo.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [content]: lo que se dibuja debajo de la etiqueta.
 */
@Composable
fun DetailField(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.outline,
        )
        content()
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un campo del detalle? Esta vista previa lo dibuja en Android Studio con el usuario de
 * una cuenta de prueba.
 */
@Preview
@Composable
private fun DetailFieldPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            DetailField(label = "Usuario", value = "usuario@correo.ejemplo")
        }
    }
}
