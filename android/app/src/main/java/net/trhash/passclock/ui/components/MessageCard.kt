package net.trhash.passclock.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se le dice a la persona algo que ha pasado, dentro de una pantalla que sigue sirviendo?
 *
 * En esta tarjeta: un símbolo dentro de un círculo, al lado qué ha pasado y, debajo, qué puede
 * hacer. El color se queda en el símbolo y en el borde. El texto va en los colores normales, para
 * que se lea bien. El lector de pantalla lee la tarjeta en cuanto aparece.
 *
 * Los errores usan [ErrorCard], que es esta misma en rojo.
 *
 * # Parámetros
 *
 * - [icon]: el símbolo, uno de los de `res/drawable`.
 * - [iconColor]: su color, que también llevan el círculo y el borde, casi transparente.
 * - [message]: qué ha pasado.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [detail]: qué puede hacer la persona, en un párrafo justificado. Sin él, solo se ve [message].
 * - [action]: el botón que lo soluciona, si lo hay. Va debajo de los textos.
 */
@Composable
fun MessageCard(
    @DrawableRes icon: Int,
    iconColor: Color,
    message: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, iconColor.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = iconColor.copy(alpha = 0.14f),
                    contentColor = iconColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(icon),
                            // Decorativo: el lector de pantalla ya lee el mensaje.
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    text = message,
                    // Todo el ancho que deja el símbolo, para que el justificado llegue hasta el
                    // borde.
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold,
                    style = justifiedText(MaterialTheme.typography.bodyLarge),
                )
            }

            if (detail != null) {
                Text(
                    text = detail,
                    // Todo el ancho, por lo mismo.
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.onSurfaceVariant,
                    style = justifiedText(MaterialTheme.typography.bodyMedium),
                )
            }

            action?.invoke()
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la tarjeta cuando no es un error? Esta vista previa la dibuja en Android Studio con
 * el aviso de la biometría que dejó de servir.
 */
@Preview(widthDp = 342)
@Composable
private fun MessageCardPreview() {
    PassClockTheme {
        MessageCard(
            icon = R.drawable.icon_fingerprint,
            iconColor = MaterialTheme.colorScheme.tertiary,
            message = "Por motivos de seguridad debes activar tu biometría nuevamente.",
            detail = "Para hacerlo, ingresa con la contraseña maestra.",
        )
    }
}
