package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Dónde escribe la persona en un formulario? En este campo de texto, con el aspecto del boceto:
 * oscuro, con las esquinas redondeadas y un borde que se pone azul al escribir y rojo si hay un
 * error. Debajo muestra el error en rojo, si lo hay; si no, la línea de ayuda en gris.
 *
 * Solo dibuja el campo: lo que tiene escrito lo recibe y avisa de cada cambio. Es el
 * `OutlinedTextField` de Material con los colores de PassClock.
 *
 * # Parámetros
 *
 * - [value]: lo que tiene escrito.
 * - [onValueChange]: se llama con el texto nuevo en cada cambio.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [placeholder]: el ejemplo en gris que se ve mientras está vacío.
 * - [helper]: la línea de ayuda de debajo.
 * - [error]: el texto del error; con él, el borde y la línea de debajo salen en rojo.
 * - [singleLine]: si es de una sola línea.
 * - [minLines]: cuántas líneas ocupa como mínimo, para los campos largos como las notas.
 * - [textStyle]: el estilo de la letra.
 * - [visualTransformation]: cómo se ve lo escrito; por ejemplo, tapado con puntos en un secreto.
 * - [keyboardOptions]: qué teclado se abre (de direcciones, de correo, de contraseña…).
 * - [trailingIcon]: lo que va a la derecha dentro del campo, como el ojo de un secreto.
 * - [isInDialog]: si va dentro de una ventana (`ActionDialog`). El fondo de la ventana es el mismo
 *   que tiene el campo en una pantalla, así que dentro de ella el campo es más oscuro y su borde
 *   más claro, para que se distinga.
 */
@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    textStyle: TextStyle = LocalTextStyle.current,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
    isInDialog: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor: Color = if (isInDialog) colors.background else colors.surface
    val supportingText = error ?: helper

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = textStyle,
        // Sin texto, ni el hueco: Material solo lo dibuja si recibe algo que dibujar.
        placeholder = if (placeholder != null) {
            { Text(text = placeholder) }
        } else {
            null
        },
        trailingIcon = trailingIcon,
        supportingText = if (supportingText != null) {
            { Text(text = supportingText) }
        } else {
            null
        },
        isError = error != null,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(14.dp),
        // Todos los colores, explícitos: el campo de Material es transparente y morado, y el color
        // de su texto no se puede dejar a que Material lo deduzca del fondo (ver NewEntrySheet).
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            errorTextColor = colors.onSurface,
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            errorContainerColor = containerColor,
            cursorColor = colors.tertiary,
            errorCursorColor = colors.error,
            focusedBorderColor = colors.tertiary,
            unfocusedBorderColor = if (isInDialog) colors.outlineVariant else colors.surfaceVariant,
            errorBorderColor = colors.error,
            focusedTrailingIconColor = colors.onSurfaceVariant,
            unfocusedTrailingIconColor = colors.onSurfaceVariant,
            errorTrailingIconColor = colors.onSurfaceVariant,
            focusedPlaceholderColor = colors.outline,
            unfocusedPlaceholderColor = colors.outline,
            errorPlaceholderColor = colors.outline,
            focusedSupportingTextColor = colors.outline,
            unfocusedSupportingTextColor = colors.outline,
            errorSupportingTextColor = colors.error,
        ),
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve un campo vacío con su línea de ayuda? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun TextInputPreview() {
    PassClockTheme {
        TextInput(
            value = "",
            onValueChange = {},
            placeholder = "correo.ejemplo",
            helper = "Un dominio, una dirección web o una IP.",
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un campo con un error? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun TextInputErrorPreview() {
    PassClockTheme {
        TextInput(
            value = "Co",
            onValueChange = {},
            error = "El nombre debe tener al menos 3 caracteres.",
        )
    }
}
