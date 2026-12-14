package net.trhash.passclock.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.components.ScreenHeader

/**
 * # Uso
 *
 * ¿Qué se ve en la sección Ajustes? De momento, solo su título. Su contenido llega en la Fase 3,
 * cuando haya algo que ajustar.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    ScreenHeader(title = "Ajustes", modifier = modifier.fillMaxSize().padding(20.dp))
}
