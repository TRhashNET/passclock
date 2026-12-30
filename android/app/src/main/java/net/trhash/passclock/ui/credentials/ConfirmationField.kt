package net.trhash.passclock.ui.credentials

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.trhash.passclock.ui.components.BlockScreenCapture
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.FieldLabel

/**
 * # Uso
 *
 * ¿Dónde escribe la persona los 8 últimos caracteres de su código? En estas ocho casillas, una por
 * carácter, separadas en dos grupos de 4 como en la tarjeta del código.
 *
 * Aunque se vean ocho casillas, es un solo campo de texto, que va encima y no se ve. Se escribe y
 * se borra siempre por el final. El teclado se abre en modo contraseña: así no aprende lo que se
 * escribe ni lo propone después.
 *
 * # Parámetros
 *
 * - [value]: lo escrito hasta ahora, ya limpio con [cleanRecoveryCode].
 * - [onValueChange]: se llama con el texto nuevo en cada cambio, también limpio.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [error]: el texto del error; con él, las casillas salen en rojo.
 */
@Composable
fun ConfirmationField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()

    // Lo escrito es parte de un secreto, y aquí se ve siempre.
    BlockScreenCapture()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FieldLabel(text = "Los $CONFIRMATION_LENGTH últimos caracteres")

        BasicTextField(
            // El cursor, siempre al final: no se ve, así que no debe quedarse en medio.
            value = TextFieldValue(text = value, selection = TextRange(value.length)),
            onValueChange = { typed ->
                onValueChange(cleanRecoveryCode(typed.text, CONFIRMATION_LENGTH))
            },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            interactionSource = interactions,
            decorationBox = { innerTextField ->
                Box {
                    ConfirmationBoxes(
                        value = value,
                        isFocused = isFocused,
                        hasError = error != null,
                    )

                    // El campo de verdad, invisible y encima de las casillas.
                    Box(modifier = Modifier.matchParentSize().alpha(0f)) {
                        innerTextField()
                    }
                }
            },
        )

        if (error != null) {
            Text(
                text = error,
                // El lector de pantalla lo lee en cuanto aparece.
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = colors.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se dibujan las ocho casillas? En una fila, con un hueco en medio. La casilla en la que se
 * va a escribir tiene el borde azul, y si hay un error, todas lo tienen en rojo.
 *
 * El lector de pantalla no las lee, porque ya lee el campo que va encima.
 *
 * # Parámetros
 *
 * - [value]: lo escrito hasta ahora.
 * - [isFocused]: si la persona está escribiendo en el campo.
 * - [hasError]: si lo escrito no vale.
 */
@Composable
private fun ConfirmationBoxes(value: String, isFocused: Boolean, hasError: Boolean) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(CONFIRMATION_LENGTH) { index ->
            if (index == CONFIRMATION_LENGTH / 2) {
                Spacer(modifier = Modifier.width(8.dp))
            }

            val borderColor: Color = when {
                hasError -> colors.error
                isFocused && index == value.length -> colors.tertiary
                else -> colors.outlineVariant
            }

            Surface(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = value.getOrNull(index)?.toString().orEmpty(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ven las casillas a medio escribir? Esta vista previa las dibuja en Android Studio.
 */
@Preview(widthDp = 342)
@Composable
private fun ConfirmationFieldPreview() {
    PassClockTheme {
        ConfirmationField(value = "EEEEF", onValueChange = {})
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ven las casillas cuando lo escrito no coincide? Esta vista previa las dibuja en Android
 * Studio.
 */
@Preview(widthDp = 342)
@Composable
private fun ConfirmationFieldErrorPreview() {
    PassClockTheme {
        ConfirmationField(
            value = "EEEE0000",
            onValueChange = {},
            error = "No coincide. Revisa el código que guardaste.",
        )
    }
}
