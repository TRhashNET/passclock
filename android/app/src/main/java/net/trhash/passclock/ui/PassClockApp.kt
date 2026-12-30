package net.trhash.passclock.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.consumeWindowInsets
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
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Qué secciones tiene el menú de abajo? Las de este enum, cada una con su nombre y su icono.
 *
 * El orden de aquí es el del menú y el de las páginas al deslizar: la posición de cada una
 * (`ordinal`) es su número de página.
 *
 * # Parámetros
 *
 * - [label]: el nombre que se ve debajo del icono.
 * - [icon]: el icono de la sección, uno de los de `res/drawable`.
 */
private enum class Section(val label: String, @DrawableRes val icon: Int) {
    VAULT("Bóveda", R.drawable.icon_vault),
    GENERATOR("Generador", R.drawable.icon_refresh),
    SETTINGS("Ajustes", R.drawable.icon_settings),
}

/**
 * # Uso
 *
 * ¿Qué hay dentro de la ventana de la app? Esto: el menú de abajo con sus tres secciones y, encima,
 * la pantalla de la elegida. Se cambia de sección tocando el menú o deslizando el dedo de lado
 * sobre la pantalla. Arranca en la Bóveda.
 *
 * Al dejar una sección, su pantalla se descarta, pero lo que tiene que seguir ahí se guarda aparte:
 * al volver al generador está la misma contraseña, tapada otra vez, y en la Bóveda sigue abierta la
 * misma pantalla.
 *
 * # Parámetros
 *
 * - [vaultBridge]: la bóveda. La recibe en vez de crearla porque la guarda el `VaultViewModel`, que
 *   sobrevive al giro del móvil; aquí solo se pasa a las secciones Bóveda y Ajustes.
 */
@Composable
fun PassClockApp(vaultBridge: VaultBridge) {
    val sections = Section.entries

    // Qué página se ve y cuánto se ha deslizado. Al girar el móvil se sigue en la misma sección:
    // se guarda solo el número de página, no lo que hay en ella, así que la contraseña no sale.
    val pagerState = rememberPagerState(initialPage = Section.VAULT.ordinal) { sections.size }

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
        // dejan libre para no quedar debajo de ellos. `consumeWindowInsets` les dice que ese
        // espacio ya está descontado: así, cuando una pantalla deja sitio al teclado
        // (`imePadding`), no vuelve a restar la altura del menú y no queda un hueco de más.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) { page ->
            when (sections[page]) {
                Section.VAULT -> VaultScreen(bridge = vaultBridge)
                Section.GENERATOR -> GeneratorScreen()
                Section.SETTINGS -> SettingsScreen(bridge = vaultBridge)
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el menú de abajo? Así: una entrada por sección, con la elegida resaltada como en el
 * boceto, con la píldora naranja detrás del icono.
 *
 * # Parámetros
 *
 * - [current]: la sección elegida.
 * - [onSelect]: se llama con la sección que se toca.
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
