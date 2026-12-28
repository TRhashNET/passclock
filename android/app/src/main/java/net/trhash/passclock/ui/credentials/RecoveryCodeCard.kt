package net.trhash.passclock.ui.credentials

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import net.trhash.passclock.ui.components.BlockScreenCapture
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se enseña el código de recuperación para que se pueda copiar en un papel? En esta tarjeta,
 * partido en 16 grupos de 4 caracteres.
 *
 * La letra se encoge si la persona usa la letra grande del móvil, para que ningún grupo quede
 * cortado. El texto no se puede seleccionar, a propósito: el código no debe acabar en el
 * portapapeles.
 *
 * # Parámetros
 *
 * - [recoveryCode]: el código de recuperación en claro, sus 64 caracteres sin espacios.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun RecoveryCodeCard(recoveryCode: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val lines: List<List<String>> = recoveryCodeLines(recoveryCode)

    // El código se ve siempre.
    BlockScreenCapture()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            lines.forEach { groups ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { group ->
                        Text(
                            text = group,
                            modifier = Modifier.weight(1f),
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 10.sp,
                                maxFontSize = 18.sp,
                            ),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.04.em,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta del código? Esta vista previa la dibuja en Android Studio con un código de
 * mentira.
 */
@Preview(widthDp = 342)
@Composable
private fun RecoveryCodeCardPreview() {
    PassClockTheme {
        RecoveryCodeCard(recoveryCode = SAMPLE_RECOVERY_CODE)
    }
}

/**
 * # Uso
 *
 * ¿Cabe el código entero con la letra más grande que permite Android? Esta vista previa lo dibuja
 * en Android Studio con la letra al doble de su tamaño.
 */
@Preview(widthDp = 342, fontScale = 2f)
@Composable
private fun RecoveryCodeCardLargeTextPreview() {
    PassClockTheme {
        RecoveryCodeCard(recoveryCode = SAMPLE_RECOVERY_CODE)
    }
}
