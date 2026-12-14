package net.trhash.passclock.ui.generator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * # Uso
 *
 * ¿Cómo se elige cuántos caracteres tendrá la contraseña? Con este selector: el título con el
 * valor elegido, el deslizador y, debajo, sus dos extremos, de [MIN_PASSWORD_LENGTH] a
 * [MAX_PASSWORD_LENGTH].
 *
 * No guarda la longitud: la recibe y avisa cuando se mueve el deslizador. Así la pantalla decide
 * qué hacer con ella.
 *
 * # Parámetros
 *
 * - [length]: la longitud elegida.
 * - [onLengthChange]: se llama con la longitud nueva cada vez que se mueve el deslizador.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun LengthSelector(
    length: Int,
    onLengthChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Longitud", style = MaterialTheme.typography.titleMedium)
            Text(
                text = length.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = length.toFloat(),
            // Mover el deslizador solo elige la longitud: la contraseña se genera al pulsar
            // «Generar». El deslizador trabaja con decimales, así que se redondea al entero.
            onValueChange = { newValue -> onLengthChange(newValue.roundToInt()) },
            valueRange = MIN_PASSWORD_LENGTH.toFloat()..MAX_PASSWORD_LENGTH.toFloat(),
            // Las paradas entre los dos extremos, sin contarlos: una por cada entero de 9 a 32.
            steps = MAX_PASSWORD_LENGTH - MIN_PASSWORD_LENGTH - 1,
            // Con 24 paradas, el deslizador dibuja un puntito por cada una y la barra se ve
            // recargada. Se pintan transparentes: las paradas siguen ahí (el tirador salta de
            // entero en entero), solo dejan de verse.
            colors = SliderDefaults.colors(
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = MIN_PASSWORD_LENGTH.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MAX_PASSWORD_LENGTH.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
