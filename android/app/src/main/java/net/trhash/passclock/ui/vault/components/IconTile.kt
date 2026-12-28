package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué es el cuadrado redondeado que va a la izquierda de una entrada o de un tipo? Este
 * componente: dibuja el cuadrado y pone en su centro lo que le pase quien lo usa. En la lista lleva
 * la inicial de la entrada; en «¿Qué quieres guardar?» y en el detalle, el icono del tipo.
 *
 * Por defecto es gris pavonado. Las esquinas crecen con el cuadrado (un tercio del lado), para que
 * se vea igual de redondeado en todos los tamaños.
 *
 * # Parámetros
 *
 * - [size]: el lado del cuadrado.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [containerColor]: el color del fondo; por defecto, el pavonado del tema.
 * - [contentColor]: el color de lo que va dentro; por defecto, la plata del texto secundario.
 * - [content]: lo que se dibuja en el centro.
 */
@Composable
fun IconTile(
    size: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size / 3),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el cuadrado con una inicial, como en la lista? Esta vista previa lo dibuja en
 * Android Studio.
 */
@Preview
@Composable
private fun IconTileInitialPreview() {
    PassClockTheme {
        IconTile(size = 42.dp) {
            Text(text = "C", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el cuadrado con un icono? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun IconTileIconPreview() {
    PassClockTheme {
        IconTile(size = 44.dp) {
            Icon(painter = painterResource(R.drawable.icon_account), contentDescription = null)
        }
    }
}
