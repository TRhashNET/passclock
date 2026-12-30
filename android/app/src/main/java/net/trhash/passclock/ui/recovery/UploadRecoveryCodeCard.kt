package net.trhash.passclock.ui.recovery

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.IconTile
import net.trhash.passclock.ui.vault.components.TileRow

/**
 * # Uso
 *
 * ¿Cómo entra la persona con el archivo que guardó, sin escribir los 64 caracteres? Con esta
 * tarjeta, que abre la ventana de Android para elegir un archivo.
 *
 * PassClock solo recibe la dirección del archivo elegido: no ve los demás ni las carpetas.
 *
 * # Parámetros
 *
 * - [isFileRead]: si ya se leyó un archivo con un código. La tarjeta lo dice, y al tocarla se puede
 *   elegir otro.
 * - [onFileChosen]: se llama con la dirección del archivo elegido. Si la persona cierra la ventana
 *   sin elegir, no se llama.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun UploadRecoveryCodeCard(
    isFileRead: Boolean,
    onFileChosen: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onFileChosen(uri)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, if (isFileRead) colors.tertiary else colors.outlineVariant),
    ) {
        TileRow(
            title = if (isFileRead) "passclock.txt" else "Subir el archivo",
            subtitle = if (isFileRead) "Código leído. Toca para elegir otro." else "passclock.txt",
            // Todos los tipos de archivo: algunas apps no dicen que un .txt es texto, y con solo
            // «text/plain» el archivo saldría en gris, sin poder elegirlo.
            onClick = { filePicker.launch(arrayOf("*/*")) },
            tile = {
                IconTile(
                    size = 44.dp,
                    containerColor = colors.tertiary.copy(alpha = 0.16f),
                    contentColor = colors.tertiary,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isFileRead) R.drawable.icon_check else R.drawable.icon_upload,
                        ),
                        contentDescription = null,
                    )
                }
            },
            maxSubtitleLines = 2,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta antes y después de leer el archivo? Esta vista previa dibuja las dos en
 * Android Studio.
 */
@Preview(widthDp = 342)
@Composable
private fun UploadRecoveryCodeCardPreview() {
    PassClockTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            UploadRecoveryCodeCard(isFileRead = false, onFileChosen = {})
            UploadRecoveryCodeCard(isFileRead = true, onFileChosen = {})
        }
    }
}
