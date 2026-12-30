package net.trhash.passclock.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se muestra un error dentro de una pantalla que sigue sirviendo?
 *
 * En esta tarjeta: el símbolo de error en rojo, al lado qué ha pasado y, debajo, qué puede hacer la
 * persona. En el generador ocupa el lugar de la contraseña cuando el núcleo no pudo generarla; en la
 * bóveda, el de la lista o el del detalle cuando el puente falla.
 *
 * El rojo se queda en el símbolo y en el borde. El texto va en los colores normales, porque un
 * párrafo entero en rojo cuesta leerlo. La forma la pone [MessageCard].
 *
 * Si el error no deja nada más que hacer en la pantalla, se usa [MessageScreen].
 *
 * # Parámetros
 *
 * - [message]: qué ha pasado.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [detail]: qué puede hacer la persona, en un párrafo justificado. Sin él, solo se ve [message].
 * - [action]: el botón que lo soluciona, si lo hay. Va debajo de los textos.
 */
@Composable
fun ErrorCard(
    message: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    MessageCard(
        icon = R.drawable.icon_error,
        iconColor = MaterialTheme.colorScheme.error,
        message = message,
        modifier = modifier,
        detail = detail,
        action = action,
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta con un solo texto? Esta vista previa la dibuja en Android Studio con uno de
 * los mensajes del generador.
 */
@Preview(widthDp = 342)
@Composable
private fun ErrorCardPreview() {
    PassClockTheme {
        ErrorCard(message = "El sistema no pudo generar la contraseña. Intenta de nuevo.")
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta cuando además dice qué hacer? Esta vista previa la dibuja en Android Studio
 * con el mensaje de la bóveda que no se pudo abrir.
 */
@Preview(widthDp = 342)
@Composable
private fun ErrorCardDetailPreview() {
    PassClockTheme {
        ErrorCard(
            message = "No fue posible abrir la bóveda, no es tu culpa.",
            detail = "Por favor, inténtalo nuevamente. Si el problema persiste, por favor, reinicia " +
                "el móvil.",
        )
    }
}
