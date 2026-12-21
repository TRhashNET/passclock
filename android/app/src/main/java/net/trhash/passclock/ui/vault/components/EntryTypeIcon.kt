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
import net.trhash.passclock.ui.vault.VaultEntryType

/**
 * # Uso
 *
 * ¿Cuánto color del tipo lleva el fondo de su cuadrado? Un 16 %: lo justo para teñirlo sin que
 * el icono, que va en el color entero, deje de destacar.
 */
private const val TINT_ALPHA = 0.16f

/**
 * # Uso
 *
 * ¿Cómo se reconoce de un vistazo el tipo de una entrada? Por este icono: el del tipo, en su
 * cuadrado, teñido con su color (el fondo con un poco del color y el icono en el color entero).
 *
 * Lo usan «¿Qué quieres guardar?», la cabecera del formulario y la del detalle. Es decorativo: el
 * nombre del tipo siempre va escrito al lado.
 *
 * # Parámetros
 *
 * - [entryType]: el tipo cuyo icono y color se dibujan.
 * - [size]: el lado del cuadrado.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun EntryTypeIcon(entryType: VaultEntryType, size: Dp, modifier: Modifier = Modifier) {
    IconTile(
        size = size,
        modifier = modifier,
        containerColor = entryType.color.copy(alpha = TINT_ALPHA),
        contentColor = entryType.color,
    ) {
        Icon(
            painter = painterResource(entryType.icon),
            contentDescription = null,
            // El icono ocupa la mitad del cuadrado, como en el boceto.
            modifier = Modifier.size(size / 2),
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el icono del tipo «Cuenta»? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun EntryTypeIconPreview() {
    PassClockTheme {
        EntryTypeIcon(entryType = VaultEntryType.ACCOUNT, size = 44.dp)
    }
}
