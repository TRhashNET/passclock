package net.trhash.passclock.ui.recovery

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.em
import net.trhash.passclock.ui.components.BlockScreenCapture
import net.trhash.passclock.ui.credentials.CODE_GROUP_LENGTH
import net.trhash.passclock.ui.credentials.RECOVERY_CODE_LENGTH
import net.trhash.passclock.ui.credentials.SAMPLE_RECOVERY_CODE
import net.trhash.passclock.ui.credentials.cleanRecoveryCode
import net.trhash.passclock.ui.credentials.recoveryCodeLines
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.LabeledTextField

/**
 * # Uso
 *
 * ¿Dónde escribe la persona su código de recuperación entero? En este campo, que lo va separando
 * solo en grupos de 4, repartidos como en la tarjeta donde lo vio. Así puede compararlo línea a
 * línea con su papel.
 *
 * El código se ve siempre: tapado, no se podría corregir. El teclado se abre en modo contraseña,
 * para que no aprenda lo que se escribe ni lo proponga después.
 *
 * # Parámetros
 *
 * - [value]: lo escrito hasta ahora, ya limpio con [cleanRecoveryCode].
 * - [onValueChange]: se llama con el texto nuevo en cada cambio, también limpio.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 * - [error]: el texto del error; con él, el campo sale en rojo.
 */
@Composable
fun RecoveryCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    // Lo escrito es un secreto, y aquí se ve siempre.
    BlockScreenCapture()

    LabeledTextField(
        label = "Código de recuperación",
        value = value,
        onValueChange = { typed -> onValueChange(cleanRecoveryCode(typed, RECOVERY_CODE_LENGTH)) },
        modifier = modifier,
        helper = "${value.length} de $RECOVERY_CODE_LENGTH caracteres. Los espacios y las " +
            "mayúsculas dan igual.",
        error = error,
        singleLine = false,
        minLines = 4,
        textStyle = LocalTextStyle.current.copy(
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.04.em,
        ),
        visualTransformation = RecoveryCodeGroups,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve el código en grupos sin que los espacios formen parte de lo escrito? Con esta
 * transformación, que solo cambia lo que se dibuja: entre un grupo y el siguiente pone un espacio,
 * y al final de cada línea, un salto.
 */
private object RecoveryCodeGroups : VisualTransformation {

    /**
     * # Uso
     *
     * ¿Cómo se reparte lo escrito? Igual que en la tarjeta del código, con [recoveryCodeLines].
     *
     * # Parámetros
     *
     * - [text]: lo escrito, sin espacios.
     *
     * # Return
     *
     * El texto que se dibuja y cómo se pasa de una posición a la otra, para colocar el cursor.
     */
    override fun filter(text: AnnotatedString): TransformedText {
        val groupedCode: String = recoveryCodeLines(text.text)
            .joinToString(separator = "\n") { groups -> groups.joinToString(separator = " ") }

        return TransformedText(AnnotatedString(groupedCode), GroupedOffsets)
    }
}

/**
 * # Uso
 *
 * ¿En qué lugar del texto dibujado va el cursor? Cada grupo que queda por delante añade un carácter
 * de más, sea un espacio o un salto de línea, y aquí se suma o se resta.
 *
 * Por ejemplo, detrás del quinto carácter, el cursor va en la posición 6: `0000 1|`.
 */
private object GroupedOffsets : OffsetMapping {

    /**
     * # Uso
     *
     * ¿Dónde se dibuja el cursor?
     *
     * # Parámetros
     *
     * - [offset]: cuántos caracteres escritos tiene delante.
     *
     * # Return
     *
     * Cuántos caracteres dibujados tiene delante, contando los espacios.
     */
    override fun originalToTransformed(offset: Int): Int =
        if (offset == 0) 0 else offset + (offset - 1) / CODE_GROUP_LENGTH

    /**
     * # Uso
     *
     * ¿Entre qué caracteres escritos queda el cursor cuando la persona toca el texto dibujado?
     *
     * # Parámetros
     *
     * - [offset]: cuántos caracteres dibujados hay delante de donde tocó.
     *
     * # Return
     *
     * Cuántos caracteres escritos hay delante, sin contar los espacios.
     */
    override fun transformedToOriginal(offset: Int): Int = offset - offset / (CODE_GROUP_LENGTH + 1)
}

/**
 * # Uso
 *
 * ¿Cómo se ve el campo a medio escribir? Esta vista previa lo dibuja en Android Studio con un
 * código de mentira.
 */
@Preview(widthDp = 342)
@Composable
private fun RecoveryCodeFieldPreview() {
    PassClockTheme {
        RecoveryCodeField(value = SAMPLE_RECOVERY_CODE.take(38), onValueChange = {})
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el campo cuando el código no abre la bóveda? Esta vista previa lo dibuja en Android
 * Studio con un código de mentira.
 */
@Preview(widthDp = 342)
@Composable
private fun RecoveryCodeFieldErrorPreview() {
    PassClockTheme {
        RecoveryCodeField(
            value = SAMPLE_RECOVERY_CODE,
            onValueChange = {},
            error = "Este código no abre tu bóveda. Comprueba que es el último que guardaste.",
        )
    }
}
