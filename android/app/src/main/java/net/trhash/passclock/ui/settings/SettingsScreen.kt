package net.trhash.passclock.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.components.ScreenHeader

/**
 * Pantalla de ajustes: de momento, solo el título.
 *
 * Su contenido llega en la fase 3, cuando haya algo que ajustar.
 */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    ScreenHeader(title = "Ajustes", modifier = modifier.fillMaxSize().padding(20.dp))
}
