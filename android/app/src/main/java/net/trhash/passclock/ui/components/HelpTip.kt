package net.trhash.passclock.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo se le explica algo a quien lo necesita, sin llenar la pantalla de texto para quien ya lo
 * sabe? Con esta ayuda: una pregunta corta en azul con el icono de información al final («¿Dónde
 * lo encuentro? ⓘ») que, al tocarla, abre una ventana con la respuesta y el botón «Entendido».
 *
 * Sirve para cualquier campo o pantalla: la pregunta y la respuesta las pone quien la usa. Si la
 * ventana está abierta al girar el móvil, sigue abierta: solo se guarda eso, que no es un secreto.
 *
 * # Parámetros
 *
 * - [question]: la pregunta que se ve, que es también el título de la ventana.
 * - [answer]: la explicación que sale en la ventana.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun HelpTip(question: String, answer: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    var isOpen by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) { isOpen = true }
            // 48 dp de alto: el mínimo para que se pueda tocar con el dedo sin fallar.
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = question,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.tertiary,
        )
        Icon(
            painter = painterResource(R.drawable.icon_info),
            // Decorativo: el lector de pantalla ya lee la pregunta.
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.tertiary,
        )
    }

    if (isOpen) {
        HelpDialog(title = question, text = answer, onDismiss = { isOpen = false })
    }
}

/**
 * # Uso
 *
 * ¿Qué se ve al tocar una ayuda? Esta ventana, en el centro de la pantalla, con la pregunta de
 * título, la respuesta debajo y el botón «Entendido» para cerrarla. También se cierra al tocar
 * fuera de ella o con el botón atrás del sistema.
 *
 * # Parámetros
 *
 * - [title]: el título de la ventana.
 * - [text]: la explicación.
 * - [onDismiss]: se llama al cerrarla, de cualquiera de las tres maneras.
 */
@Composable
private fun HelpDialog(title: String, text: String, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Entendido")
            }
        },
        title = { Text(text = title) },
        text = { Text(text = text) },
        // Los colores, explícitos: el fondo de los diálogos según el tema y el texto sobre él.
        containerColor = colors.surfaceContainerHigh,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
    )
}

/**
 * # Uso
 *
 * ¿Cómo se ve una ayuda cerrada? Esta vista previa la dibuja en Android Studio.
 */
@Preview
@Composable
private fun HelpTipPreview() {
    PassClockTheme {
        HelpTip(
            question = "¿Dónde lo encuentro?",
            answer = "Abre la web en el navegador y copia entera la dirección de la barra de arriba.",
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la ventana de una ayuda? Esta vista previa la dibuja en Android Studio.
 */
@Preview
@Composable
private fun HelpDialogPreview() {
    PassClockTheme {
        HelpDialog(
            title = "¿Dónde lo encuentro?",
            text = "Abre la web en el navegador y copia entera la dirección de la barra de arriba.",
            onDismiss = {},
        )
    }
}
