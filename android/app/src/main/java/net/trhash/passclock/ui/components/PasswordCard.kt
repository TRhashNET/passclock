package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se muestra la contraseña que acaba de salir del generador? En esta tarjeta: en grupos de
 * 4, oculta o a la vista, con el ojo para cambiar entre las dos.
 *
 * La letra se ajusta sola para que la contraseña quepa siempre en dos líneas, de 8 a 33
 * caracteres. Como es monoespaciada, cada punto ocupa lo mismo que un carácter, y la tarjeta no
 * cambia de tamaño al mostrarla u ocultarla.
 *
 * No guarda estado ni llama al núcleo: recibe la contraseña y si se ve, y avisa cuando se pulsa el
 * ojo. Por eso se puede ver en la vista previa.
 *
 * # Parámetros
 *
 * - [password]: la contraseña que se muestra.
 * - [isVisible]: si se ve; si no, cada carácter es un punto.
 * - [onToggleVisibility]: se llama al pulsar el ojo.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun PasswordCard(
    password: String,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    if (isVisible) {
        BlockScreenCapture()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        // El color del texto, explícito: deducido del fondo saldría naranja, porque el fondo de
        // las tarjetas es el mismo acero que primaryContainer.
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainerHighest,
            contentColor = colors.onSurface,
        ),
    ) {
        Row(
            // Menos margen a la derecha: el botón del ojo ya trae su propio espacio alrededor.
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = passwordDisplay(
                    password = password,
                    isVisible = isVisible,
                    letterColor = colors.onSurface,
                    digitColor = colors.primary,
                    symbolColor = colors.secondary,
                ),
                modifier = Modifier
                    .weight(1f)
                    // Con la contraseña oculta, el lector de pantalla dice «Contraseña oculta»
                    // en vez de leer un punto por cada carácter.
                    .semantics { if (!isVisible) contentDescription = "Contraseña oculta" },
                color = colors.onSurface,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 26.sp),
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.03.em,
                lineHeight = 1.35.em,
                maxLines = 2,
            )
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    painter = painterResource(
                        if (isVisible) R.drawable.icon_visibility_off else R.drawable.icon_visibility,
                    ),
                    contentDescription = if (isVisible) "Ocultar contraseña" else "Mostrar contraseña",
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta con la contraseña oculta? Esta vista previa la dibuja en Android Studio
 * con una contraseña de prueba.
 */
@Preview
@Composable
private fun PasswordCardHiddenPreview() {
    PassClockTheme {
        PasswordCard(password = "Prueba#1234-Demo", isVisible = false, onToggleVisibility = {})
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta con la contraseña a la vista? Esta vista previa la dibuja en Android
 * Studio con una contraseña de prueba.
 */
@Preview
@Composable
private fun PasswordCardVisiblePreview() {
    PassClockTheme {
        PasswordCard(password = "Prueba#1234-Demo", isVisible = true, onToggleVisibility = {})
    }
}
