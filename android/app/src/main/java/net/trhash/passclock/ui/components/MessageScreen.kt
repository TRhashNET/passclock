package net.trhash.passclock.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se le dice algo importante a la persona, cuando no hay nada más que enseñarle?
 *
 * Con esta pantalla, que ocupa el móvil entero: un icono dentro de un círculo, qué ha pasado, qué
 * puede hacer y un solo botón abajo. La usan los fallos del primer arranque, por ejemplo cuando el
 * móvil no cumple los requisitos de seguridad, y el final de la recuperación.
 *
 * Si el error es de una pantalla que sigue sirviendo, como un formulario, va en un [ErrorCard] dentro
 * de ella y no aquí.
 *
 * # Parámetros
 *
 * - [icon]: el icono, uno de los de `res/drawable`.
 * - [iconColor]: su color. Rojo si algo falló, gris si solo no se pudo averiguar y azul si
 *   salió bien.
 * - [message]: qué ha pasado, en una frase.
 * - [buttonLabel]: lo que dice el botón, como «Salir» o «Intentar de nuevo».
 * - [onButtonClick]: se llama al pulsar el botón.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [detail]: qué puede hacer la persona. Sin él, solo se ve [message].
 * - [notice]: lo que la persona no se puede perder. Va en su propio párrafo y resalta más que
 *   [detail].
 */
@Composable
fun MessageScreen(
    @DrawableRes icon: Int,
    iconColor: Color,
    message: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    notice: String? = null,
) {
    val colors = MaterialTheme.colorScheme

    ActionScreen(
        buttonLabel = buttonLabel,
        onButtonClick = onButtonClick,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Surface(
            modifier = Modifier.size(112.dp).align(Alignment.CenterHorizontally),
            shape = CircleShape,
            color = colors.surface,
            contentColor = iconColor,
            border = BorderStroke(1.dp, colors.surfaceVariant),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(icon),
                    // Decorativo: el lector de pantalla ya lee el mensaje.
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                )
            }
        }

        // El lector de pantalla lee los textos en cuanto aparecen.
        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = message,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                // Heading reparte las palabras entre las líneas, para que la última no se quede con
                // una sola.
                style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading),
            )
            if (detail != null) {
                Text(
                    text = detail,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (notice != null) {
                Text(
                    text = notice,
                    modifier = Modifier.padding(top = 10.dp),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla con un solo texto? Esta vista previa la dibuja en Android Studio con el
 * mensaje del móvil que no cumple los requisitos.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MessageScreenPreview() {
    PassClockTheme {
        MessageScreen(
            icon = R.drawable.icon_shield_cross,
            iconColor = MaterialTheme.colorScheme.error,
            message = "Este dispositivo no cuenta con los requisitos de seguridad necesarios para " +
                "usar la aplicación.",
            buttonLabel = "Salir",
            onButtonClick = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando además dice qué hacer? Esta vista previa la dibuja en Android Studio
 * con el mensaje de la comprobación que no se pudo hacer.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MessageScreenDetailPreview() {
    PassClockTheme {
        MessageScreen(
            icon = R.drawable.icon_shield_alert,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            message = "No fue posible verificar si el dispositivo cumple con los requisitos de " +
                "seguridad.",
            buttonLabel = "Intentar de nuevo",
            onButtonClick = {},
            detail = "Por favor, inténtalo de nuevo. Si el problema persiste, por favor, reinicia " +
                "el móvil.",
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla con un aviso que no se puede pasar por alto? Esta vista previa la dibuja
 * en Android Studio con el fallo al recuperar el acceso.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MessageScreenNoticePreview() {
    PassClockTheme {
        MessageScreen(
            icon = R.drawable.icon_shield_alert,
            iconColor = MaterialTheme.colorScheme.error,
            message = "No fue posible cambiar tu contraseña maestra, no es tu culpa.",
            buttonLabel = "Intentar de nuevo",
            onButtonClick = {},
            detail = "Por favor, inténtalo de nuevo.",
            notice = "¡Hasta que funcione, conserva tu código anterior, es el que abre tu bóveda!",
        )
    }
}
