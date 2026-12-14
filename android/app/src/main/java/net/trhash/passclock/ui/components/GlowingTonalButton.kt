package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se señala cuál es el siguiente paso con un botón relleno? Con este botón tonal: mientras
 * [isGlowing] es `true`, el brillo de [glowBorder] recorre su borde sin parar. Con [isGlowing] en
 * `false` es un botón tonal normal, sin borde. En el generador, el que brilla es «Copiar».
 *
 * El brillo se pide dentro de este botón a propósito: redibuja el botón en cada fotograma, y si se
 * pidiera en la pantalla, redibujaría la pantalla entera.
 *
 * # Parámetros
 *
 * - [onClick]: se llama al pulsar el botón.
 * - [isGlowing]: si el borde brilla.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [enabled]: si se puede pulsar; desactivado, se ve apagado.
 * - [content]: lo que va dentro del botón, normalmente un icono y un texto.
 */
@Composable
fun GlowingTonalButton(
    onClick: () -> Unit,
    isGlowing: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        border = if (isGlowing) glowBorder() else null,
        content = content,
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve el botón mientras brilla? Esta vista previa lo dibuja en Android Studio. Para ver el
 * brillo moverse, hay que pulsar el modo interactivo (Start Interactive Mode) encima de la vista
 * previa.
 */
@Preview
@Composable
private fun GlowingTonalButtonPreview() {
    PassClockTheme {
        GlowingTonalButton(onClick = {}, isGlowing = true) {
            Text(text = "Copiar")
        }
    }
}
