package net.trhash.passclock.ui.vault.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultEntryType
import net.trhash.passclock.ui.vault.components.EntryTypeIcon
import net.trhash.passclock.ui.vault.components.TileRow

/**
 * # Uso
 *
 * ¿Qué sale al pulsar «+» en la lista? Esta hoja, que sube desde abajo: pregunta qué se quiere
 * guardar y ofrece una opción por cada tipo de entrada ([VaultEntryType]).
 *
 * Quién la abre y la cierra lo decide la lista. `ModalBottomSheet` todavía está marcada como
 * experimental en Material 3 1.4.0 (su forma de usarse puede cambiar en otra versión): el `@OptIn`
 * dice que se usa sabiéndolo.
 *
 * # Parámetros
 *
 * - [onPick]: se llama con el tipo elegido.
 * - [onDismiss]: se llama si se cierra sin elegir, tocando fuera o deslizándola hacia abajo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewEntrySheet(onPick: (VaultEntryType) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Es corta: se abre entera de una vez, sin quedarse a medias.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // El color del texto, explícito. Material lo deduce buscando qué papel del tema tiene el
        // color del fondo, y en PassClock el fondo de la hoja (Steel800) es también el del papel
        // de error: sin esto, los textos salen en el rojo de los errores.
        contentColor = colors.onSurface,
        // El velo del tema, entero. Material, por defecto, lo aclara a un tercio.
        scrimColor = colors.scrim,
        // El asa de arriba, más oscura y algo más ancha que la de Material, como en el boceto.
        dragHandle = { BottomSheetDefaults.DragHandle(width = 40.dp, color = colors.outlineVariant) },
    ) {
        NewEntryOptions(onPick = onPick)
    }
}

/**
 * # Uso
 *
 * ¿Qué hay dentro de la hoja? El título y una opción por tipo. Va separado de la hoja para poder
 * verlo en la vista previa, donde la hoja no se dibuja.
 *
 * # Parámetros
 *
 * - [onPick]: se llama con el tipo elegido.
 */
@Composable
private fun NewEntryOptions(onPick: (VaultEntryType) -> Unit) {
    Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
        Text(
            text = "¿Qué quieres guardar?",
            modifier = Modifier
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        VaultEntryType.entries.forEach { entryType ->
            TileRow(
                title = entryType.singular,
                subtitle = entryType.description,
                onClick = { onPick(entryType) },
                tile = { EntryTypeIcon(entryType = entryType, size = 44.dp) },
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el contenido de la hoja? Esta vista previa lo dibuja en Android Studio, sobre el
 * color de la hoja.
 */
@Preview
@Composable
private fun NewEntryOptionsPreview() {
    PassClockTheme {
        // El color del texto, explícito por lo mismo que en la hoja.
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            NewEntryOptions(onPick = {})
        }
    }
}
