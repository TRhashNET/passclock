package net.trhash.passclock.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cuánto tarda una frase en dar paso a la siguiente? Medio segundo.
 */
private const val PHRASE_FADE_MILLIS = 500

/**
 * # Uso
 *
 * ¿Cuánto se ve, como mínimo, cada frase de una transición, como «Construyendo tu bóveda…»? 2,5
 * segundos, para que dé tiempo a leerla.
 */
const val PHRASE_MILLIS = 2500L

/**
 * # Uso
 *
 * ¿Qué ve la persona mientras PassClock hace algo que tarda?
 *
 * Esta pantalla: los dos aros en el centro y, debajo, una sola frase que dice qué está pasando, como
 * «Abriendo tu bóveda…». Si la frase cambia, la nueva aparece mientras la anterior se desvanece, y
 * los aros no se mueven de sitio. El lector de pantalla lee cada frase cuando aparece.
 *
 * No sabe cuándo termina el trabajo ni qué frase toca: se lo dice quien la usa.
 *
 * # Parámetros
 *
 * - [phrase]: qué está pasando, en una frase corta.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [isDone]: si el trabajo ya terminó. Al pasar a `true`, los aros se cierran y aparece el visto.
 */
@Composable
fun LoadingScreen(phrase: String, modifier: Modifier = Modifier, isDone: Boolean = false) {
    // El fondo de la app, con el color del texto explícito (ver «Interfaz de Android» en CLAUDE.md).
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        // Deja libres las barras del sistema y la cámara, pero no el teclado: al llegar desde la
        // contraseña maestra todavía se está cerrando, y los aros bajarían con él.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 36.dp),
            verticalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DoubleRings(isDone = isDone)

            Crossfade(
                targetState = phrase,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                animationSpec = tween(PHRASE_FADE_MILLIS),
                label = "loadingPhrase",
            ) { currentPhrase ->
                Text(
                    text = currentPhrase,
                    modifier = Modifier.fillMaxWidth(),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    // Siempre el hueco de dos líneas, para que los aros no salten cuando una frase
                    // de una línea da paso a otra de dos.
                    minLines = 2,
                    // Heading reparte las palabras entre las dos líneas, para que la segunda no se
                    // quede con una sola.
                    style = MaterialTheme.typography.headlineSmall.copy(lineBreak = LineBreak.Heading),
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla mientras PassClock trabaja? Esta vista previa la dibuja en Android Studio
 * con la frase más larga, que ocupa dos líneas.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun LoadingScreenWorkingPreview() {
    PassClockTheme {
        LoadingScreen(phrase = "Estamos preparando todo para ti…")
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando el trabajo ya terminó? Esta vista previa la dibuja en Android
 * Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun LoadingScreenDonePreview() {
    PassClockTheme {
        LoadingScreen(phrase = "Tu bóveda está lista", isDone = true)
    }
}
