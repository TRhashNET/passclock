package net.trhash.passclock.ui.vault.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultEntryType
import net.trhash.passclock.ui.vault.components.EntryTypeIcon

/**
 * # Uso
 *
 * ¿Qué hay arriba de un formulario para crear una entrada? Esta cabecera: la flecha para volver
 * sin guardar y, debajo, el icono del tipo con el título («Nueva cuenta»). Sirve para el formulario
 * de cualquier tipo.
 *
 * # Parámetros
 *
 * - [title]: el título del formulario.
 * - [entryType]: el tipo de la entrada que se crea; decide el icono.
 * - [onBack]: se llama al pulsar la flecha.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun FormHeader(
    title: String,
    entryType: VaultEntryType,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 8.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = "Volver a la bóveda sin guardar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EntryTypeIcon(entryType = entryType, size = 44.dp)
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la cabecera del formulario de una cuenta nueva? Esta vista previa la dibuja en
 * Android Studio.
 */
@Preview
@Composable
private fun FormHeaderPreview() {
    PassClockTheme {
        FormHeader(title = "Nueva cuenta", entryType = VaultEntryType.ACCOUNT, onBack = {})
    }
}
