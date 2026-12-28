package net.trhash.passclock.ui.vault

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.recovery.deleteRecoveryCodeCopy
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.vault.vaultFileExists
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto

/**
 * # Uso
 *
 * ¿Cuánto dura, como mínimo, «Abriendo tu bóveda…»? 2 segundos. La bóveda se abre en mucho menos, y
 * sin este mínimo la pantalla no llegaría a verse.
 */
private const val MIN_OPEN_MILLIS = 2000L

/**
 * # Uso
 *
 * ¿Dónde vive la bóveda mientras la app está abierta?
 *
 * En este ViewModel, que sobrevive al giro del móvil y al cambio de sección. Guarda un solo dato,
 * [state], que dice en qué punto está la persona, y lo cambia de acuerdo con los siguientes pasos:
 *
 * 1. Al crearse, mira si ya hay un archivo de bóveda en el móvil.
 * 2. Si no lo hay, empieza el primer arranque, que lleva `SetupViewModel`. Cuando termina, entrega
 *    aquí la bóveda nueva con [enterVault].
 * 3. Si lo hay, la persona escribe su contraseña maestra y [openVault] abre la bóveda con todo lo
 *    que tenía.
 * 4. Si la olvidó, [startRecovery] empieza la recuperación, que lleva `RecoverAccessViewModel`. Al
 *    terminar también entrega la bóveda con [enterVault].
 * 5. En todos los casos, la bóveda abierta queda en [AccessState.Open].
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

    /** La ruta completa del archivo de la bóveda, la que recibe el puente al abrirla. */
    private val path: String = vaultFilePath(application)

    /**
     * El chip del móvil. El puente lo usa al abrir la bóveda, porque la contraseña maestra solo la
     * abre en el móvil donde se creó.
     */
    private val deviceChip: AndroidDeviceChip = AndroidDeviceChip()

    /** El trabajo de abrir la bóveda. Solo hay uno a la vez: un doble toque no lo repite. */
    private var work: Job? = null

    /**
     * En qué punto está la persona. De él depende qué se ve.
     *
     * Al arrancar se mira en el hilo principal si hay bóveda, porque es una sola consulta al disco,
     * sin leer el archivo, y hace falta antes de dibujar la primera pantalla.
     */
    var state: AccessState by mutableStateOf<AccessState>(
        if (vaultFileExists(application)) AccessState.Locked() else AccessState.SettingUp,
    )
        private set

    init {
        // Por si la app se cerró después de compartir el código de recuperación y antes de
        // confirmarlo: su copia temporal no debe quedarse en el móvil.
        deleteRecoveryCodeCopy(application)
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando termina el primer arranque o la recuperación? La bóveda, que ya está
     * abierta, se guarda aquí y se entra en la app.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     */
    fun enterVault(bridge: VaultBridge) {
        state = AccessState.Open(bridge)
    }

    /**
     * # Uso
     *
     * ¿Qué hacen «Olvidé mi contraseña maestra» y «Usar mi código de recuperación»? Los dos llevan
     * a dar el código. Si la bóveda no está cerrada, no hace nada.
     */
    fun startRecovery() {
        if (state !is AccessState.Locked) {
            return
        }

        state = AccessState.RecoveringAccess
    }

    /**
     * # Uso
     *
     * ¿Qué pasa si la persona sale de la recuperación sin terminarla? Vuelve a la bóveda cerrada,
     * que no ha cambiado.
     */
    fun cancelRecovery() {
        if (state !is AccessState.RecoveringAccess) {
            return
        }

        state = AccessState.Locked()
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Abrir la bóveda» cuando ya hay una guardada?
     *
     * Manda la contraseña maestra al puente, fuera del hilo principal, de acuerdo con los
     * siguientes pasos:
     *
     * 1. Si ya hay un trabajo en camino, no hace nada.
     * 2. Muestra «Abriendo tu bóveda…».
     * 3. El puente lee el archivo y lo abre con la contraseña maestra y el chip del móvil.
     * 4. Cuando la pantalla de carga ya se vio, la bóveda queda abierta. Si falló (por ejemplo, con
     *    una contraseña maestra equivocada), se vuelve a pedir la contraseña maestra con el error.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [masterPassword]: la contraseña maestra que escribió la persona.
     */
    fun openVault(masterPassword: String) {
        // 1. Un solo trabajo a la vez.
        if (work?.isActive == true) {
            return
        }

        // 2. La pantalla de carga.
        state = AccessState.OpeningVault

        // Cuidado: `VaultCredentialDto.MasterPassword` es una `data class` y lleva la contraseña
        // maestra. Nunca a un log.
        val credential = VaultCredentialDto.MasterPassword(masterPassword)

        // viewModelScope: el trabajo termina aunque la pantalla se cree de nuevo al girar el móvil.
        work = viewModelScope.launch {
            val minimumTime: Job = launch { delay(MIN_OPEN_MILLIS) }

            // 3. Abrir la bóveda.
            val result: BridgeResult<VaultBridge> = callBridge {
                VaultBridge.open(credential, path, deviceChip)
            }

            // 4. La bóveda abierta, o el error. Los dos esperan lo mismo: si el error saltara
            // antes, el formulario se iría y volvería en un parpadeo.
            minimumTime.join()
            state = when (result) {
                is BridgeResult.Success -> AccessState.Open(result.value)
                is BridgeResult.Failure -> AccessState.Locked(masterPasswordError(result.error))
            }
        }
    }
}
