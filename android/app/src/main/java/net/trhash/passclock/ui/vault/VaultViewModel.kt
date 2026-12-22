package net.trhash.passclock.ui.vault

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.vault.vaultFileExists
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto

/**
 * # Uso
 *
 * ¿Dónde vive la bóveda mientras la app está abierta?
 *
 * En este ViewModel, que sobrevive al giro del móvil y al cambio de sección. La app arranca sin
 * bóveda abierta y la consigue con la contraseña maestra, de acuerdo con los siguientes pasos:
 *
 * 1. Al crearse, mira si ya hay un archivo de bóveda en el móvil ([vaultExists]).
 * 2. Si no lo hay, la persona elige su contraseña maestra y [createVault] crea la bóveda en el
 *    archivo.
 * 3. Si lo hay, la persona escribe su contraseña maestra y [openVault] abre la bóveda con todo lo
 *    que tenía.
 * 4. En los dos casos, la bóveda abierta queda en [bridge].
 *
 * La contraseña maestra no se guarda aquí: entra como parámetro, se entrega al puente y se suelta.
 * Lo que no protege: es un `String` de Kotlin, que no se puede borrar; el recolector de basura la
 * libera cuando quiere (la decisión 0006 lo cuenta).
 *
 * Es un `AndroidViewModel` y no un `ViewModel` normal porque necesita la app para saber dónde está
 * el archivo de la bóveda. Recibe la app y no la pantalla: la pantalla se destruye al girar el
 * móvil, y guardarla aquí la dejaría viva en la memoria.
 *
 * # Parámetros
 *
 * - [application]: la app, que conoce su carpeta privada. Android la entrega sola al crear el
 *   ViewModel con `by viewModels()`.
 */
class VaultViewModel(application: Application) : AndroidViewModel(application) {

    /** La ruta completa del archivo de la bóveda, la que recibe el puente al crearla y al abrirla. */
    private val path: String = vaultFilePath(application)

    /**
     * Si ya hay una bóveda guardada en el móvil. Decide el modo de la pantalla de la contraseña
     * maestra: crear si es `false`, abrir si es `true`.
     *
     * Se mira en el hilo principal, al crearse el ViewModel: es una sola consulta al disco, sin
     * leer el archivo, y la pantalla la necesita antes de poder dibujarse.
     */
    var vaultExists: Boolean by mutableStateOf(vaultFileExists(application))
        private set

    /** La bóveda abierta, o `null` mientras la persona no haya escrito su contraseña maestra. */
    var bridge: VaultBridge? by mutableStateOf(null)
        private set

    /**
     * Si la bóveda se está creando o abriendo. Tarda a propósito, porque es lo que cuesta calcular
     * la llave con Argon2id: mientras tanto la pantalla muestra el loader, y una segunda llamada no
     * hace nada.
     */
    var isWorking: Boolean by mutableStateOf(false)
        private set

    /** El texto del error con el que falló el último intento, o `null` si no hay. */
    var error: String? by mutableStateOf(null)
        private set

    /**
     * # Uso
     *
     * ¿Qué hace «Crear la bóveda» la primera vez que se abre la app?
     *
     * Manda la contraseña maestra al puente, fuera del hilo principal, de acuerdo con los
     * siguientes pasos:
     *
     * 1. Si ya hay una creación o una apertura en camino, no hace nada: así un doble toque no crea
     *    la bóveda dos veces.
     * 2. Borra el error del intento anterior.
     * 3. El puente crea la bóveda y la guarda en el archivo.
     * 4. Si salió bien, la bóveda abierta queda en [bridge] y [vaultExists] pasa a `true`; si no, el
     *    texto del error queda en [error].
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [masterPassword]: la contraseña maestra que eligió la persona.
     */
    fun createVault(masterPassword: String) {
        // 1. Una sola creación a la vez.
        if (isWorking) {
            return
        }
        isWorking = true

        // 2. El error anterior ya no vale.
        error = null

        // 3. viewModelScope: la creación termina aunque la pantalla se cree de nuevo al girar el
        //    móvil.
        viewModelScope.launch {
            when (val result = callBridge { VaultBridge(masterPassword, path) }) {
                // 4. La bóveda abierta, o el texto del error.
                is BridgeResult.Success -> {
                    bridge = result.value
                    vaultExists = true
                }
                is BridgeResult.Failure -> error = result.message
            }
            isWorking = false
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Abrir la bóveda» cuando ya hay una guardada?
     *
     * Manda la contraseña maestra al puente, fuera del hilo principal, de acuerdo con los
     * siguientes pasos:
     *
     * 1. Si ya hay una creación o una apertura en camino, no hace nada.
     * 2. Borra el error del intento anterior.
     * 3. El puente lee el archivo y lo abre con la contraseña maestra.
     * 4. Si salió bien, la bóveda abierta queda en [bridge]; si no (por ejemplo, con una contraseña
     *    maestra equivocada), el texto del error queda en [error].
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [masterPassword]: la contraseña maestra que escribió la persona.
     */
    fun openVault(masterPassword: String) {
        // 1. Una sola apertura a la vez.
        if (isWorking) {
            return
        }
        isWorking = true

        // 2. El error anterior ya no vale.
        error = null

        // Cuidado: `VaultCredentialDto.MasterPassword` es una `data class` y lleva la contraseña
        // maestra. Nunca a un log.
        val credential = VaultCredentialDto.MasterPassword(masterPassword)

        // 3. viewModelScope: la apertura termina aunque la pantalla se cree de nuevo al girar el
        //    móvil.
        viewModelScope.launch {
            when (val result = callBridge { VaultBridge.open(credential, path) }) {
                // 4. La bóveda abierta, o el texto del error.
                is BridgeResult.Success -> bridge = result.value
                is BridgeResult.Failure -> error = result.message
            }
            isWorking = false
        }
    }
}
