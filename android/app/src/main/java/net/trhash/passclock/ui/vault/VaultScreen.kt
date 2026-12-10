package net.trhash.passclock.ui.vault

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.components.ScreenHeader

/**
 * Pantalla de la bóveda: de momento, solo el título.
 *
 * Su contenido (la lista de cuentas y la búsqueda) llega en la fase 3, cuando el núcleo de Rust ya
 * sepa guardar y abrir la bóveda.
 */
@Composable
fun VaultScreen(modifier: Modifier = Modifier) {
    ScreenHeader(title = "Bóveda", modifier = modifier.fillMaxSize().padding(20.dp))
}
