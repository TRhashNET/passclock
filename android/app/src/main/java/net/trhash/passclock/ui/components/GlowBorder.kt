package net.trhash.passclock.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * # Uso
 *
 * ¿Cuánto tarda el brillo en dar una vuelta completa, de plata a naranja y de vuelta a plata?
 * 2,4 segundos.
 */
private const val GLOW_DURATION_MILLIS = 2400

/**
 * # Uso
 *
 * ¿Qué ancho tiene la franja que va de plata a naranja? 96 dp. Cuanto más ancha, más suave se ve
 * el brillo.
 */
private val GLOW_BAND_WIDTH = 96.dp

/**
 * # Uso
 *
 * ¿Qué grosor tiene el borde mientras brilla? 2 dp.
 */
private val GLOW_BORDER_WIDTH = 2.dp

/**
 * # Uso
 *
 * ¿Cómo se destaca un botón para señalar que es el siguiente paso? Con este borde: un degradado de
 * plata a naranja que recorre el borde de izquierda a derecha sin parar, y vuelve a empezar sin
 * que se note el salto. Lo usan los botones que brillan, como «Copiar» en el generador y «Generar
 * contraseña segura» en el formulario de una cuenta nueva.
 *
 * Cambia en cada fotograma, así que quien lo usa se vuelve a dibujar en cada uno. Por eso conviene
 * llamarlo desde dentro del botón y no desde la pantalla: si no, se redibujaría la pantalla entera.
 *
 * # Return
 *
 * El borde, listo para pasárselo a un botón.
 */
@Composable
fun glowBorder(): BorderStroke {
    val bandWidth = with(LocalDensity.current) { GLOW_BAND_WIDTH.toPx() }

    // Un número que avanza de 0 a dos franjas una y otra vez. Con TileMode.Mirror, el degradado
    // se repite en espejo (plata → naranja → plata) cada dos franjas: al avanzar justo esa
    // distancia, el último fotograma es igual al primero y la vuelta no da un salto.
    val transition = rememberInfiniteTransition(label = "glow")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * bandWidth,
        animationSpec = infiniteRepeatable(tween(GLOW_DURATION_MILLIS, easing = LinearEasing)),
        label = "glowShift",
    )

    // Plata (el texto secundario del tema) y el naranja del color primario.
    val silver = MaterialTheme.colorScheme.onSurfaceVariant
    val orange = MaterialTheme.colorScheme.primary

    val brush = Brush.linearGradient(
        colors = listOf(silver, orange),
        start = Offset(shift, 0f),
        end = Offset(shift + bandWidth, 0f),
        tileMode = TileMode.Mirror,
    )
    return BorderStroke(GLOW_BORDER_WIDTH, brush)
}
