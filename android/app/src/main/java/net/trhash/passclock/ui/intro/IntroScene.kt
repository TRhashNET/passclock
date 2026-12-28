package net.trhash.passclock.ui.intro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import net.trhash.passclock.ui.intro.IntroPage.NEW_LOCK
import net.trhash.passclock.ui.intro.IntroPage.REUSED_PASSWORD
import net.trhash.passclock.ui.intro.IntroPage.SINGLE_PASSWORD
import net.trhash.passclock.ui.intro.IntroPage.STOLEN_VAULT
import net.trhash.passclock.ui.theme.PassClockTheme

// Las medidas del dibujo, en sus propias unidades: un lienzo de 342 por 420. Al dibujar se agranda
// o se encoge entero, para que quepa en cualquier móvil.
private const val SCENE_WIDTH = 342f
private const val SCENE_HEIGHT = 420f

/** El centro del dibujo, donde se juntan todos los puntos. */
private val SCENE_CENTER = Offset(171f, 205f)

/** Tu móvil, a la izquierda. */
private val MY_PHONE = Rect(33f, 88f, 151f, 322f)

/** El otro móvil, a la derecha. */
private val OTHER_PHONE = Rect(191f, 88f, 309f, 322f)

/** El cuerpo del candado, con el reloj en su centro. */
private val LOCK_BODY = Rect(87f, 152f, 255f, 320f)

/** El hueco que ocupa el arco del candado. */
private val SHACKLE = Rect(127f, 72f, 215f, 190f)

/** El radio de la bóveda, un aro con los puntos dentro, cuando está en un móvil. */
private const val VAULT_RADIUS = 33f

/** Cuántos puntos tiene la contraseña. */
private const val DOT_COUNT = 6

/** La separación entre los puntos de la bóveda cuando está en un móvil. */
private const val VAULT_DOT_GAP = 8.2f

/** El arco del candado: sube por la izquierda, da la vuelta y baja por la derecha. */
private val SHACKLE_PATH: Path = iconPath("M127 156V116a44 44 0 0 1 88 0v74")

/** El candado gris que queda en el otro móvil, en una cuadrícula de 24. */
private val DEAD_LOCK_PATH: Path = iconPath(
    "M7 10.5h10a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-5.5a2 2 0 0 1 2-2z" +
        "M8 10.5V8a4 4 0 0 1 8 0v2.5",
)

/**
 * # Uso
 *
 * ¿Qué sabe cada uno de los ocho campos de la primera página? Dónde está, cuándo aparece y cuándo
 * se filtra su contraseña.
 *
 * # Parámetros
 *
 * - [index]: su sitio, de 0 a 7: de izquierda a derecha y de arriba abajo.
 * - [fallOrder]: en qué orden se filtra. El 0 es el primero; los demás caen detrás, del más cercano
 *   a él al más lejano.
 * - [iconData]: el dibujo de su icono, en una cuadrícula de 24.
 */
private class IntroField(val index: Int, private val fallOrder: Int, iconData: String) {

    /** El dibujo de su icono, ya leído. */
    val icon: Path = iconPath(iconData)

    /** Su centro. */
    val center: Offset = Offset(
        x = if (index % 2 == 0) 82f else 260f,
        y = 78f + 88f * (index / 2),
    )

    /** El segundo en que aparece. El primero, enseguida; los demás, en cascada. */
    val appearsAt: Float = if (index == 0) 0f else 1.1f + 0.11f * (index - 1)

    /** El segundo en que se filtra. El primero va solo, para que se note; los demás, seguidos. */
    private val leaksAt: Float = if (fallOrder == 0) 2.5f else 2.8f + 0.09f * fallOrder

    /**
     * # Uso
     *
     * ¿Cuánto se ha puesto en rojo?
     *
     * # Parámetros
     *
     * - [moment]: el momento de la historia.
     *
     * # Return
     *
     * De 0, nada, a 1, del todo.
     */
    fun leaked(moment: IntroMoment): Float =
        moment.easeOut(REUSED_PASSWORD, leaksAt, leaksAt + 0.25f)

    /**
     * # Uso
     *
     * ¿Cuánto ha caído? Lo mismo que se ha puesto en rojo, salvo el primero, que es el que arrastra
     * a los demás y se queda en su sitio.
     *
     * # Parámetros
     *
     * - [moment]: el momento de la historia.
     *
     * # Return
     *
     * De 0, nada, a 1, del todo.
     */
    fun fallen(moment: IntroMoment): Float = if (fallOrder == 0) 0f else leaked(moment)
}

