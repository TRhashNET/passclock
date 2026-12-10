package net.trhash.passclock.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

// Cuánto tarda el brillo en recorrer una vuelta completa, de plata a naranja y de vuelta a plata.
private const val GLOW_DURATION_MILLIS = 2400

// El ancho de la franja que va de plata a naranja. Más ancha, el brillo se ve más suave.
private val GLOW_BAND_WIDTH = 96.dp

// El grosor del borde mientras brilla.
private val GLOW_BORDER_WIDTH = 2.dp

/**
 * Botón tonal que, mientras [isGlowing] es true, tiene un borde con brillo en movimiento: una
 * franja que pasa de plata a naranja lo recorre sin parar. Sirve para señalar cuál es el siguiente
 * paso. Con [isGlowing] en false es un botón tonal normal, sin borde.
 *
 * La animación vive dentro de este botón a propósito: redibuja el botón en cada fotograma, y si
 * viviera en la pantalla, redibujaría la pantalla entera.
 */
@Composable
fun GlowingTonalButton(
    onClick: () -> Unit,
    isGlowing: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        border = if (isGlowing) glowBorder() else null,
        content = content,
    )
}

/**
 * El borde con el brillo en movimiento: un degradado de plata a naranja que se desplaza de
 * izquierda a derecha y vuelve a empezar sin que se note el salto.
 */
@Composable
private fun glowBorder(): BorderStroke {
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

// Vista previa en Android Studio. Para ver el brillo moverse, pulsa el botón de modo interactivo
// (Start Interactive Mode) encima de la vista previa.
@Preview
@Composable
private fun GlowingTonalButtonPreview() {
    PassClockTheme {
        GlowingTonalButton(onClick = {}, isGlowing = true) {
            Text(text = "Copiar")
        }
    }
}
