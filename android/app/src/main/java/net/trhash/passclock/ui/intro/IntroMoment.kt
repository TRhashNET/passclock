package net.trhash.passclock.ui.intro

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutCubic

/**
 * # Uso
 *
 * ¿Cómo sabe cada pieza del dibujo dónde tiene que estar?
 *
 * Se lo pregunta a este momento, que es un segundo concreto de la historia. La pieza dice entre qué
 * dos segundos se mueve, y el momento le contesta cuánto ha avanzado: 0 si todavía no ha empezado,
 * 1 si ya terminó y un número intermedio mientras se mueve.
 *
 * Las tres funciones contestan lo mismo y solo cambia el ritmo: [linear], [easeOut] y [easeInOut].
 *
 * # Parámetros
 *
 * - [second]: el segundo de la historia, contado desde el principio de la primera página.
 */
class IntroMoment(private val second: Float) {

    /**
     * # Uso
     *
     * ¿Cuánto ha avanzado un movimiento que va siempre a la misma velocidad?
     *
     * # Parámetros
     *
     * - [page]: la página en la que ocurre.
     * - [from]: en qué segundo de esa página empieza.
     * - [to]: en qué segundo de esa página termina.
     *
     * # Return
     *
     * De 0, sin empezar, a 1, terminado.
     */
    fun linear(page: IntroPage, from: Float, to: Float): Float {
        val elapsed: Float = second - page.start - from
        return (elapsed / (to - from)).coerceIn(0f, 1f)
    }

    /**
     * # Uso
     *
     * ¿Cuánto ha avanzado un movimiento que empieza rápido y frena al llegar? Es el ritmo de lo que
     * aparece.
     *
     * # Parámetros
     *
     * - [page]: la página en la que ocurre.
     * - [from]: en qué segundo de esa página empieza.
     * - [to]: en qué segundo de esa página termina.
     *
     * # Return
     *
     * De 0, sin empezar, a 1, terminado.
     */
    fun easeOut(page: IntroPage, from: Float, to: Float): Float =
        EaseOutCubic.transform(linear(page, from, to))

    /**
     * # Uso
     *
     * ¿Cuánto ha avanzado un movimiento que arranca despacio y también frena al llegar? Es el ritmo
     * de lo que viaja de un sitio a otro.
     *
     * # Parámetros
     *
     * - [page]: la página en la que ocurre.
     * - [from]: en qué segundo de esa página empieza.
     * - [to]: en qué segundo de esa página termina.
     *
     * # Return
     *
     * De 0, sin empezar, a 1, terminado.
     */
    fun easeInOut(page: IntroPage, from: Float, to: Float): Float =
        EaseInOutCubic.transform(linear(page, from, to))
}
