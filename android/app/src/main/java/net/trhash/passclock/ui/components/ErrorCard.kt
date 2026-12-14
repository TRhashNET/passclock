package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se muestra un error que la persona tiene que ver? En esta tarjeta, con el mensaje en rojo.
 * En el generador ocupa el lugar de la contraseña cuando el núcleo no pudo generarla; en la bóveda,
 * el de la lista o el del detalle cuando el puente falla.
 *
 * Va sobre la superficie y no sobre el pavonado de las demás tarjetas: sobre el pavonado, el rojo
 * no llega al contraste mínimo de lectura.
 *
 * # Parámetros
 *
 * - [message]: el texto del error.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ErrorCard(message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta de error? Esta vista previa la dibuja en Android Studio con uno de los
 * mensajes del generador.
 */
@Preview
@Composable
private fun ErrorCardPreview() {
    PassClockTheme {
        ErrorCard(message = "El sistema no pudo generar la contraseña. Intenta de nuevo.")
    }
}
