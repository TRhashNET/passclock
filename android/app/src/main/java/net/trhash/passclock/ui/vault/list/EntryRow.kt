package net.trhash.passclock.ui.vault.list

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.IconTile
import net.trhash.passclock.ui.vault.components.TileRow

/**
 * # Uso
 *
 * ¿Cómo se ve una entrada en la lista? Como esta fila: su inicial en el cuadrado, su nombre, el
 * resumen en gris y la flecha que dice que se puede abrir.
 *
 * # Parámetros
 *
 * - [name]: el nombre de la entrada.
 * - [summary]: la línea gris de debajo (de una cuenta, su servicio y su usuario).
 * - [onClick]: se llama al tocar la fila.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun EntryRow(name: String, summary: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TileRow(
        title = name,
        subtitle = summary,
        onClick = onClick,
        modifier = modifier,
        tile = {
            IconTile(size = 42.dp) {
                Text(
                    text = initial(name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        trailing = {
            Icon(
                painter = painterResource(R.drawable.icon_chevron_right),
                // Decorativa: que la fila se abre ya lo dice el propio toque.
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        },
    )
}

/**
 * # Uso
 *
 * ¿Qué letra va en el cuadrado de una fila? La que devuelve esta función: la primera del nombre, en
 * mayúscula («correo personal» → «C»).
 *
 * # Parámetros
 *
 * - [name]: el nombre de la entrada.
 *
 * # Return
 *
 * La inicial, o un texto vacío si el nombre está vacío.
 */
private fun initial(name: String): String = name.trim().take(1).uppercase()

/**
 * # Uso
 *
 * ¿Cómo se ve la fila de una cuenta? Esta vista previa la dibuja en Android Studio con una cuenta
 * de prueba.
 */
@Preview
@Composable
private fun EntryRowPreview() {
    PassClockTheme {
        EntryRow(
            name = "Correo personal",
            summary = "correo.ejemplo · usuario@correo.ejemplo",
            onClick = {},
        )
    }
}
