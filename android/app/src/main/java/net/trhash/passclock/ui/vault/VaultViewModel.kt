package net.trhash.passclock.ui.vault

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.trhash.passclock.biometric.BiometricAnswer
import net.trhash.passclock.biometric.BiometricOpening
import net.trhash.passclock.biometric.BiometricStatus
import net.trhash.passclock.biometric.activateBiometrics
import net.trhash.passclock.biometric.biometricStatus
import net.trhash.passclock.biometric.openWithBiometrics
import net.trhash.passclock.biometric.removeBiometrics
import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.recovery.deleteRecoveryCodeCopy
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.vault.vaultFileExists
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto
import uniffi.passclock_mobile.VaultLockTypeDto
import uniffi.passclock_mobile.listVaultLocks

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
 * 5. Si activó la biometría, [openVaultWithBiometrics] la abre sin la contraseña maestra. Cuando la
 *    biometría dejó de servir, se entra con la contraseña maestra o con el código de recuperación,
 *    y se ofrece activarla otra vez si el móvil la puede usar.
 * 6. En todos los casos, la bóveda abierta queda en [AccessState.Open].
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

    /**
     * El trabajo en camino: abrir la bóveda o activar otra vez la biometría. Solo hay uno a la vez:
     * un doble toque no lo repite.
     */
    private var work: Job? = null

    /**
     * Si la ventana de la biometría ya salió sola. Solo lo hace una vez: quien la cierra no la
     * vuelve a ver al girar el móvil, y tiene el botón.
     */
    private var wasWindowOffered: Boolean = false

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

    /** Si la bóveda cerrada se puede abrir con la biometría. Se mira en [findBiometricLock]. */
    var biometricAccess: BiometricAccess by mutableStateOf(BiometricAccess.NOT_ACTIVATED)
        private set

    /** Si la bóveda tiene un candado de la biometría que ya nadie puede abrir. */
    private val hasUselessBiometricLock: Boolean
        // Sin `else` a propósito: si se añade un caso, la app no compila hasta decidir qué toca.
        get() = when (biometricAccess) {
            BiometricAccess.NOT_ACTIVATED,
            BiometricAccess.READY -> false

            BiometricAccess.LOST,
            BiometricAccess.NOT_ENROLLED -> true
        }

    init {
        // Por si la app se cerró después de compartir el código de recuperación y antes de
        // confirmarlo: su copia temporal no debe quedarse en el móvil.
        deleteRecoveryCodeCopy(application)

        if (state is AccessState.Locked) {
            findBiometricLock()
        }
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando termina el primer arranque o la recuperación?
     *
     * La bóveda, que ya está abierta, se guarda aquí de acuerdo con los siguientes pasos:
     *
     * 1. Si la biometría no dejó de servir, se entra en la app.
     * 2. Si dejó de servir, muestra «Abriendo tu bóveda…» mientras [stateAfterOpening] quita su
     *    candado y decide si se ofrece activarla otra vez. Solo pasa al entrar con el código de
     *    recuperación.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     */
    fun enterVault(bridge: VaultBridge) {
        // 1. No hay nada que arreglar.
        if (!hasUselessBiometricLock) {
            state = AccessState.Open(bridge)
            return
        }

        // 2. Lo mismo que al entrar con la contraseña maestra.
        state = AccessState.OpeningVault

        work = viewModelScope.launch {
            val minimumTime: Job = launch { delay(MIN_OPEN_MILLIS) }
            val nextState: AccessState = stateAfterOpening(bridge)

            minimumTime.join()
            state = nextState
        }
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
     * 4. Si se abrió, decide qué toca con [stateAfterOpening]. Si falló (por ejemplo, con una
     *    contraseña maestra equivocada), se vuelve a pedir la contraseña maestra con el error.
     * 5. Lo muestra cuando la pantalla de carga ya se vio.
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

            // 4. La bóveda abierta, o el error.
            val nextState: AccessState = when (result) {
                is BridgeResult.Success -> stateAfterOpening(result.value)
                is BridgeResult.Failure -> AccessState.Locked(masterPasswordError(result.error))
            }

            // 5. Los dos esperan lo mismo: si el error saltara antes, el formulario se iría y
            // volvería en un parpadeo.
            minimumTime.join()
            state = nextState
        }
    }

    /**
     * # Uso
     *
     * ¿Cuándo sale sola la ventana de la biometría? La primera vez que se ve la bóveda cerrada,
     * para que la persona solo tenga que poner el dedo. Si ya salió, no hace nada.
     */
    fun offerBiometrics() {
        if (wasWindowOffered) {
            return
        }

        wasWindowOffered = true
        openVaultWithBiometrics()
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Usar mi biometría»?
     *
     * Abre la bóveda con la biometría, de acuerdo con los siguientes pasos:
     *
     * 1. Si la bóveda no está cerrada o ya hay un trabajo en camino, no hace nada.
     * 2. Llama a `openWithBiometrics`, que muestra la ventana de Android y espera a la persona.
     * 3. Si se abrió, muestra «Abriendo tu bóveda…» y entra, igual que con la contraseña maestra.
     * 4. Si la biometría dejó de servir, o ya no queda ninguna registrada en el móvil, la pantalla
     *    lo explica y pide la contraseña maestra.
     * 5. Si no se abrió esta vez, la bóveda sigue cerrada, con el error si lo hubo.
     *
     * La función vuelve enseguida; el resultado llega después.
     */
    fun openVaultWithBiometrics() {
        // 1. Un solo trabajo a la vez.
        if (state !is AccessState.Locked || work?.isActive == true) {
            return
        }

        work = viewModelScope.launch {
            // 2. Recibe la app y no la pantalla: al girar el móvil, la pantalla se destruye, y la
            // ventana de Android sigue abierta.
            val opening: BiometricOpening = openWithBiometrics(path, getApplication<Application>())

            // Sin `else` a propósito: si se añade un caso, la app no compila hasta decidir qué
            // toca.
            when (opening) {
                // 3. La misma transición que con la contraseña maestra.
                is BiometricOpening.Opened -> {
                    state = AccessState.OpeningVault
                    delay(MIN_OPEN_MILLIS)
                    state = AccessState.Open(opening.vault)
                }

                // 4. Dejó de servir.
                is BiometricOpening.KeyLost -> {
                    biometricAccess = BiometricAccess.LOST
                    state = AccessState.Locked()
                }

                // 4. Ya no queda ninguna registrada.
                is BiometricOpening.NotEnrolled -> {
                    biometricAccess = BiometricAccess.NOT_ENROLLED
                    state = AccessState.Locked()
                }

                // 5. Esta vez no.
                is BiometricOpening.NotOpened -> {
                    state = AccessState.Locked(openingError(opening.answer))
                }
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Activar» cuando la biometría dejó de servir? Llama a `activateBiometrics` con la
     * bóveda ya abierta. Si se activó, entra. Si no, la pantalla sigue ahí, con el error si lo
     * hubo.
     *
     * La función vuelve enseguida; el resultado llega después.
     */
    fun startReactivation() {
        val currentState: AccessState = state
        if (currentState !is AccessState.ReactivatingBiometrics || work?.isActive == true) {
            return
        }

        val bridge: VaultBridge = currentState.bridge

        work = viewModelScope.launch {
            val answer: BiometricAnswer = activateBiometrics(bridge, getApplication<Application>())

            state = if (answer == BiometricAnswer.CONFIRMED) {
                AccessState.Open(bridge)
            } else {
                AccessState.ReactivatingBiometrics(bridge, activationError(answer))
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Ahora no»? Entra en la bóveda sin activar la biometría. Mientras se está activando
     * no hace nada.
     */
    fun skipReactivation() {
        val currentState: AccessState = state
        if (currentState !is AccessState.ReactivatingBiometrics || work?.isActive == true) {
            return
        }

        state = AccessState.Open(currentState.bridge)
    }

    /**
     * # Uso
     *
     * ¿La bóveda guardada se abre con la biometría? Lo dice su archivo, donde están los candados
     * sin cifrar.
     *
     * Si el archivo no se puede leer, no se ofrece la biometría ni se avisa aquí: el mensaje exacto
     * sale cuando la persona escribe su contraseña maestra.
     *
     * La función vuelve enseguida; la respuesta llega después a [biometricAccess].
     */
    private fun findBiometricLock() {
        viewModelScope.launch {
            val locks: BridgeResult<List<VaultLockTypeDto>> = callBridge { listVaultLocks(path) }

            if (locks is BridgeResult.Success && VaultLockTypeDto.BIOMETRIC in locks.value) {
                biometricAccess = BiometricAccess.READY
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué toca cuando la contraseña maestra o el código de recuperación ya abrieron la bóveda?
     *
     * Casi siempre, entrar. Si la biometría dejó de servir, se arregla antes, de acuerdo con los
     * siguientes pasos:
     *
     * 1. Se quita su candado, que ya nadie puede abrir. Así, si la persona no quiere activarla otra
     *    vez, la biometría queda apagada y el aviso no vuelve a salir. Si no se pudo quitar, se
     *    entra igual, y se intenta la próxima vez.
     * 2. Se ofrece activarla otra vez, si el móvil la puede usar.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     *
     * # Return
     *
     * [AccessState.ReactivatingBiometrics] si hay que ofrecerla; si no, [AccessState.Open].
     */
    private suspend fun stateAfterOpening(bridge: VaultBridge): AccessState {
        if (!hasUselessBiometricLock) {
            return AccessState.Open(bridge)
        }

        // 1. El candado viejo.
        if (removeBiometrics(bridge) is BridgeResult.Failure) {
            return AccessState.Open(bridge)
        }
        biometricAccess = BiometricAccess.NOT_ACTIVATED

        // 2. Ofrecerla otra vez.
        val hasBiometrics: Boolean = withContext(Dispatchers.IO) {
            biometricStatus(getApplication<Application>()) == BiometricStatus.AVAILABLE
        }
        return if (hasBiometrics) {
            AccessState.ReactivatingBiometrics(bridge)
        } else {
            AccessState.Open(bridge)
        }
    }
}
