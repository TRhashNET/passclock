package net.trhash.passclock.ui.vault.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultEntryType
import net.trhash.passclock.ui.vault.components.CountChip

/**
 * # Uso
 *
 * ¿Cómo se filtra la lista por tipos? Con esta fila de chips: «Todo» y uno por cada tipo de
 * entrada ([VaultEntryType]), cada uno con cuántas entradas tiene. Si no caben todos, la fila se
 * desliza de lado.
 *
 * No guarda cuál está elegido: lo recibe y avisa cuando se toca un chip.
 *
 * # Parámetros
 *
 * - [counts]: cuántas entradas tiene cada tipo. Un tipo sin entradas puede faltar: cuenta 0.
 * - [selected]: el tipo elegido, o `null` si es «Todo».
 * - [onSelect]: se llama con el tipo del chip que se toca, o con `null` si es «Todo».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun EntryTypeChips(
    counts: Map<VaultEntryType, Int>,
    selected: VaultEntryType?,
    onSelect: (VaultEntryType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CountChip(
            label = "Todo",
            count = counts.values.sum(),
            selected = selected == null,
            onClick = { onSelect(null) },
        )
        VaultEntryType.entries.forEach { entryType ->
            CountChip(
                label = entryType.plural,
                // Un tipo sin entradas no aparece en el mapa: tiene 0.
                count = counts[entryType] ?: 0,
                selected = selected == entryType,
                onClick = { onSelect(entryType) },
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la fila de chips con «Todo» elegido? Esta vista previa la dibuja en Android Studio.
 */
@Preview
@Composable
private fun EntryTypeChipsPreview() {
    PassClockTheme {
        EntryTypeChips(counts = mapOf(VaultEntryType.ACCOUNT to 4), selected = null, onSelect = {})
    }
}
