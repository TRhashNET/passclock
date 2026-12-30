package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué forma tienen las filas que se pueden tocar en la bóveda? Esta: un cuadrado a la izquierda,
 * un título, una línea gris debajo y, si hace falta, algo a la derecha. La usan las filas de la
 * lista y las opciones de «¿Qué quieres guardar?».
 *
 * El título y la línea gris se cortan con «…» si no caben. El cuadrado es decorativo
 * para el lector de pantalla, que lee el título y la línea gris: ya dicen qué es la fila.
 *
 * # Parámetros
 *
 * - [title]: el texto principal de la fila.
 * - [subtitle]: la línea gris de debajo.
 * - [onClick]: se llama al tocar la fila.
 * - [tile]: el cuadrado de la izquierda.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [enabled]: si se puede tocar. Por defecto, sí.
 * - [trailing]: lo que va a la derecha, como la flecha de la lista; sin él, nada.
 * - [maxSubtitleLines]: cuántas líneas puede ocupar la gris. En una lista, una; en una fila suelta
 *   puede ocupar más, para que no se corte.
 */
@Composable
fun TileRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tile: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    maxSubtitleLines: Int = 1,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Las esquinas redondeadas recortan también el resaltado que sale al tocarla.
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.clearAndSetSemantics {}) {
            tile()
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                // Acero, como el texto secundario de las filas del boceto.
                color = MaterialTheme.colorScheme.outline,
                maxLines = maxSubtitleLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve una fila con un icono a la izquierda y la flecha a la derecha? Esta vista previa la
 * dibuja en Android Studio con una cuenta de prueba.
 */
@Preview
@Composable
private fun TileRowPreview() {
    PassClockTheme {
        TileRow(
            title = "Correo personal",
            subtitle = "correo.ejemplo · usuario@correo.ejemplo",
            onClick = {},
            tile = {
                IconTile(size = 42.dp) {
                    Icon(painter = painterResource(R.drawable.icon_account), contentDescription = null)
                }
            },
            trailing = {
                Icon(painter = painterResource(R.drawable.icon_chevron_right), contentDescription = null)
            },
        )
    }
}
