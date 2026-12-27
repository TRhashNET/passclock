package net.trhash.passclock.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cuánto tarda el aro de fuera en dar una vuelta? 2,6 segundos.
 */
private const val OUTER_TURN_MILLIS = 2600

/**
 * # Uso
 *
 * ¿Cuánto tarda el aro de dentro en dar una vuelta? 1,7 segundos. Es más rápido que el de fuera para
 * que los dos no vayan nunca acompasados.
 */
private const val INNER_TURN_MILLIS = 1700

/**
 * # Uso
 *
 * ¿Cuánto tardan los aros en cerrarse cuando el trabajo termina? 0,7 segundos.
 */
private const val CLOSE_MILLIS = 700

/**
 * # Uso
 *
 * ¿Cuánto ocupa el trozo visible del aro de fuera mientras gira? 108 grados de los 360 de la vuelta.
 */
private const val OUTER_ARC_DEGREES = 108f

/**
 * # Uso
 *
 * ¿Cuánto ocupa el trozo visible del aro de dentro mientras gira? 137 grados de los 360 de la vuelta.
 */
private const val INNER_ARC_DEGREES = 137f

/**
 * # Uso
 *
 * ¿Cómo sabe la persona que PassClock está trabajando?
 *
 * Con estos dos aros finos, uno dentro de otro. El de fuera, de color plata, gira despacio; el de
 * dentro, del color principal, gira más rápido y al revés. Cuando el trabajo termina, los dos se
 * cierran, el de dentro pasa a azul y aparece un visto.
 *
 * Se dibujan de acuerdo con los siguientes pasos:
 *
 * 1. El camino de cada aro, apenas visible sobre el fondo.
 * 2. El trozo de cada aro que gira. Al terminar crece hasta dar la vuelta entera.
 * 3. El visto, que se descubre de izquierda a derecha mientras los aros se cierran.
 *
 * Solo dibuja: qué se está haciendo lo dice el texto que ponga la pantalla, que es también lo que
 * lee el lector de pantalla. Si la persona quitó las animaciones en los ajustes de Android, los aros
 * se quedan quietos.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de posición que pone quien los usa.
 * - [isDone]: si el trabajo ya terminó. Mientras sea `false`, los aros giran.
 */
@Composable
fun DoubleRings(modifier: Modifier = Modifier, isDone: Boolean = false) {
    val colors = MaterialTheme.colorScheme

    // Los dos giros, que no paran nunca. El de dentro va de 360 a 0, y por eso gira al revés.
    val turns = rememberInfiniteTransition(label = "rings")
    val outerAngle = turns.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(OUTER_TURN_MILLIS, easing = LinearEasing)),
        label = "outerRing",
    )
    val innerAngle = turns.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(INNER_TURN_MILLIS, easing = LinearEasing)),
        label = "innerRing",
    )

    // Cuánto se han cerrado los aros: 0 mientras giran, 1 al terminar.
    val closing = animateFloatAsState(
        targetValue = if (isDone) 1f else 0f,
        animationSpec = tween(CLOSE_MILLIS),
        label = "ringsClosing",
    )

    // Los valores que cambian se leen aquí dentro, al dibujar. Así, en cada fotograma solo se
    // vuelve a dibujar este lienzo, y no la pantalla entera.
    Canvas(modifier = modifier.size(120.dp)) {
        val closed: Float = closing.value
        val ringStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        val outerRadius: Float = 54.dp.toPx()
        val innerRadius: Float = 40.dp.toPx()

        // 1. El camino de cada aro.
        drawCircle(color = colors.surface, radius = outerRadius, style = ringStroke)
        drawCircle(color = colors.surface, radius = innerRadius, style = ringStroke)

        // 2. El trozo que gira, que al terminar da la vuelta entera.
        drawArc(
            color = colors.onSurfaceVariant,
            startAngle = outerAngle.value,
            sweepAngle = OUTER_ARC_DEGREES + (360f - OUTER_ARC_DEGREES) * closed,
            useCenter = false,
            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
            size = Size(outerRadius * 2, outerRadius * 2),
            style = ringStroke,
        )
        drawArc(
            color = lerp(colors.primary, colors.tertiary, closed),
            startAngle = innerAngle.value,
            sweepAngle = INNER_ARC_DEGREES + (360f - INNER_ARC_DEGREES) * closed,
            useCenter = false,
            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
            size = Size(innerRadius * 2, innerRadius * 2),
            style = ringStroke,
        )

        // 3. El visto. Lo que queda a la derecha del corte todavía no se ve.
        val check = Path().apply {
            moveTo(44.dp.toPx(), 61.5.dp.toPx())
            lineTo(55.dp.toPx(), 72.5.dp.toPx())
            lineTo(77.dp.toPx(), 49.dp.toPx())
        }
        clipRect(right = size.width * closed) {
            drawPath(
                path = check,
                color = colors.tertiary,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ven los aros mientras PassClock trabaja? Esta vista previa los dibuja en Android Studio.
 * Quietos salen parados en el primer fotograma; en el modo interactivo, giran.
 */
@Preview
@Composable
private fun DoubleRingsWorkingPreview() {
    PassClockTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DoubleRings(modifier = Modifier.padding(24.dp))
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ven los aros cuando el trabajo ya terminó? Esta vista previa los dibuja en Android
 * Studio, cerrados y con el visto.
 */
@Preview
@Composable
private fun DoubleRingsDonePreview() {
    PassClockTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DoubleRings(modifier = Modifier.padding(24.dp), isDone = true)
        }
    }
}
