package net.trhash.passclock.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R

/**
 * # Uso
 *
 * ¿Qué hay arriba de las pantallas que presentan la app? Esta cabecera: el logo con el nombre de
 * PassClock y, si hace falta, algo a la derecha, como «Saltar» en la introducción.
 *
 * Mide siempre lo mismo, lleve o no algo a la derecha, para que nada se mueva al cambiar.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [trailing]: lo que va a la derecha. Sin él, nada.
 */
@Composable
fun BrandHeader(modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = 24.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.icon_logo),
            // Decorativo: el nombre está al lado.
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "PassClock",
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge,
        )
        trailing()
    }
}
