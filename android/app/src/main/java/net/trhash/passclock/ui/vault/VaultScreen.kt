package net.trhash.passclock.ui.vault

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.vault.create.NewAccountScreen
import net.trhash.passclock.ui.vault.detail.EntryDetailScreen
import net.trhash.passclock.ui.vault.list.EntryListScreen
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Qué aviso sale en la lista después de guardar una cuenta nueva? Este.
 */
private const val ACCOUNT_SAVED_NOTICE = "Cuenta guardada"

/**
 * # Uso
 *
 * ¿Qué pantallas hay dentro de la sección Bóveda? Las de este enum: la lista, el detalle de una
 * entrada y el formulario de una cuenta nueva.
 */
private enum class VaultPage { LIST, DETAIL, NEW_ACCOUNT }

/**
 * # Uso
 *
 * ¿Qué se ve en la sección Bóveda? Lo que decide esta pantalla: elige cuál de sus pantallas se ve
 * (la lista, el detalle o el formulario), las cambia cuando una de ellas avisa, y muestra abajo los
 * avisos de la sección.
 *
 * Qué pantalla se ve, y qué entrada está abierta en el detalle, se guarda con `rememberSaveable`:
 * sigue igual al girar el móvil y al volver de otra sección. No son secretos (el identificador de
 * una entrada es un número al azar), así que pueden guardarse fuera de la app.
 *
 * # Parámetros
 *
 * - [bridge]: la bóveda. La recibe en vez de crearla porque la guarda el `VaultViewModel`, para que
 *   no se pierda al cambiar de sección ni al girar el móvil.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun VaultScreen(bridge: VaultBridge, modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableStateOf(VaultPage.LIST) }

    // El identificador de la entrada abierta en el detalle. Se elige a la vez que la página
    // DETAIL, así que con esa página nunca está vacío.
    var openEntryId by rememberSaveable { mutableStateOf<String?>(null) }

    // Los avisos de abajo, como en el generador. `scope` permite lanzarlos desde un botón.
    val notices = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        when (page) {
            VaultPage.LIST -> EntryListScreen(
                bridge = bridge,
                onOpenEntry = { id ->
                    openEntryId = id
                    page = VaultPage.DETAIL
                },
                onCreate = { entryType -> page = formFor(entryType) },
            )
            VaultPage.DETAIL -> {
                val id = openEntryId
                if (id != null) {
                    EntryDetailScreen(
                        bridge = bridge,
                        id = id,
                        onBack = {
                            openEntryId = null
                            page = VaultPage.LIST
                        },
                    )
                }
            }
            VaultPage.NEW_ACCOUNT -> NewAccountScreen(
                bridge = bridge,
                onClose = { page = VaultPage.LIST },
                onSaved = {
                    page = VaultPage.LIST
                    scope.launch {
                        notices.currentSnackbarData?.dismiss()
                        notices.showSnackbar(ACCOUNT_SAVED_NOTICE)
                    }
                },
            )
        }

        SnackbarHost(
            hostState = notices,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        ) { notice ->
            InfoNotice(message = notice.visuals.message)
        }
    }
}

/**
 * # Uso
 *
 * ¿Qué formulario se abre al elegir un tipo en «¿Qué quieres guardar?»? El que devuelve esta
 * función: el de cada tipo.
 *
 * # Parámetros
 *
 * - [entryType]: el tipo elegido.
 *
 * # Return
 *
 * La pantalla del formulario de ese tipo.
 */
private fun formFor(entryType: VaultEntryType): VaultPage =
    // Sin `else` a propósito: un tipo nuevo no compila hasta tener su formulario.
    when (entryType) {
        VaultEntryType.ACCOUNT -> VaultPage.NEW_ACCOUNT
    }
