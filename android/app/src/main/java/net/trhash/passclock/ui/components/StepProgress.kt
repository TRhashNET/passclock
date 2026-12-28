package net.trhash.passclock.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué paso es, de cuántos, y cómo se llama? Lo dice esta clase, que [StepProgress] convierte en
 * texto y en barra.
 *
 * # Parámetros
 *
 * - [number]: qué paso es, contando desde 1.
 * - [total]: cuántos pasos hay.
 * - [title]: qué se hace en él.
 */
class Step(val number: Int, val total: Int, val title: String)

/**
 * # Uso
 *
 * ¿Por qué paso va la persona y cuántos le quedan? Lo dice esta pieza, que va arriba de cada paso:
 * un texto, como «Paso 1 de 3 · Contraseña maestra», y una barra partida en tantos trozos como
 * pasos hay, con los que ya lleva en el color principal.
 *
 * La barra es decorativa para el lector de pantalla, que ya lee el texto.
 *
 * # Parámetros
 *
 * - [step]: el paso en el que está la persona.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun StepProgress(step: Step, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Paso ${step.number} de ${step.total} · ${step.title}",
            color = colors.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelLarge,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (barNumber in 1..step.total) {
                val isReached: Boolean = barNumber <= step.number

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            color = if (isReached) colors.primary else colors.surfaceVariant,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pieza en cada paso? Esta vista previa la dibuja en Android Studio en los tres, uno
 * debajo de otro.
 */
@Preview(widthDp = 390)
@Composable
private fun StepProgressPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                for (number in 1..3) {
                    StepProgress(step = Step(number = number, total = 3, title = "Paso de prueba"))
                }
            }
        }
    }
}
