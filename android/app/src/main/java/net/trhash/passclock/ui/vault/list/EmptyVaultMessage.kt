package net.trhash.passclock.ui.vault.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué se ve con la bóveda vacía? Este aviso, en el centro del espacio de la lista: da la
 * bienvenida y dice cómo guardar lo primero.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun EmptyVaultMessage(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(
        // Abajo, el mismo sitio que deja la lista para el botón «+», para que el texto quede
        // centrado en lo que se ve y no debajo del botón.
        modifier = modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Bienvenido a PassClock",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            // El «+» en el color del botón «+», para que se vea que es ese botón.
            text = buildAnnotatedString {
                append("Asegura tus credenciales: pulsa ")
                withStyle(SpanStyle(color = colors.primary)) { append("+") }
                append(" para guardar la primera.")
            },
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el aviso de la bóveda vacía? Esta vista previa lo dibuja en Android Studio, sobre el
 * fondo de la app.
 */
@Preview(heightDp = 320)
@Composable
private fun EmptyVaultMessagePreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            EmptyVaultMessage()
        }
    }
}
