package net.trhash.passclock.ui.credentials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.io.IOException
import net.trhash.passclock.R
import net.trhash.passclock.recovery.shareRecoveryCode
import net.trhash.passclock.ui.components.ButtonIcon
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.GlowingOutlinedButton
import net.trhash.passclock.ui.theme.PassClockTheme
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Cómo saca la persona su código de recuperación del móvil sin copiarlo a mano? Con este botón,
 * que abre la ventana de compartir de Android con el archivo `passclock.txt`.
 *
 * Si el archivo no se puede preparar, lo dice debajo del botón. El aviso desaparece al volver a
 * intentarlo con éxito o al cambiar de código.
 *
 * # Parámetros
 *
 * - [recoveryCode]: el código de recuperación en claro, el que se está enseñando en la pantalla.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun ShareRecoveryCodeButton(recoveryCode: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var hasFailed by remember(recoveryCode) { mutableStateOf(false) }

    // Va en el hilo principal: no usa la bóveda, y el archivo que escribe pesa unos cien bytes.
    val share: () -> Unit = {
        hasFailed = try {
            shareRecoveryCode(recoveryCode, context)
            false
        } catch (error: IOException) {
            true
        } catch (error: MobileException) {
            true
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlowingOutlinedButton(
            onClick = share,
            isGlowing = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            ButtonIcon(icon = R.drawable.icon_share)
            Text(text = "Compartir archivo")
        }

        if (hasFailed) {
            ErrorCard(
                message = "No fue posible preparar el archivo.",
                detail = "Por favor, inténtalo de nuevo. Si el problema persiste, copia el " +
                    "código en un papel.",
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el botón de compartir? Esta vista previa lo dibuja en Android Studio.
 */
@Preview(widthDp = 342)
@Composable
private fun ShareRecoveryCodeButtonPreview() {
    PassClockTheme {
        ShareRecoveryCodeButton(recoveryCode = SAMPLE_RECOVERY_CODE)
    }
}
