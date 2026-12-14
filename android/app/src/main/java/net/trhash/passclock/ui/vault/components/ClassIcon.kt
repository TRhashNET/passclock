package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.ItemClass

/**
 * # Uso
 *
 * ¿Cuánto color de la clase lleva el fondo de su cuadrado? Un 16 %: lo justo para teñirlo sin que
 * el icono, que va en el color entero, deje de destacar.
 */
private const val TINT_ALPHA = 0.16f

/**
 * # Uso
 *
 * ¿Cómo se reconoce de un vistazo la clase de un elemento? Por este icono: el de la clase, en su
 * cuadrado, teñido con su color (el fondo con un poco del color y el icono en el color entero).
 *
 * Lo usan «¿Qué quieres guardar?», la cabecera del formulario y la del detalle. Es decorativo: el
 * nombre de la clase siempre va escrito al lado.
 *
 * # Parámetros
 *
 * - [itemClass]: la clase cuyo icono y color se dibujan.
 * - [size]: el lado del cuadrado.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun ClassIcon(itemClass: ItemClass, size: Dp, modifier: Modifier = Modifier) {
    IconTile(
        size = size,
        modifier = modifier,
        containerColor = itemClass.color.copy(alpha = TINT_ALPHA),
        contentColor = itemClass.color,
    ) {
        Icon(
            painter = painterResource(itemClass.icon),
            contentDescription = null,
            // El icono ocupa la mitad del cuadrado, como en el boceto.
            modifier = Modifier.size(size / 2),
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el icono de la clase «Cuenta»? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun ClassIconPreview() {
    PassClockTheme {
        ClassIcon(itemClass = ItemClass.ACCOUNT, size = 44.dp)
    }
}
