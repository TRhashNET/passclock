package net.trhash.passclock.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
 * ¿Cómo se le dice a la persona que algo no se pudo hacer, cuando no hay nada más que enseñarle?
 *
 * Con esta pantalla, que ocupa el móvil entero: un icono dentro de un círculo, qué ha pasado, qué
 * puede hacer y un solo botón abajo. La usan los fallos del primer arranque, por ejemplo cuando el
 * móvil no cumple los requisitos de seguridad.
 *
 * Si el error es de una pantalla que sigue sirviendo, como un formulario, va en un [ErrorCard] dentro
 * de ella y no aquí.
 *
 * # Parámetros
 *
 * - [icon]: el icono, uno de los de `res/drawable`.
 * - [iconColor]: su color. Rojo si algo falló, gris si solo no se pudo averiguar.
 * - [message]: qué ha pasado, en una frase.
 * - [buttonLabel]: lo que dice el botón, como «Salir» o «Intentar de nuevo».
 * - [onButtonClick]: se llama al pulsar el botón.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [detail]: qué puede hacer la persona. Sin él, solo se ve [message].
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
) {
    val colors = MaterialTheme.colorScheme

    // El fondo de la app, con el color del texto explícito (ver «Interfaz de Android» en CLAUDE.md).
    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.background,
        contentColor = colors.onBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            // En el centro del espacio que deja el botón. Se puede deslizar, por si la persona usa
            // la letra muy grande y el texto no cabe.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(112.dp),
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

                // El lector de pantalla lee los dos textos en cuanto aparecen.
                Column(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = message,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        // Heading reparte las palabras entre las líneas, para que la última no se
                        // quede con una sola.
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
                }
            }

            // Abajo, fijo: el botón, en el mismo sitio que en la pantalla de la contraseña maestra.
            Button(
                onClick = onButtonClick,
                modifier = Modifier
                    .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(text = buttonLabel, style = MaterialTheme.typography.titleMedium)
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
            icon = R.drawable.ic_shield_cross,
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
            icon = R.drawable.ic_shield_alert,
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
