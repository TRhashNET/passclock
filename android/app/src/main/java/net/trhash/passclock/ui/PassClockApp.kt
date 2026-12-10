package net.trhash.passclock.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.launch
import net.trhash.passclock.R
import net.trhash.passclock.ui.generator.GeneratorScreen
import net.trhash.passclock.ui.settings.SettingsScreen
import net.trhash.passclock.ui.vault.VaultScreen

// Las secciones del menú de abajo, con su nombre y su icono. El orden de aquí es el del menú y el
// de las páginas al deslizar: la posición de cada una (`ordinal`) es su número de página.
private enum class Section(val label: String, @DrawableRes val icon: Int) {
    VAULT("Bóveda", R.drawable.ic_vault),
    GENERATOR("Generador", R.drawable.ic_refresh),
    SETTINGS("Ajustes", R.drawable.ic_settings),
}

/**
 * La app entera: el menú de abajo con sus tres secciones y, encima, la pantalla de la elegida.
 * Se cambia de sección tocando el menú o deslizando el dedo de lado sobre la pantalla.
 *
 * Arranca en el generador, que de momento es la única sección que funciona.
 *
 * Al dejar una sección, su pantalla se descarta con todo lo que tenía: al volver al generador hay
 * una contraseña nueva. Es a propósito: guardarla para el regreso obligaría a dejarla en un sitio
 * que el sistema puede guardar fuera de la app.
 */
@Composable
fun PassClockApp() {
    val sections = Section.entries

    // Qué página se ve y cuánto se ha deslizado. Al girar el móvil se sigue en la misma sección:
    // se guarda solo el número de página, no lo que hay en ella, así que la contraseña no sale.
    val pagerState = rememberPagerState(initialPage = Section.GENERATOR.ordinal) { sections.size }

    // Para lanzar el deslizamiento animado desde un toque en el menú (ver «Generar» en
    // GeneratorScreen: el mismo caso que `showSnackbar`).
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            SectionBar(
                // `targetPage` y no `currentPage`: al tocar Ajustes estando en Bóveda, la píldora
                // salta directa a Ajustes en vez de pasar por Generador mientras la pantalla se
                // desliza. Con el dedo, cambia en cuanto el deslizamiento pasa de la mitad.
                current = sections[pagerState.targetPage],
                onSelect = { section ->
                    scope.launch { pagerState.animateScrollToPage(section.ordinal) }
                },
            )
        },
    ) { innerPadding ->
        // `innerPadding` es el espacio que ocupan el menú y las barras del sistema: las páginas lo
        // dejan libre para no quedar debajo de ellos.
        HorizontalPager(state = pagerState, modifier = Modifier.padding(innerPadding)) { page ->
            when (sections[page]) {
                Section.VAULT -> VaultScreen()
                Section.GENERATOR -> GeneratorScreen()
                Section.SETTINGS -> SettingsScreen()
            }
        }
    }
}

/**
 * El menú de abajo: una entrada por sección, con la elegida resaltada como en el boceto (la
 * píldora naranja detrás del icono).
 */
@Composable
private fun SectionBar(current: Section, onSelect: (Section) -> Unit) {
    val colors = MaterialTheme.colorScheme

    NavigationBar {
        Section.entries.forEach { section ->
            NavigationBarItem(
                selected = section == current,
                onClick = { onSelect(section) },
                icon = {
                    // Decorativo: el lector de pantalla ya lee el nombre de la sección.
                    Icon(painter = painterResource(section.icon), contentDescription = null)
                },
                label = { Text(text = section.label) },
                // Material pinta la elegida en acero, y su nombre más apagado que el de las
                // demás. Como en el boceto: píldora naranja y nombre en blanco.
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colors.primary,
                    selectedIconColor = colors.onPrimary,
                    selectedTextColor = colors.onSurface,
                ),
            )
        }
    }
}
