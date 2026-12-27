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
import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.chip.MASTER_PASSWORD_KEY_NAME
import net.trhash.passclock.chip.createMasterPasswordKey
import net.trhash.passclock.chip.isSecureHardware
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.vault.vaultFileExists
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.DeviceChipException
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto
import uniffi.passclock_mobile.generateRecoveryCode

/**
 * # Uso
 *
 * ¿Cuánto dura, como mínimo, «Comprobando tu móvil…»? 3 segundos. Android suele contestar mucho antes,
 * y sin este mínimo no daría tiempo a leerla.
 *
 * Es más que las frases de la transición porque cuenta desde que la app arranca, y parte de ese
 * tiempo se va antes de que se dibuje la primera pantalla.
 */
private const val MIN_CHECK_MILLIS = 3000L

/**
 * # Uso
 *
 * ¿Cuánto se ve, como mínimo, cada frase de la transición de crear la bóveda? 2,5 segundos, para que
 * dé tiempo a leerla.
 */
private const val PHRASE_MILLIS = 2500L

/**
 * # Uso
 *
 * ¿Cuánto se ve «Tu bóveda está lista» antes de entrar? 2 segundos, que incluyen el cierre de los
 * aros.
 */
private const val READY_MILLIS = 2000L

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
 * 2. Si no lo hay, comprueba el móvil con [checkDevice]. Si sirve, la persona elige su contraseña
 *    maestra y [createVault] crea la bóveda.
 * 3. Si lo hay, la persona escribe su contraseña maestra y [openVault] abre la bóveda con todo lo
 *    que tenía.
 * 4. En los dos casos, la bóveda abierta queda en [AccessState.Open].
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
     * El chip del móvil. El puente lo usa al crear y al abrir la bóveda, para que la contraseña
     * maestra solo la abra en este móvil.
     */
    private val deviceChip: AndroidDeviceChip = AndroidDeviceChip()

    /**
     * El trabajo en camino: comprobar el móvil, crear la bóveda o abrirla. Solo hay uno a la vez, así
     * que un doble toque no lo repite.
     */
    private var work: Job? = null

    /** En qué punto está la persona. De él depende qué pantalla se ve. */
    var state: AccessState by mutableStateOf<AccessState>(AccessState.CheckingDevice)
        private set

    init {
        // Se mira en el hilo principal porque es una sola consulta al disco, sin leer el archivo, y
        // hace falta antes de dibujar la primera pantalla.
        if (vaultFileExists(application)) {
            state = AccessState.Locked()
        } else {
            checkDevice()
        }
    }

    /**
     * # Uso
     *
     * ¿Este móvil puede proteger la bóveda?
     *
     * Se comprueba la primera vez, antes de que la persona escriba nada, y otra vez cuando pulsa
     * «Intentar de nuevo». Sigue estos pasos:
     *
     * 1. Si ya hay un trabajo en camino, no hace nada.
     * 2. Muestra «Comprobando tu móvil…».
     * 3. Crea la llave de Android, si no existe, y pregunta si la protege la zona segura.
     * 4. Según la respuesta, pasa a elegir la contraseña maestra, avisa de que el móvil no sirve o
     *    avisa de que no se pudo comprobar.
     *
     * Solo se llama cuando todavía no hay bóveda. Con una ya guardada, crear una llave nueva dejaría
     * sin abrir el candado hecho con la anterior.
     *
     * La función vuelve enseguida; el resultado llega después.
     */
    fun checkDevice() {
        // 1. Un solo trabajo a la vez.
        if (isWorking()) {
            return
        }

        // 2. La pantalla de carga.
        state = AccessState.CheckingDevice

        // viewModelScope: el trabajo termina aunque la pantalla se cree de nuevo al girar el móvil.
        work = viewModelScope.launch {
            val minimumTime: Job = launch { delay(MIN_CHECK_MILLIS) }

            // 3. La llave y la pregunta.
            val checkedState: AccessState = checkSecureHardware()

            // 4. La pantalla que toca, cuando ya se vio la de carga.
            minimumTime.join()
            state = checkedState
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Crear la bóveda» la primera vez que se abre la app?
     *
     * Manda la contraseña maestra al puente, fuera del hilo principal, de acuerdo con los
     * siguientes pasos:
     *
     * 1. Si ya hay un trabajo en camino, no hace nada: así un doble toque no crea la bóveda dos
     *    veces.
     * 2. Muestra «Construyendo tu bóveda…».
     * 3. El puente genera un código de recuperación, crea la bóveda con él, con la contraseña
     *    maestra y con el chip del móvil, y la guarda en el archivo.
     * 4. Si falló, se avisa enseguida, sin esperar al resto de la transición.
     * 5. Si salió bien, pasan las otras dos frases y la bóveda queda abierta.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * Temporal: la persona todavía no ve el código de recuperación, así que nadie puede usarlo. Se
     * genera porque una bóveda no se puede crear sin él; la pantalla que lo enseña llegará con el
     * resto del primer arranque.
     *
     * # Parámetros
     *
     * - [masterPassword]: la contraseña maestra que eligió la persona.
     */
    fun createVault(masterPassword: String) {
        // 1. Un solo trabajo a la vez.
        if (isWorking()) {
            return
        }

        // 2. La primera frase.
        state = AccessState.CreatingVault(CreationStep.BUILDING)

        work = viewModelScope.launch {
            val phraseTime: Job = launch { delay(PHRASE_MILLIS) }

            // 3. Crear la bóveda.
            val result: BridgeResult<VaultBridge> = callBridge {
                // El código es un secreto: va directo al puente y no se guarda en ningún sitio.
                VaultBridge(masterPassword, generateRecoveryCode(), path, deviceChip)
            }

            when (result) {
                // 4. Falló: ya no hay nada que esperar.
                is BridgeResult.Failure -> {
                    phraseTime.cancel()
                    state = creationFailure(result)
                }

                // 5. La bóveda ya está en el archivo: lo que queda es la transición.
                is BridgeResult.Success -> {
                    phraseTime.join()
                    state = AccessState.CreatingVault(CreationStep.PREPARING)
                    delay(PHRASE_MILLIS)
                    state = AccessState.CreatingVault(CreationStep.READY)
                    delay(READY_MILLIS)
                    state = AccessState.Open(result.value)
                }
            }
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
        if (isWorking()) {
            return
        }

        // 2. La pantalla de carga.
        state = AccessState.OpeningVault

        // Cuidado: `VaultCredentialDto.MasterPassword` es una `data class` y lleva la contraseña
        // maestra. Nunca a un log.
        val credential = VaultCredentialDto.MasterPassword(masterPassword)

        work = viewModelScope.launch {
            val minimumTime: Job = launch { delay(MIN_OPEN_MILLIS) }

            // 3. Abrir la bóveda.
            val result: BridgeResult<VaultBridge> = callBridge {
                VaultBridge.open(credential, path, deviceChip)
            }

            // 4. La bóveda abierta, o el error. Los dos esperan lo mismo: si el error saltara antes,
            // el formulario se iría y volvería en un parpadeo.
            minimumTime.join()
            state = when (result) {
                is BridgeResult.Success -> AccessState.Open(result.value)
                is BridgeResult.Failure -> AccessState.Locked(masterPasswordError(result.error))
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Hay un trabajo en camino? Mientras lo haya, no empieza otro.
     *
     * # Return
     *
     * `true` si se está comprobando el móvil, creando la bóveda o abriéndola.
     */
    private fun isWorking(): Boolean = work?.isActive == true

    /**
     * # Uso
     *
     * ¿Qué toca después de comprobar el móvil?
     *
     * Lo decide en un hilo de fondo, porque hablar con el almacén de llaves de Android puede tardar,
     * de acuerdo con los siguientes pasos:
     *
     * 1. Crea la llave de la contraseña maestra, si no existe.
     * 2. Pregunta si la protege la zona segura.
     *
     * # Return
     *
     * - [AccessState.ChoosingPassword] si el móvil sirve.
     * - [AccessState.DeviceNotSupported] si la llave no quedó en la zona segura.
     * - [AccessState.DeviceCheckFailed] si Android falló en cualquiera de los dos pasos.
     */
    private suspend fun checkSecureHardware(): AccessState =
        withContext(Dispatchers.IO) {
            try {
                // 1. Crear la llave.
                createMasterPasswordKey()

                // 2. Preguntar quién la protege.
                if (isSecureHardware(MASTER_PASSWORD_KEY_NAME)) {
                    AccessState.ChoosingPassword()
                } else {
                    AccessState.DeviceNotSupported
                }
            } catch (error: DeviceChipException) {
                AccessState.DeviceCheckFailed
            }
        }

    /**
     * # Uso
     *
     * ¿Qué toca cuando no se pudo crear la bóveda?
     *
     * Depende de quién falló. Si fue el chip, se avisa en su propia pantalla, porque la contraseña
     * maestra estaba bien. Con cualquier otro error se vuelve al formulario, con su texto.
     *
     * # Parámetros
     *
     * - [failure]: el error con el que falló el puente.
     *
     * # Return
     *
     * [AccessState.CreationFailed] si falló el chip; si no, [AccessState.ChoosingPassword] con el
     * texto del error.
     */
    private fun creationFailure(failure: BridgeResult.Failure): AccessState {
        val isChipError: Boolean = failure.error is MobileException.ChipFailedException ||
            failure.error is MobileException.ChipKeyLostException

        return if (isChipError) {
            AccessState.CreationFailed
        } else {
            AccessState.ChoosingPassword(masterPasswordError(failure.error))
        }
    }
}
