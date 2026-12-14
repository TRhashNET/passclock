package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
 * ¿Cómo se dibuja un chip con su nombre y un número al lado, como «Cuentas 4»? Con este
 * componente. Como en el boceto, el elegido va relleno de naranja y los demás, oscuros con un
 * borde.
 *
 * No guarda cuál está elegido: lo recibe y avisa cuando se toca.
 *
 * # Parámetros
 *
 * - [label]: el nombre del chip.
 * - [count]: el número que va a su lado.
 * - [selected]: si es el elegido.
 * - [onClick]: se llama al tocar el chip.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun CountChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = label, fontWeight = FontWeight.SemiBold)
                Text(text = count.toString(), fontWeight = FontWeight.Medium)
            }
        },
        // Más alto que el chip de Material (32), como en el boceto: más fácil de tocar.
        modifier = modifier.height(44.dp),
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surface,
            labelColor = colors.onSurfaceVariant,
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outlineVariant,
            selectedBorderColor = colors.primary,
        ),
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve un chip elegido? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun CountChipSelectedPreview() {
    PassClockTheme {
        CountChip(label = "Todo", count = 9, selected = true, onClick = {})
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un chip sin elegir? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun CountChipPreview() {
    PassClockTheme {
        CountChip(label = "Cuentas", count = 4, selected = false, onClick = {})
    }
}
