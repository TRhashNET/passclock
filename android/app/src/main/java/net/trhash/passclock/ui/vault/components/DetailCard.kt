package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se agrupan los campos en el detalle de una entrada? En esta tarjeta redondeada: una para
 * sus datos, otra para sus secretos y otra para sus notas. Los campos van uno debajo de otro,
 * separados con [DetailCardDivider].
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [content]: los campos de la tarjeta.
 */
@Composable
fun DetailCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        // El color del texto, explícito. Material lo deduce buscando qué papel del tema tiene el
        // color del fondo, y en PassClock el fondo de la tarjeta (Steel800) es también el del papel
        // de error: sin esto, los textos salen en el rojo de los errores.
        contentColor = colors.onSurface,
        // El borde del boceto: el pavonado, un poco más claro que la tarjeta. Es el mismo borde
        // discreto de los campos de texto.
        border = BorderStroke(1.dp, colors.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp), content = content)
    }
}

/**
 * # Uso
 *
 * ¿Qué separa dos campos dentro de una [DetailCard]? Esta línea, del mismo color que el borde de la
 * tarjeta.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun DetailCardDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.surfaceVariant,
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve una tarjeta del detalle con dos campos? Esta vista previa la dibuja en Android Studio
 * con una cuenta de prueba.
 */
@Preview
@Composable
private fun DetailCardPreview() {
    PassClockTheme {
        DetailCard {
            DetailField(label = "Servicio", value = "correo.ejemplo")
            DetailCardDivider()
            DetailField(label = "Usuario", value = "usuario@correo.ejemplo")
        }
    }
}
