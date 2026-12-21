package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se elige una sola opción entre unas pocas, como «Web | App»? Con esta barra: las opciones
 * van una al lado de otra, del mismo ancho, y la elegida va resaltada en gris claro; las demás,
 * apagadas.
 *
 * Sirve para cualquier lista de opciones. No guarda cuál está elegida: la recibe y avisa cuando se
 * toca otra. El lector de pantalla la anuncia como un grupo de opciones de las que se elige una.
 *
 * # Parámetros
 *
 * - [options]: los valores entre los que se elige, en el orden en que se ven.
 * - [selected]: el valor elegido.
 * - [label]: dice el texto que se ve para cada valor.
 * - [onSelect]: se llama con el valor que se toca.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun <T> SegmentedPicker(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = colors.surface,
        // Explícito: deducido del fondo saldría rojo (ver NewEntrySheet).
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.surfaceVariant else Color.Transparent)
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) colors.onSurface else colors.outline,
                    )
                }
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la barra con dos opciones? Esta vista previa la dibuja en Android Studio.
 */
@Preview
@Composable
private fun SegmentedPickerPreview() {
    PassClockTheme {
        SegmentedPicker(
            options = listOf("Web", "App"),
            selected = "Web",
            label = { option -> option },
            onSelect = {},
        )
    }
}
