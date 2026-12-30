package net.trhash.passclock.ui.settings

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.trhash.passclock.biometric.BiometricAnswer
import net.trhash.passclock.biometric.BiometricStatus
import net.trhash.passclock.biometric.activateBiometrics
import net.trhash.passclock.biometric.biometricStatus
import net.trhash.passclock.biometric.removeBiometrics
import net.trhash.passclock.masterpassword.confirmMasterPassword
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.ui.vault.CredentialError
import net.trhash.passclock.ui.vault.activationError
import net.trhash.passclock.ui.vault.masterPasswordError
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultLockTypeDto
import uniffi.passclock_mobile.listVaultLocks

/**
 * # Uso
 *
 * ¿Quién enciende y apaga la biometría en Ajustes?
 *
 * Este ViewModel, que sobrevive al giro del móvil y al cambio de sección. Para encenderla pide
 * antes la contraseña maestra; para apagarla basta con confirmarlo, porque quitar una forma de
 * entrar no le abre la puerta a nadie.
 *
 * La contraseña maestra no se guarda aquí: entra como parámetro, se comprueba y se suelta. La
 * bóveda tampoco: la guarda `VaultViewModel`, y cada función la recibe.
 *
 * # Parámetros
 *
 * - [application]: la app, que conoce su carpeta privada. Android la entrega sola al crear el
 *   ViewModel con `viewModel()`.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    /** La ruta completa del archivo de la bóveda, donde se mira qué candados tiene. */
    private val path: String = vaultFilePath(application)

    /** El trabajo en camino: mirar cómo está la biometría, encenderla o apagarla. Uno a la vez. */
    private var work: Job? = null

    /** Si la biometría está encendida, o `null` mientras no se sabe. */
    var isBiometricsActivated: Boolean? by mutableStateOf<Boolean?>(null)
        private set

    /** Si este móvil puede usar la biometría ahora mismo. */
    var hasBiometrics: Boolean by mutableStateOf(false)
        private set

    /** La ventana que está abierta encima de Ajustes, o `null` si no hay ninguna. */
    var dialog: SettingsDialog? by mutableStateOf<SettingsDialog?>(null)
        private set

    /** Por qué no se pudo encender o apagar la última vez, o `null` si no hay nada que avisar. */
    var error: CredentialError.OnCard? by mutableStateOf<CredentialError.OnCard?>(null)
        private set

    /**
     * # Uso
     *
     * ¿Cómo está la biometría ahora mismo?
     *
     * Se mira al entrar en Ajustes y al volver a la app, porque la persona puede haber registrado
     * o borrado sus huellas en los ajustes del móvil mientras tanto. Sigue estos pasos:
     *
     * 1. Si hay un trabajo en camino, no hace nada: ese trabajo ya dirá cómo quedó.
     * 2. Pregunta al móvil si puede usarla.
     * 3. Mira en el archivo de la bóveda si tiene su candado.
     * 4. Si lo tiene, pero ya no queda ninguna registrada en el móvil, lo quita: nadie puede
     *    abrirlo. Si no se pudo quitar, sigue encendida, y se intenta la próxima vez.
     *
     * La función vuelve enseguida; las respuestas llegan después.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     */
    fun refresh(bridge: VaultBridge) {
        // 1. Un solo trabajo a la vez.
        if (work?.isActive == true) {
            return
        }

        work = viewModelScope.launch {
            // 2. El móvil.
            val status: BiometricStatus = withContext(Dispatchers.IO) {
                biometricStatus(getApplication<Application>())
            }
            hasBiometrics = status == BiometricStatus.AVAILABLE

            // 3. La bóveda. Si su archivo no se puede leer, el interruptor se queda como estaba.
            val locks: BridgeResult<List<VaultLockTypeDto>> = callBridge { listVaultLocks(path) }
            if (locks !is BridgeResult.Success) {
                return@launch
            }
            val hasLock: Boolean = VaultLockTypeDto.BIOMETRIC in locks.value

            // 4. El candado que ya nadie puede abrir.
            if (hasLock && status == BiometricStatus.NOT_ENROLLED) {
                val removal: BridgeResult<Unit> = removeBiometrics(bridge)
                isBiometricsActivated = removal is BridgeResult.Failure

                // Por si estaba abierta la de quitarla: ya no hay nada que quitar.
                dialog = null
            } else {
                isBiometricsActivated = hasLock
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué pasa al tocar el interruptor? Todavía no cambia nada: se abre la ventana que toca, la de
     * la contraseña maestra para encender o la de confirmar para apagar.
     */
    fun askToChangeBiometrics() {
        if (work?.isActive == true) {
            return
        }

        error = null
        dialog = if (isBiometricsActivated == true) {
            SettingsDialog.RemovingBiometrics
        } else {
            SettingsDialog.ConfirmingMasterPassword()
        }
    }

    /**
     * # Uso
     *
     * ¿Qué pasa si la persona cancela una ventana? Se cierra y no cambia nada. Si se estaba
     * comprobando la contraseña maestra, se deja.
     */
    fun closeDialog() {
        // Sin ventana, lo que hay en camino ya es encender la biometría, y eso no se interrumpe.
        if (dialog == null) {
            return
        }

        work?.cancel()
        dialog = null
    }

    /**
     * # Uso
     *
     * ¿Cómo se enciende la biometría?
     *
     * De acuerdo con los siguientes pasos:
     *
     * 1. Si la ventana ya se cerró o hay un trabajo en camino, no hace nada.
     * 2. Comprueba la contraseña maestra. Si no es correcta, la ventana sigue abierta y lo dice.
     * 3. Cierra la ventana y llama a `activateBiometrics`, que pide la huella o la cara.
     * 4. Enciende el interruptor si se activó. Si no, dice por qué.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     * - [masterPassword]: la contraseña maestra que escribió la persona.
     */
    fun startActivation(bridge: VaultBridge, masterPassword: String) {
        // 1. Un solo trabajo a la vez.
        if (dialog !is SettingsDialog.ConfirmingMasterPassword || work?.isActive == true) {
            return
        }

        dialog = SettingsDialog.ConfirmingMasterPassword(isChecking = true)

        work = viewModelScope.launch {
            // 2. La contraseña maestra.
            val confirmation: BridgeResult<Unit> = confirmMasterPassword(masterPassword, path)
            if (confirmation is BridgeResult.Failure) {
                dialog = SettingsDialog.ConfirmingMasterPassword(
                    error = masterPasswordError(confirmation.error),
                )
                return@launch
            }

            // 3. La biometría. Recibe la app y no la pantalla: al girar el móvil, la pantalla se
            // destruye, y la ventana de Android sigue abierta.
            dialog = null
            val answer: BiometricAnswer = activateBiometrics(bridge, getApplication<Application>())

            // 4. Cómo quedó.
            if (answer == BiometricAnswer.CONFIRMED) {
                isBiometricsActivated = true
            }
            error = activationError(answer)
        }
    }

    /**
     * # Uso
     *
     * ¿Cómo se apaga la biometría? Se cierra la ventana y se llama a `removeBiometrics`. Si no se
     * pudo quitar, el interruptor sigue encendido y se avisa.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     */
    fun remove(bridge: VaultBridge) {
        if (dialog !is SettingsDialog.RemovingBiometrics || work?.isActive == true) {
            return
        }

        dialog = null

        work = viewModelScope.launch {
            when (removeBiometrics(bridge)) {
                is BridgeResult.Success -> isBiometricsActivated = false
                is BridgeResult.Failure -> error = CredentialError.OnCard(
                    message = "No se pudo quitar la biometría.",
                    detail = "Sigue activada. Inténtalo de nuevo.",
                )
            }
        }
    }
}
