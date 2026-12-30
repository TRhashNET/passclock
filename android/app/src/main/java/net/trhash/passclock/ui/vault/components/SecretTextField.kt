package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.em
import net.trhash.passclock.R
import net.trhash.passclock.ui.components.BlockScreenCapture
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Dónde se escribe un secreto en un formulario (la contraseña; mañana, el PIN)? En este campo:
 * tapado con puntos hasta que se pulsa el ojo, en letra monoespaciada como en el resto de la app.
 *
 * No guarda si se ve: lo recibe y avisa cuando se pulsa el ojo. Así decide la pantalla cuándo
 * vuelve a taparse. El teclado se abre en modo contraseña: así no aprende lo que se escribe ni lo
 * propone después.
 *
 * # Parámetros
 *
 * - [label]: el nombre del campo («Contraseña»).
 * - [value]: el secreto escrito.
 * - [onValueChange]: se llama con el texto nuevo en cada cambio.
 * - [isVisible]: si el secreto se ve o va tapado.
 * - [onToggleVisibility]: se llama al pulsar el ojo.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [placeholder]: el ejemplo en gris que se ve mientras está vacío.
 * - [helper]: la línea de ayuda de debajo, que se ve mientras no hay error.
 * - [error]: el texto del error, si el núcleo rechazó el secreto.
 * - [isInDialog]: si va dentro de una ventana. El nombre va entonces dentro del campo.
 */
@Composable
fun SecretTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    isInDialog: Boolean = false,
) {
    if (isVisible) {
        BlockScreenCapture()
    }

    LabeledTextField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        helper = helper,
        error = error,
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, letterSpacing = 0.04.em),
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    painter = painterResource(
                        if (isVisible) R.drawable.icon_visibility_off else R.drawable.icon_visibility,
                    ),
                    // «Mostrar contraseña», como el ojo del generador.
                    contentDescription = if (isVisible) {
                        "Ocultar ${label.lowercase()}"
                    } else {
                        "Mostrar ${label.lowercase()}"
                    },
                )
            }
        },
        isInDialog = isInDialog,
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve el campo con el secreto tapado? Esta vista previa lo dibuja en Android Studio con una
 * contraseña de prueba.
 */
@Preview
@Composable
private fun SecretTextFieldHiddenPreview() {
    PassClockTheme {
        SecretTextField(
            label = "Contraseña",
            value = "Prueba#2026-Demo",
            onValueChange = {},
            isVisible = false,
            onToggleVisibility = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el campo con el secreto a la vista? Esta vista previa lo dibuja en Android Studio con
 * una contraseña de prueba.
 */
@Preview
@Composable
private fun SecretTextFieldVisiblePreview() {
    PassClockTheme {
        SecretTextField(
            label = "Contraseña",
            value = "Prueba#2026-Demo",
            onValueChange = {},
            isVisible = true,
            onToggleVisibility = {},
        )
    }
}
