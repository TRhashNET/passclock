package net.trhash.passclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se le avisa a la persona de que algo salió bien, como «Contraseña copiada» o «Cuenta
 * guardada»? Con este aviso: un mensaje corto con el icono de información en azul, sobre una
 * tarjeta oscura con borde, como los avisos del boceto.
 *
 * Solo dibuja el aviso: cuándo aparece y cuánto dura lo decide la pantalla que lo muestra.
 *
 * # Parámetros
 *
 * - [message]: el texto del aviso.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [isJustified]: si el texto va justificado, para los avisos que son un párrafo entero.
 */
@Composable
fun InfoNotice(
    message: String,
    modifier: Modifier = Modifier,
    isJustified: Boolean = false,
) {
    val textStyle: TextStyle = MaterialTheme.typography.bodyMedium

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.icon_info),
                // Decorativo: el lector de pantalla ya lee el mensaje completo.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text = message,
                // Todo el ancho que deja el icono, para que el justificado llegue hasta el borde.
                modifier = Modifier.weight(1f),
                style = if (isJustified) justifiedText(textStyle) else textStyle,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un aviso? Esta vista previa lo dibuja en Android Studio con un mensaje de prueba.
 */
@Preview
@Composable
private fun InfoNoticePreview() {
    PassClockTheme {
        InfoNotice(message = "Contraseña nueva lista. No hace falta verla: cópiala con «Copiar».")
    }
}
