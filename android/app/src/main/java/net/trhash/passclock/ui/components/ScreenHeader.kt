package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/**
 * # Uso
 *
 * ¿Qué hay arriba de cada sección? Esta cabecera: el título y, debajo, una línea en gris que dice
 * para qué sirve o cuánto tiene («Genera tu contraseña segura», «4 elementos»).
 *
 * # Parámetros
 *
 * - [title]: el título de la sección.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [subtitle]: la línea gris de debajo. Sin ella, solo se ve el título, como en Ajustes.
 * - [isJustified]: si [subtitle] es un párrafo y va justificado. Por defecto, no.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isJustified: Boolean = false,
) {
    val subtitleStyle: TextStyle = MaterialTheme.typography.bodyMedium

    // El título y el subtítulo van juntos, más pegados entre sí que al resto de la pantalla.
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = if (isJustified) justifiedText(subtitleStyle) else subtitleStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
