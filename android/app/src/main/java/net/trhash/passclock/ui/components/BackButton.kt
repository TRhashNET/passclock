package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R

/**
 * # Uso
 *
 * ¿Cómo se vuelve a la pantalla anterior? Con esta flecha, que va arriba a la izquierda. Trae ya
 * sus márgenes, para que esté en el mismo sitio en todas las pantallas.
 *
 * Quien la usa tiene que hacer lo mismo con el botón «atrás» del móvil, que es la otra forma de
 * volver.
 *
 * # Parámetros
 *
 * - [description]: lo que lee el lector de pantalla, que dice a dónde se vuelve: «Volver a la
 *   bóveda».
 * - [onClick]: se llama al pulsarla.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun BackButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.padding(start = 8.dp, top = 8.dp)) {
        Icon(
            painter = painterResource(R.drawable.icon_arrow_back),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
