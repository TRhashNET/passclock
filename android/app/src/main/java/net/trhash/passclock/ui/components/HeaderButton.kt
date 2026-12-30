package net.trhash.passclock.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * # Uso
 *
 * ¿Cómo sale la persona de algo que no es obligatorio? Con este botón, que va arriba a la derecha y
 * es solo texto en gris, para que no compita con el botón principal de abajo. Es el «Saltar» de la
 * introducción y de la biometría.
 *
 * # Parámetros
 *
 * - [label]: lo que dice el botón.
 * - [onClick]: se llama al pulsarlo.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun HeaderButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}
