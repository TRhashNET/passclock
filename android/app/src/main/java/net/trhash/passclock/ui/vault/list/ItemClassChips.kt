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
import net.trhash.passclock.ui.vault.ItemClass
import net.trhash.passclock.ui.vault.components.CountChip

/**
 * # Uso
 *
 * ¿Cómo se filtra la lista por clases? Con esta fila de chips: «Todo» y uno por cada clase de
 * [ItemClass], cada uno con cuántos elementos tiene. Si no caben todos, la fila se desliza de lado.
 *
 * No guarda cuál está elegido: lo recibe y avisa cuando se toca un chip.
 *
 * # Parámetros
 *
 * - [counts]: cuántos elementos tiene cada clase. Una clase sin elementos puede faltar: cuenta 0.
 * - [selected]: la clase elegida, o `null` si es «Todo».
 * - [onSelect]: se llama con la clase del chip que se toca, o con `null` si es «Todo».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ItemClassChips(
    counts: Map<ItemClass, Int>,
    selected: ItemClass?,
    onSelect: (ItemClass?) -> Unit,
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
        ItemClass.entries.forEach { itemClass ->
            CountChip(
                label = itemClass.plural,
                // Una clase sin elementos no aparece en el mapa: tiene 0.
                count = counts[itemClass] ?: 0,
                selected = selected == itemClass,
                onClick = { onSelect(itemClass) },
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
private fun ItemClassChipsPreview() {
    PassClockTheme {
        ItemClassChips(counts = mapOf(ItemClass.ACCOUNT to 4), selected = null, onSelect = {})
    }
}
