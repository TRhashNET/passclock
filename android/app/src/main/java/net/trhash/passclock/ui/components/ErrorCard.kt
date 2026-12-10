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
 * Tarjeta con un mensaje de error en rojo. En el generador ocupa el lugar de la contraseña cuando
 * el núcleo no pudo generarla.
 *
 * Va sobre la superficie y no sobre el pavonado de las demás tarjetas: sobre el pavonado, el rojo
 * no llega al contraste mínimo de lectura.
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

// Vista previa en Android Studio, con uno de los mensajes del generador.
@Preview
@Composable
private fun ErrorCardPreview() {
    PassClockTheme {
        ErrorCard(message = "El sistema no pudo generar la contraseña. Intenta de nuevo.")
    }
}
