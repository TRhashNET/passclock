package net.trhash.passclock.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.components.ActionScreen
import net.trhash.passclock.ui.components.BrandHeader
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cómo sabe la persona lo que va a hacer antes de empezar? Con esta pantalla, que sale después de
 * la introducción y enseña los tres pasos de [SetupStep]. Solo informa: el único botón es
 * «Continuar», que lleva al primero.
 *
 * # Parámetros
 *
 * - [onContinue]: se llama al pulsar «Continuar».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun SetupStepsScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    ActionScreen(
        buttonLabel = "Continuar",
        onButtonClick = onContinue,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
        header = { BrandHeader() },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Configura tu bóveda",
                modifier = Modifier.fillMaxWidth(),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Son tres pasos y solo se hacen una vez.",
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (step in SetupStep.entries) {
                StepRow(step = step)
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un paso en la lista? Como una tarjeta con su número dentro de un círculo y, al lado,
 * qué se configura y para qué sirve. No se puede tocar, porque los pasos van en orden.
 *
 * El lector de pantalla la lee entera de una vez, con su número.
 *
 * # Parámetros
 *
 * - [step]: el paso.
 */
@Composable
private fun StepRow(step: SetupStep) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(36.dp).border(2.dp, colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                // `ordinal` cuenta desde 0, y las personas, desde 1.
                Text(
                    text = "${step.ordinal + 1}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = step.title,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = step.description,
                    color = colors.outline,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla? Esta vista previa la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SetupStepsScreenPreview() {
    PassClockTheme {
        SetupStepsScreen(onContinue = {})
    }
}
