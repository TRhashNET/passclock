package net.trhash.passclock.ui.vault.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se pone un campo completo en un formulario, con su nombre encima? Con este componente, que
 * junta la etiqueta ([FieldLabel]) y el campo ([TextInput]).
 *
 * Dentro de una ventana, el nombre va dentro del campo, en gris, y no encima: el texto de la
 * ventana ya dice qué hay que escribir.
 *
 * # Parámetros
 *
 * - [label]: el nombre del campo, que va en la etiqueta.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [isOptional]: si el campo puede quedar vacío; la etiqueta lo dice.
 * - Los demás son los de [TextInput] y se le pasan tal cual: [value], [onValueChange],
 *   [placeholder], [helper], [error], [singleLine], [minLines], [textStyle],
 *   [visualTransformation], [keyboardOptions], [trailingIcon] e [isInDialog].
 */
@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isOptional: Boolean = false,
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
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!isInDialog) {
            FieldLabel(text = label, isOptional = isOptional)
        }
        TextInput(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (isInDialog) label else placeholder,
            helper = helper,
            error = error,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            trailingIcon = trailingIcon,
            isInDialog = isInDialog,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un campo opcional vacío con su etiqueta? Esta vista previa lo dibuja en Android
 * Studio.
 */
@Preview
@Composable
private fun LabeledTextFieldPreview() {
    PassClockTheme {
        LabeledTextField(
            label = "Usuario",
            value = "",
            onValueChange = {},
            isOptional = true,
            placeholder = "usuario@correo.ejemplo",
        )
    }
}
