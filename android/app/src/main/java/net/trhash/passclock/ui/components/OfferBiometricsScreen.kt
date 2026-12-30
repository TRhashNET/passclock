package net.trhash.passclock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.vault.CredentialError

/**
 * # Uso
 *
 * ¿Cómo se le ofrece a la persona activar la biometría?
 *
 * Con esta pantalla, que se usa en el primer arranque y cuando la biometría dejó de servir. En las
 * dos se ve lo mismo: arriba, cómo saltársela; en medio, para qué sirve, con una huella; y abajo,
 * «Activar». Cada una pone sus textos.
 *
 * Si no se pudo activar, el error ocupa el sitio de la huella y el botón pasa a ser «Intentar de
 * nuevo».
 *
 * # Parámetros
 *
 * - [title]: el título de la pantalla.
 * - [subtitle]: para qué sirve activarla.
 * - [skipLabel]: lo que dice el botón para saltársela.
 * - [error]: por qué no se pudo activar en el último intento, o `null` si no hay.
 * - [onActivate]: se llama al pulsar «Activar» o «Intentar de nuevo».
 * - [onSkip]: se llama al pulsar el botón para saltársela.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [isJustified]: si [subtitle] va justificado. Por defecto, no.
 * - [step]: por qué paso va la persona, si la pantalla es un paso.
 * - [notice]: un aviso debajo de la huella. Sin él, nada.
 */
@Composable
fun OfferBiometricsScreen(
    title: String,
    subtitle: String,
    skipLabel: String,
    error: CredentialError.OnCard?,
    onActivate: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    isJustified: Boolean = false,
    step: Step? = null,
    notice: String? = null,
) {
    ActionScreen(
        buttonLabel = if (error == null) "Activar" else "Intentar de nuevo",
        onButtonClick = onActivate,
        modifier = modifier,
        header = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                HeaderButton(label = skipLabel, onClick = onSkip)
            }
        },
    ) {
        if (step != null) {
            StepProgress(step = step)
        }

        ScreenHeader(title = title, subtitle = subtitle, isJustified = isJustified)

        if (error == null) {
            Fingerprint(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 64.dp),
            )
        } else {
            ErrorCard(message = error.message, detail = error.detail)
        }

        if (notice != null) {
            InfoNotice(message = notice, isJustified = true)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve de un vistazo que la pantalla va de la biometría? Con esta huella, del color
 * principal y dentro de un aro de metal. Es la misma que enseña Android en su ventana. Es
 * decorativa: el lector de pantalla ya lee el título.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de posición que pone quien la usa.
 */
@Composable
private fun Fingerprint(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.size(128.dp),
        shape = CircleShape,
        color = colors.surface,
        contentColor = colors.primary,
        border = BorderStroke(3.dp, metal(colors = colors)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.icon_fingerprint),
                contentDescription = null,
                modifier = Modifier.size(72.dp),
            )
        }
    }
}