/** Los ocho sitios donde se usa la misma contraseña. */
private val FIELDS: List<IntroField> = listOf(
    // Correo
    IntroField(index = 0, fallOrder = 7, iconData = "M3 6h18v12H3zM3 7l9 6 9-6"),
    // Tienda
    IntroField(index = 1, fallOrder = 3, iconData = "M5 8h14l-1 12H6zM9 8V7a3 3 0 0 1 6 0v1"),
    // Banco
    IntroField(
        index = 2,
        fallOrder = 5,
        iconData = "M4 10l8-5 8 5zM6 10v7M10 10v7M14 10v7M18 10v7M4 19.5h16",
    ),
    // Vídeo
    IntroField(
        index = 3,
        fallOrder = 1,
        iconData = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18zM10 8.5l5.5 3.5-5.5 3.5z",
    ),
    // Mensajes
    IntroField(index = 4, fallOrder = 4, iconData = "M4 5h16v11H10l-4 4v-4H4z"),
    // Fotos: el que se filtra primero
    IntroField(
        index = 5,
        fallOrder = 0,
        iconData = "M4 8h4l2-3h4l2 3h4v11H4zM12 10a3.3 3.3 0 1 0 0 6.6a3.3 3.3 0 1 0 0 -6.6z",
    ),
    // Nube
    IntroField(
        index = 6,
        fallOrder = 6,
        iconData = "M7 18a4 4 0 0 1 -0.5 -7.97A6 6 0 0 1 18 9.5a4.3 4.3 0 0 1 -0.5 8.5z",
    ),
    // Juegos
    IntroField(
        index = 7,
        fallOrder = 2,
        iconData = "M7 8h10a4 4 0 0 1 4 4.5l-0.6 3a2.4 2.4 0 0 1 -4.3 1L14.8 15H9.2l-1.3 1.5" +
            "a2.4 2.4 0 0 1 -4.3 -1L3 12.5A4 4 0 0 1 7 8zM8 10.3v3M6.5 11.8h3M15.8 11.8h0.01",
    ),
)

/**
 * # Uso
 *
 * ¿Qué se ve en el centro de la introducción?
 *
 * Este dibujo animado, que cuenta la historia de las cuatro páginas sin cortes. En cada fotograma
 * pregunta en qué segundo está y dibuja cada pieza donde le toca, de atrás hacia delante:
 *
 * 1. Los ocho campos.
 * 2. Los dos móviles.
 * 3. El candado.
 * 4. El aro y, encima, los puntos de la contraseña.
 * 5. La copia robada.
 * 6. Las agujas del reloj.
 *
 * Cada pieza decide sola si se ve y dónde, así que aquí no hay casos por página. Solo dibuja: el
 * lector de pantalla no lee nada de aquí, porque la historia también la cuentan las frases.
 *
 * # Parámetros
 *
 * - [second]: da el segundo de la historia. Es una función para leerlo al dibujar: así, en cada
 *   fotograma solo se vuelve a dibujar este lienzo, y no la pantalla entera.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa. El dibujo conserva siempre su
 *   proporción.
 */
