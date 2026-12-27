package net.trhash.passclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
 * párrafo entero en rojo cuesta leerlo. El lector de pantalla lee la tarjeta en cuanto aparece.
 *
 * Si el error no deja nada más que hacer en la pantalla, se usa [MessageScreen].
 *
 * # Parámetros
 *
 * - [message]: qué ha pasado.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [detail]: qué puede hacer la persona, en un párrafo justificado. Sin él, solo se ve [message].
 */
@Composable
fun ErrorCard(message: String, modifier: Modifier = Modifier, detail: String? = null) {
    val colors = MaterialTheme.colorScheme

    // El rojo de los errores, y el mismo rojo casi transparente para el borde y el círculo.
    val errorColor: Color = colors.onErrorContainer

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.errorContainer,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, errorColor.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = errorColor.copy(alpha = 0.14f),
                    contentColor = errorColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_error),
                            // Decorativo: el lector de pantalla ya lee el mensaje.
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    text = message,
                    fontWeight = FontWeight.SemiBold,
                    // Heading reparte las palabras entre las líneas, para que la última no se quede
                    // con una sola.
                    style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading),
                )
            }

            if (detail != null) {
                Text(
                    text = detail,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Justify,
                    // Al justificar, partir las palabras al final de la línea evita huecos grandes.
                    // Se parten con las reglas del castellano, aunque el móvil esté en otro idioma.
                    style = MaterialTheme.typography.bodyMedium.copy(
                        localeList = LocaleList("es"),
                        lineBreak = LineBreak.Paragraph,
                        hyphens = Hyphens.Auto,
                    ),
                )
            }
        }
    }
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
