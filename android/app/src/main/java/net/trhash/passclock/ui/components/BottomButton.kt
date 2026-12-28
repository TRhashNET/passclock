package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * # Uso
 *
 * ¿Cómo se avanza en una pantalla que ocupa el móvil entero?
 *
 * Con este botón, que va fijo abajo y a todo lo ancho, con la acción principal: «Continuar»,
 * «Abrir la bóveda», «Salir»… Trae ya sus márgenes, para que esté en el mismo sitio en todas las
 * pantallas y no salte al pasar de una a otra.
 *
 * # Parámetros
 *
 * - [label]: lo que dice el botón.
 * - [onClick]: se llama al pulsarlo.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun BottomButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier
            .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 20.dp)
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
    }
}
