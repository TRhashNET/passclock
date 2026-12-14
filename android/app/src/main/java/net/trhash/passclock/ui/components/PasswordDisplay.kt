package net.trhash.passclock.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/**
 * # Uso
 *
 * ¿De cuántos caracteres son los grupos en que se parte una contraseña? De 4. Así es más fácil de
 * leer y de comparar, y las líneas se cortan entre grupos, nunca en medio de uno.
 */
private const val GROUP_SIZE = 4

/**
 * # Uso
 *
 * ¿Qué se ve en lugar de cada carácter mientras la contraseña está oculta? Este punto.
 */
private const val MASK_CHAR = '•'

/**
 * # Uso
 *
 * ¿Cómo se escribe una contraseña en pantalla? Como la arma esta función: en grupos de
 * [GROUP_SIZE] separados por un espacio.
 *
 * A la vista, cada carácter va en el color de su tipo: letras, números o símbolos. Los símbolos van
 * en acero y no en rojo, para que el rojo solo signifique aviso. Oculta, cada carácter se cambia
 * por [MASK_CHAR], con los mismos grupos.
 *
 * # Parámetros
 *
 * - [password]: la contraseña.
 * - [isVisible]: si se escribe a la vista o con puntos.
 * - [letterColor]: el color de las letras.
 * - [digitColor]: el color de los números.
 * - [symbolColor]: el color de los símbolos.
 *
 * # Return
 *
 * El texto con sus colores, listo para un `Text`.
 */
fun passwordDisplay(
    password: String,
    isVisible: Boolean,
    letterColor: Color,
    digitColor: Color,
    symbolColor: Color,
): AnnotatedString = buildAnnotatedString {
    password.forEachIndexed { index, char ->
        if (index > 0 && index % GROUP_SIZE == 0) {
            append(' ')
        }
        if (isVisible) {
            val color = when {
                char.isLetter() -> letterColor
                char.isDigit() -> digitColor
                else -> symbolColor
            }
            withStyle(SpanStyle(color = color)) { append(char) }
        } else {
            append(MASK_CHAR)
        }
    }
}
