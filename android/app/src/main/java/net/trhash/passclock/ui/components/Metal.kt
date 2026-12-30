package net.trhash.passclock.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush

/**
 * # Uso
 *
 * ¿Cómo se pinta algo para que parezca de metal? Con este degradado, gris en las esquinas y con un
 * brillo claro casi en el centro. Lo llevan los dibujos de la introducción y el aro de la huella.
 *
 * # Parámetros
 *
 * - [bounds]: el cuadrado que ocupa la pieza. El brillo la cruza de una esquina a la otra. Sin él,
 *   es todo lo que se pinte, sin tener que medirlo antes.
 * - [colors]: los colores del tema.
 *
 * # Return
 *
 * El degradado, listo para dibujar con él.
 */
fun metal(
    bounds: Rect = Rect(Offset.Zero, Offset.Infinite),
    colors: ColorScheme,
): Brush = Brush.linearGradient(
    0f to colors.outline,
    0.45f to colors.onBackground,
    1f to colors.outline,
    start = bounds.topLeft,
    end = bounds.bottomRight,
)
