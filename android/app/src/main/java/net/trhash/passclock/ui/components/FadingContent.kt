package net.trhash.passclock.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * # Uso
 *
 * ¿Cuánto tarda en desvanecerse la pantalla que se va? Un cuarto de segundo.
 */
private const val FADE_OUT_MILLIS = 250

/**
 * # Uso
 *
 * ¿Cuánto tarda en aparecer la pantalla que llega? 0,4 segundos.
 */
private const val FADE_IN_MILLIS = 400

/**
 * # Uso
 *
 * ¿Cómo se pasa de una pantalla completa a otra sin que salte de golpe?
 *
 * Con un fundido, de acuerdo con los siguientes pasos:
 *
 * 1. La que se va se desvanece hasta dejar solo el fondo.
 * 2. Se dibuja la que llega, todavía invisible. La primera vez el móvil tarda un momento en
 *    hacerlo, y si se viera, la animación daría un tirón.
 * 3. La que llega aparece poco a poco.
 *
 * Hay fundido cuando [state] cambia de tipo. Si es del mismo tipo con otros datos, como las tres
 * frases de crear la bóveda, la pantalla cambia sin desvanecerse.
 *
 * # Parámetros
 *
 * - [state]: el estado del que depende qué pantalla se ve.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [content]: dibuja la pantalla del estado que recibe. Va un poco por detrás de [state]: no
 *   cambia hasta que la anterior se ha desvanecido.
 */
@Composable
fun <T : Any> FadingContent(
    state: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    var shownState by remember { mutableStateOf(state) }
    val opacity = remember { Animatable(1f) }

    LaunchedEffect(state) {
        if (shownState::class != state::class) {
            // 1. Desvanecer la que se va.
            opacity.animateTo(0f, tween(FADE_OUT_MILLIS))

            // 2. Dibujar la que llega, y esperar a que esté lista antes de empezar a mostrarla.
            shownState = state
            withFrameNanos { }
        } else {
            // La misma pantalla con otros datos: cambia sin desvanecerse.
            shownState = state
        }

        // 3. Mostrarla.
        opacity.animateTo(1f, tween(FADE_IN_MILLIS))
    }

    // El fondo de la app va fuera de lo que se desvanece: sin él se vería el fondo claro de la
    // ventana.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = opacity.value },
    ) {
        content(shownState)
    }
}
