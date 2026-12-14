package net.trhash.passclock.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp

/**
 * # Uso
 *
 * ¿Cómo se pone un icono a la izquierda del texto de un botón? Con este componente, que va dentro
 * del botón, justo antes de su texto, con el tamaño y la separación que recomienda Material.
 *
 * Es decorativo: el texto del botón ya dice qué hace, así que el lector de pantalla no lo anuncia.
 * Toma el color del botón, también cuando está desactivado.
 *
 * # Parámetros
 *
 * - [icon]: el icono, uno de los de `res/drawable`.
 * - [size]: el tamaño del icono; por defecto, el que Material da a los iconos de botón (18 dp).
 */
@Composable
fun ButtonIcon(@DrawableRes icon: Int, size: Dp = ButtonDefaults.IconSize) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(size),
    )
    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
}
