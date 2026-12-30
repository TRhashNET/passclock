package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * # Uso
 *
 * ¿Qué tienen en común las pantallas en las que solo se puede hacer una cosa, como elegir la
 * contraseña maestra o leer un aviso?
 *
 * Que ocupan el móvil entero y se reparten igual, de arriba abajo:
 *
 * 1. La cabecera, si la hay. No se mueve.
 * 2. El contenido, que ocupa el espacio libre. Se puede deslizar, por si no cabe.
 * 3. El botón, fijo abajo, y encima otro si hace falta. Con el teclado abierto suben con él.
 *
 * Este componente pone ese reparto, el fondo y los márgenes; cada pantalla solo pone lo suyo.
 *
 * # Parámetros
 *
 * - [buttonLabel]: lo que dice el botón.
 * - [onButtonClick]: se llama al pulsar el botón.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [verticalArrangement]: cómo se reparte el contenido. Por defecto empieza arriba, con 20 dp entre
 *   una pieza y la siguiente.
 * - [header]: la cabecera. Sin ella, el contenido empieza arriba del todo.
 * - [secondaryButton]: otro botón, justo encima del principal. Sin él, solo está el principal.
 * - [content]: el contenido, en una columna.
 */
@Composable
fun ActionScreen(
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(20.dp),
    header: @Composable () -> Unit = {},
    secondaryButton: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    // El fondo de la app, con el color del texto explícito (ver «Interfaz de Android» en CLAUDE.md).
    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.background,
        contentColor = colors.onBackground,
    ) {
        // safeDrawingPadding: deja libres las barras del sistema y, con el teclado abierto, el
        // espacio del teclado.
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            header()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = verticalArrangement,
                content = content,
            )

            secondaryButton()

            BottomButton(label = buttonLabel, onClick = onButtonClick)
        }
    }
}
