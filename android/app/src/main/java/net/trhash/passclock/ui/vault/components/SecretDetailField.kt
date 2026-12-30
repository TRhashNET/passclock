package net.trhash.passclock.ui.vault.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.em
import net.trhash.passclock.ui.components.BlockScreenCapture
import net.trhash.passclock.ui.components.passwordDisplay
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Qué se ve mientras un secreto está tapado? Siempre seis puntos, mida lo que mida. La pantalla
 * no tiene el secreto hasta que se muestra, así que no puede dar ni una pista de su largo.
 */
private const val HIDDEN_MASK = "••••••"

/**
 * # Uso
 *
 * ¿Cómo se muestra un secreto en el detalle de una entrada (la contraseña; mañana, el PIN o el
 * CVV)? Con este campo: la etiqueta en gris y, debajo, el secreto en letra monoespaciada, o seis
 * puntos mientras está tapado. A la vista, va en grupos de 4 y con un color por tipo de carácter,
 * como en el generador.
 *
 * No decide cuándo se muestra: eso lo hace el botón «Mostrar» de la tarjeta de secretos, que
 * destapa todos los de la entrada a la vez.
 *
 * # Parámetros
 *
 * - [label]: la etiqueta del campo («Contraseña»).
 * - [secret]: el secreto a la vista, o `null` mientras está tapado.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
fun SecretDetailField(label: String, secret: String?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    DetailField(label = label, modifier = modifier) {
        if (secret == null) {
            Text(
                text = HIDDEN_MASK,
                // El lector de pantalla dice «Contraseña sin mostrar» en vez de leer seis puntos.
                modifier = Modifier.semantics { contentDescription = "$label sin mostrar" },
                style = typography.titleLarge,
                color = colors.outline,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.14.em,
            )
        } else {
            BlockScreenCapture()

            Text(
                text = passwordDisplay(
                    password = secret,
                    isVisible = true,
                    letterColor = colors.onSurface,
                    digitColor = colors.primary,
                    symbolColor = colors.secondary,
                ),
                style = typography.titleLarge,
                color = colors.onSurface,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.03.em,
                lineHeight = 1.35.em,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un secreto tapado? Esta vista previa lo dibuja en Android Studio.
 */
@Preview
@Composable
private fun SecretDetailFieldHiddenPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            SecretDetailField(label = "Contraseña", secret = null)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve un secreto a la vista? Esta vista previa lo dibuja en Android Studio con una
 * contraseña de prueba.
 */
@Preview
@Composable
private fun SecretDetailFieldVisiblePreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            SecretDetailField(label = "Contraseña", secret = "Prueba#1234-Demo")
        }
    }
}