@Composable
fun IntroScene(second: () -> Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Canvas(modifier = modifier.aspectRatio(SCENE_WIDTH / SCENE_HEIGHT)) {
        val moment = IntroMoment(second())

        scale(scale = size.width / SCENE_WIDTH, pivot = Offset.Zero) {
            drawFields(this, moment, colors)
            drawPhones(this, moment, colors)
            drawLock(this, moment, colors)
            drawRing(this, moment, colors)
            drawDots(this, moment, colors)
            drawStolenCopy(this, moment, colors)
            drawHands(this, moment, colors)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ven los sitios donde se usa la contraseña? Como ocho campos con su icono, sin los
 * puntos, que los dibuja [drawDots]. Al filtrarse se ponen en rojo y caen un poco; en la segunda
 * página se desvanecen.
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawFields(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val leaving: Float = moment.easeOut(SINGLE_PASSWORD, 0f, 0.55f)

    for (field in FIELDS) {
        val leaked: Float = field.leaked(moment)
        val fallen: Float = field.fallen(moment)
        val appeared: Float =
            moment.easeOut(REUSED_PASSWORD, field.appearsAt, field.appearsAt + 0.35f)
        val opacity: Float = appeared * (1f - 0.35f * fallen) * (1f - leaving)
        if (opacity == 0f) continue

        // 162 de ancho por 72 de alto, alrededor de su centro.
        val box = Rect(
            topLeft = field.center + Offset(-81f, -36f + 4f * fallen),
            bottomRight = field.center + Offset(81f, 36f + 4f * fallen),
        )

        // 1. El campo y su borde.
        canvas.drawRoundRect(
            color = colors.surface,
            topLeft = box.topLeft,
            size = box.size,
            cornerRadius = CornerRadius(20f),
            alpha = opacity,
        )
        canvas.drawRoundRect(
            color = lerp(colors.outlineVariant, colors.error, leaked),
            topLeft = box.topLeft,
            size = box.size,
            cornerRadius = CornerRadius(20f),
            alpha = opacity,
            style = Stroke(1.5f),
        )

        // 2. El icono, a la izquierda.
        canvas.withTransform({
            translate(left = box.left + 19f, top = box.top + 25f)
            scale(scaleX = 0.92f, scaleY = 0.92f, pivot = Offset.Zero)
        }) {
            drawPath(
                path = field.icon,
                color = lerp(colors.outline, colors.error, leaked),
                alpha = opacity,
                style = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Dónde están los puntos de la contraseña? Son las piezas que unen toda la historia:
 *
 * 1. En la primera página se escriben en el primer campo y se copian en los demás.
 * 2. En la segunda, los de los ocho campos se juntan en una sola línea, dentro del aro.
 * 3. Desde ahí van siempre con el aro, donde los pone [dotInRing].
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawDots(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val source: IntroField = FIELDS.first()
    val radiusInRing: Float = lerp(5.5f, 2.5f, moment.easeInOut(STOLEN_VAULT, 0f, 0.85f))

    for (field in FIELDS) {
        val isSource: Boolean = field.index == source.index
        val fallen: Float = field.fallen(moment)

        // Cuánto se han juntado en el centro. Cada campo sale un poco después que el anterior.
        val gatheringAt: Float = 0.1f + 0.05f * field.index
        val gathered: Float =
            moment.easeInOut(SINGLE_PASSWORD, gatheringAt, gatheringAt + 0.85f)

        // Ya juntos, ocho líneas en el mismo sitio sobran: solo se queda la del primer campo.
        val merged: Float = if (isSource) 0f else moment.linear(SINGLE_PASSWORD, 1.3f, 1.5f)
        val opacity: Float = lerp(1f - 0.25f * fallen, 1f, gathered) * (1f - merged)
        if (opacity == 0f) continue

        // Cuánto se han separado del primer campo, del que se copian.
        val copied: Float = if (isSource) {
            1f
        } else {
            moment.easeInOut(REUSED_PASSWORD, field.appearsAt, field.appearsAt + 0.55f)
        }
        val fieldCenter: Offset =
            lerp(source.center, field.center, copied) + Offset(0f, 4f * fallen)
        val color = lerp(colors.onBackground, colors.error, field.leaked(moment) * (1f - gathered))

        for (dot in 0 until DOT_COUNT) {
            // En el primer campo se escriben uno a uno; en los demás aparecen todos a la vez.
            val typed: Float = if (isSource) {
                moment.easeOut(REUSED_PASSWORD, 0.4f + 0.09f * dot, 0.52f + 0.09f * dot)
            } else {
                moment.linear(REUSED_PASSWORD, field.appearsAt, field.appearsAt + 0.1f)
            }
            val inField: Offset = fieldCenter + Offset(-20f + 15f * dot, 0f)

            canvas.drawCircle(
                color = color,
                radius = lerp(4f * typed, radiusInRing, gathered),
                center = lerp(inField, dotInRing(moment, dot), gathered),
                alpha = opacity,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el aro que guarda la contraseña? Como una línea de metal que se dibuja sola alrededor
 * de los puntos, en la segunda página. Después cambia de sitio y de tamaño, como dice [ringAt].
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawRing(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val drawn: Float = moment.easeInOut(SINGLE_PASSWORD, 1.05f, 2.2f)
    if (drawn == 0f) return

    val ring: Rect = ringAt(moment)
    canvas.drawArc(
        brush = metal(ring, colors),
        startAngle = 0f,
        sweepAngle = 360f * drawn,
        useCenter = false,
        topLeft = ring.topLeft,
        size = ring.size,
        style = Stroke(width = 2.5f, cap = StrokeCap.Round),
    )
}

/**
 * # Uso
 *
 * ¿Dónde pasa el robo? Entre estos dos móviles, que solo salen en la tercera página: el tuyo, de
 * metal, y el otro, con el borde discontinuo.
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawPhones(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val corner = CornerRadius(26f)

    // El tuyo.
    val myOpacity: Float =
        moment.easeOut(STOLEN_VAULT, 0.4f, 0.95f) * (1f - moment.easeOut(NEW_LOCK, 0.05f, 0.45f))
    canvas.drawRoundRect(
        color = colors.surface,
        topLeft = MY_PHONE.topLeft,
        size = MY_PHONE.size,
        cornerRadius = corner,
        alpha = myOpacity,
    )
    canvas.drawRoundRect(
        brush = metal(MY_PHONE, colors),
        topLeft = MY_PHONE.topLeft,
        size = MY_PHONE.size,
        cornerRadius = corner,
        alpha = myOpacity,
        style = Stroke(2f),
    )
    canvas.drawLine(
        color = colors.outline,
        start = MY_PHONE.topCenter + Offset(-8f, 16f),
        end = MY_PHONE.topCenter + Offset(8f, 16f),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round,
        alpha = myOpacity,
    )

    // El otro.
    val otherOpacity: Float =
        moment.easeOut(STOLEN_VAULT, 0.75f, 1.3f) * (1f - moment.easeOut(NEW_LOCK, 0f, 0.35f))
    canvas.drawRoundRect(
        color = colors.outlineVariant,
        topLeft = OTHER_PHONE.topLeft,
        size = OTHER_PHONE.size,
        cornerRadius = corner,
        alpha = otherOpacity,
        style = Stroke(
            width = 1.8f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f)),
        ),
    )
    canvas.drawLine(
        color = colors.outlineVariant,
        start = OTHER_PHONE.topCenter + Offset(-8f, 16f),
        end = OTHER_PHONE.topCenter + Offset(8f, 16f),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round,
        alpha = otherOpacity,
    )
}

/**
 * # Uso
 *
 * ¿Qué pasa si alguien se lleva la bóveda? Lo cuenta esta copia, en la tercera página:
 *
 * 1. Sale de tu móvil y llega al otro por un camino curvo.
 * 2. Tiembla, porque intenta abrirse y no puede.
 * 3. Se apaga: el metal y los puntos dejan su sitio a un candado gris.
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawStolenCopy(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val opacity: Float =
        moment.linear(STOLEN_VAULT, 1.3f, 1.4f) * (1f - moment.easeOut(NEW_LOCK, 0f, 0.35f))
    if (opacity == 0f) return

    // 1. El viaje, con su curva hacia arriba.
    val trip: Float = moment.easeInOut(STOLEN_VAULT, 1.3f, 2.15f)
    val rise: Float = 28f * sin(trip * PI.toFloat())

    // 2. El temblor: tres idas y vueltas, cada vez más cortas.
    val trying: Float = moment.linear(STOLEN_VAULT, 2.25f, 2.9f)
    val shake: Float = 5f * sin(trying * 6f * PI.toFloat()) * (1f - trying)

    val center: Offset =
        lerp(MY_PHONE.center, OTHER_PHONE.center, trip) + Offset(shake, -rise)
    val copy = Rect(center, VAULT_RADIUS)

    // 3. Lo que se apaga y lo que queda.
    val dead: Float = moment.easeOut(STOLEN_VAULT, 2.85f, 3.3f)
    val aliveOpacity: Float = opacity * (1f - dead)
    val deadOpacity: Float = opacity * dead

    canvas.drawCircle(
        color = colors.surface,
        radius = VAULT_RADIUS,
        center = center,
        alpha = aliveOpacity,
    )
    canvas.drawCircle(
        brush = metal(copy, colors),
        radius = VAULT_RADIUS,
        center = center,
        alpha = aliveOpacity,
        style = Stroke(2.5f),
    )
    for (dot in 0 until DOT_COUNT) {
        canvas.drawCircle(
            color = colors.onBackground,
            radius = 2.5f,
            center = dotInLine(center, VAULT_DOT_GAP, dot),
            alpha = aliveOpacity,
        )
    }

    canvas.drawCircle(
        color = colors.outlineVariant,
        radius = VAULT_RADIUS,
        center = center,
        alpha = deadOpacity,
        style = Stroke(2.5f),
    )
    canvas.translate(left = center.x - 12f, top = center.y - 12f) {
        drawPath(
            path = DEAD_LOCK_PATH,
            color = colors.outline,
            alpha = deadOpacity,
            style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se convierte la bóveda en un candado? En la última página, alrededor del aro se dibujan
 * solos el cuerpo y el arco. Cuando el reloj marca las tres, el arco se levanta y sale una onda.
 *
 * Es provisional: cambiará cuando el logo esté rehecho.
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawLock(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val bodyDrawn: Float = moment.easeInOut(NEW_LOCK, 0.65f, 1.35f)
    if (bodyDrawn == 0f) return

    // 1. La onda, detrás de todo.
    val wave: Float = moment.easeOut(NEW_LOCK, 2.7f, 3.45f)
    if (wave > 0f) {
        canvas.drawCircle(
            color = colors.primary,
            radius = lerp(50f, 150f, wave),
            center = LOCK_BODY.center,
            alpha = 0.4f * (1f - moment.linear(NEW_LOCK, 2.7f, 3.45f)),
            style = Stroke(1.5f),
        )
    }

    // 2. El arco. Al abrirse sube y gira sobre su lado derecho.
    val shackleDrawn: Float = moment.easeInOut(NEW_LOCK, 0.95f, 1.5f)
    val opened: Float = moment.easeOut(NEW_LOCK, 2.7f, 3.1f)
    if (shackleDrawn > 0f) {
        canvas.withTransform({
            translate(top = -10f * opened)
            rotate(degrees = 20f * opened, pivot = Offset(SHACKLE.right, 156f))
        }) {
            drawPath(
                path = SHACKLE_PATH,
                brush = metal(SHACKLE, colors),
                style = partialStroke(width = 7f, length = 253f, drawn = shackleDrawn),
            )
        }
    }

    // 3. El cuerpo, con relleno para tapar el arco que queda dentro.
    canvas.drawRoundRect(
        color = colors.background,
        topLeft = LOCK_BODY.topLeft,
        size = LOCK_BODY.size,
        cornerRadius = CornerRadius(48f),
    )
    canvas.drawRoundRect(
        brush = metal(LOCK_BODY, colors),
        topLeft = LOCK_BODY.topLeft,
        size = LOCK_BODY.size,
        cornerRadius = CornerRadius(48f),
        style = partialStroke(width = 4f, length = 590f, drawn = bodyDrawn),
    )
}

/**
 * # Uso
 *
 * ¿Qué hora marca el candado? Estas dos agujas van de las doce a las tres: el minutero da tres
 * vueltas mientras la aguja de las horas da un cuarto.
 *
 * # Parámetros
 *
 * - [canvas]: donde se dibuja.
 * - [moment]: el momento de la historia.
 * - [colors]: los colores del tema.
 */
private fun drawHands(canvas: DrawScope, moment: IntroMoment, colors: ColorScheme) {
    val opacity: Float = moment.easeOut(NEW_LOCK, 1.3f, 1.55f)
    if (opacity == 0f) return

    val center: Offset = LOCK_BODY.center
    val turned: Float = moment.easeInOut(NEW_LOCK, 1.5f, 2.6f)

    canvas.rotate(degrees = 90f * turned, pivot = center) {
        drawLine(
            color = colors.primary,
            start = center,
            end = center - Offset(0f, 19f),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
            alpha = opacity,
        )
    }
    canvas.rotate(degrees = 3f * 360f * turned, pivot = center) {
        drawLine(
            color = colors.primary,
            start = center,
            end = center - Offset(0f, 28f),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
            alpha = opacity,
        )
    }
    canvas.drawCircle(color = colors.primary, radius = 4f, center = center, alpha = opacity)
}

/**
 * # Uso
 *
 * ¿Dónde está el aro y qué tamaño tiene? En la segunda página, grande y en el centro; en la
 * tercera, pequeño y dentro de tu móvil; en la cuarta es la esfera del reloj.
 *
 * # Parámetros
 *
 * - [moment]: el momento de la historia.
 *
 * # Return
 *
 * El cuadrado que lo encierra.
 */
private fun ringAt(moment: IntroMoment): Rect {
    val toPhone: Float = moment.easeInOut(STOLEN_VAULT, 0f, 0.85f)
    val toClock: Float = moment.easeInOut(NEW_LOCK, 0f, 0.8f)

    return Rect(
        center = lerp(
            lerp(SCENE_CENTER, MY_PHONE.center, toPhone),
            LOCK_BODY.center,
            toClock,
        ),
        radius = lerp(lerp(96f, VAULT_RADIUS, toPhone), 50f, toClock),
    )
}

/**
 * # Uso
 *
 * ¿Dónde va un punto de la contraseña dentro del aro? En una línea que pasa por su centro y, en la
 * última página, repartido por la esfera del reloj, uno cada dos horas.
 *
 * # Parámetros
 *
 * - [moment]: el momento de la historia.
 * - [dot]: qué punto, de 0 a 5.
 *
 * # Return
 *
 * El centro del punto.
 */
private fun dotInRing(moment: IntroMoment, dot: Int): Offset {
    val ring: Rect = ringAt(moment)

    val gap: Float = lerp(20f, VAULT_DOT_GAP, moment.easeInOut(STOLEN_VAULT, 0f, 0.85f))
    val inLine: Offset = dotInLine(ring.center, gap, dot)

    // Las doce están arriba, un cuarto de vuelta antes de donde empiezan a contar el seno y el
    // coseno.
    val angle: Float = (60f * dot - 90f) * PI.toFloat() / 180f
    val onClock: Offset = ring.center + Offset(cos(angle), sin(angle)) * 38f

    return lerp(inLine, onClock, moment.easeInOut(NEW_LOCK, 0f, 0.8f))
}

/**
 * # Uso
 *
 * ¿Dónde va un punto de la contraseña cuando los seis están en fila?
 *
 * # Parámetros
 *
 * - [center]: el centro de la fila.
 * - [gap]: la separación entre un punto y el siguiente.
 * - [dot]: qué punto, de 0 a 5.
 *
 * # Return
 *
 * El centro del punto.
 */
private fun dotInLine(center: Offset, gap: Float, dot: Int): Offset =
    center + Offset((dot - (DOT_COUNT - 1) / 2f) * gap, 0f)

/**
 * # Uso
 *
 * ¿Cómo se pinta algo para que parezca de metal? Con este degradado, gris en las esquinas y con un
 * brillo claro casi en el centro.
 *
 * # Parámetros
 *
 * - [bounds]: el cuadrado que ocupa la pieza. El brillo la cruza de una esquina a la otra.
 * - [colors]: los colores del tema.
 *
 * # Return
 *
 * El degradado, listo para dibujar con él.
 */
private fun metal(bounds: Rect, colors: ColorScheme): Brush = Brush.linearGradient(
    0f to colors.outline,
    0.45f to colors.onBackground,
    1f to colors.outline,
    start = bounds.topLeft,
    end = bounds.bottomRight,
)

/**
 * # Uso
 *
 * ¿Cómo se dibuja una línea poco a poco, como si la trazara un lápiz? Con una línea discontinua de
 * un solo trozo: el trozo es lo que ya se ha trazado y el hueco, todo lo que falta.
 *
 * # Parámetros
 *
 * - [width]: el grosor de la línea.
 * - [length]: lo que mide la línea entera.
 * - [drawn]: cuánto se ha trazado, de 0 a 1.
 *
 * # Return
 *
 * El trazo, listo para dibujar con él.
 */
private fun partialStroke(width: Float, length: Float, drawn: Float): Stroke = Stroke(
    width = width,
    cap = StrokeCap.Round,
    pathEffect = if (drawn < 1f) {
        PathEffect.dashPathEffect(floatArrayOf(length * drawn, length))
    } else {
        null
    },
)

/**
 * # Uso
 *
 * ¿Cómo se pasa a Compose un dibujo escrito como en un SVG?
 *
 * # Parámetros
 *
 * - [data]: el dibujo, con las mismas letras que el `pathData` de los iconos de `res/drawable`.
 *
 * # Return
 *
 * El dibujo, listo para pintarlo.
 */
private fun iconPath(data: String): Path = PathParser().parsePathString(data).toPath()

/**
 * # Uso
 *
 * ¿Con qué páginas se dibujan las vistas previas de la introducción? Con las cuatro, una por cada
 * vista previa.
 */
class IntroPages : CollectionPreviewParameterProvider<IntroPage>(IntroPage.entries)

/**
 * # Uso
 *
 * ¿Cómo queda el dibujo al acabar cada página? Esta vista previa lo dibuja cuatro veces en Android
 * Studio.
 *
 * # Parámetros
 *
 * - [page]: la página que se dibuja, terminada.
 */
@Preview(widthDp = 342)
@Composable
private fun IntroScenePreview(@PreviewParameter(IntroPages::class) page: IntroPage) {
    PassClockTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            IntroScene(second = { page.end }, modifier = Modifier.fillMaxWidth())
        }
    }
}
