package net.trhash.passclock.ui.recovery

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.chip.createMasterPasswordKey
import net.trhash.passclock.recovery.readRecoveryCode
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.ui.components.PHRASE_MILLIS
import net.trhash.passclock.ui.credentials.NewCredentials
import net.trhash.passclock.ui.credentials.VaultCredentials
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.DeviceChipException
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.RecoveryAccessDto
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto
import kotlin.time.Duration.Companion.milliseconds

/**
 * # Uso
 *
 * ¿Quién lleva a la persona que olvidó su contraseña maestra hasta que vuelve a entrar en su
 * bóveda?
 *
 * Este ViewModel, que sobrevive al giro del móvil. Lo importante está en [state], que dice en qué
 * punto está la persona, y cada función de aquí la lleva al siguiente. El recorrido completo está
 * en [RecoverAccessState].
 *
 * El código de recuperación y las credenciales nuevas esperan aquí en la memoria, nunca en el
 * disco, y se sueltan en cuanto dejan de hacer falta o la persona sale. Son `String` de Kotlin, que
 * no se pueden borrar; el recolector de basura los libera cuando quiere (la decisión 0006 lo
 * cuenta).
 *
 * # Parámetros
 *
 * - [application]: la app, que conoce su carpeta privada y puede abrir el archivo que elige la
 *   persona. Android la entrega sola al crear el ViewModel con `by viewModels()`.
 */
class RecoverAccessViewModel(application: Application) : AndroidViewModel(application) {

    /** La ruta completa del archivo de la bóveda, la que recibe el puente al abrirla. */
    private val path: String = vaultFilePath(application)

    /**
     * El chip del móvil. El código de recuperación abre la bóveda sin él, pero hace falta para el
     * candado de la contraseña maestra nueva.
     */
    private val deviceChip: AndroidDeviceChip = AndroidDeviceChip()

    /** El trabajo en camino: leer el archivo, abrir la bóveda o cambiar los candados. */
    private var work: Job? = null

    /** La contraseña maestra y el código de recuperación nuevos, mientras la persona los elige. */
    val credentials: NewCredentials = NewCredentials(application)

    /**
     * El código que la persona escribe a mano, sin espacios. Está aquí y no en la pantalla para que
     * al girar el móvil no se pierdan los 64 caracteres.
     */
    var typedCode: String by mutableStateOf("")
        private set

    /** En qué punto está la persona. De él depende qué pantalla se ve. */
    var state: RecoverAccessState by mutableStateOf<RecoverAccessState>(
        RecoverAccessState.EnteringCode(),
    )
        private set

    /**
     * # Uso
     *
     * ¿Dónde queda lo que la persona va escribiendo? En [typedCode], con esta función.
     *
     * # Parámetros
     *
     * - [code]: todo lo escrito hasta ahora, ya limpio.
     */
    fun updateTypedCode(code: String) {
        typedCode = code
    }

    /**
     * # Uso
     *
     * ¿Cómo se saca el código del archivo que eligió la persona?
     *
     * Se lee en un hilo de fondo, porque el archivo puede estar en una USB o en la nube. Si está
     * bien, el código queda guardado y la pantalla dice que ya lo leyó. Si no, dice qué pasó.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [uri]: la dirección del archivo, la que da la ventana de Android.
     */
    fun readFile(uri: Uri) {
        if (work?.isActive == true || state !is RecoverAccessState.EnteringCode) {
            return
        }

        work = viewModelScope.launch {
            state = withContext(Dispatchers.IO) {
                try {
                    val code: String = readRecoveryCode(uri, getApplication<Application>())
                    RecoverAccessState.EnteringCode(fileCode = code)
                } catch (error: IOException) {
                    RecoverAccessState.EnteringCode(error = unreadableFileError())
                } catch (error: MobileException) {
                    RecoverAccessState.EnteringCode(error = recoveryFileError(error))
                }
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Continuar» cuando la persona ya dio su código?
     *
     * Intenta abrir la bóveda con él, de acuerdo con los siguientes pasos:
     *
     * 1. Si ya hay un trabajo en camino, no hace nada.
     * 2. Toma el código del archivo o, si no hay, el que escribió la persona.
     * 3. El puente abre la bóveda. No hay pantalla de carga porque responde al instante: el código
     *    ya es una llave fuerte y no pasa por el cálculo lento de la contraseña maestra.
     * 4. Si la abrió, se pasa a elegir las credenciales nuevas. Si no, se dice por qué. El código
     *    del archivo se descarta, para que la persona pueda escribirlo.
     *
     * La función vuelve enseguida; el resultado llega después.
     */
    fun openWithCode() {
        // 1. Un solo trabajo a la vez.
        val currentState: RecoverAccessState = state
        if (work?.isActive == true || currentState !is RecoverAccessState.EnteringCode) {
            return
        }

        // 2. El código. Cuidado: `VaultCredentialDto.RecoveryCode` es una `data class` y lo lleva
        // dentro. Nunca a un log.
        val credential = VaultCredentialDto.RecoveryCode(currentState.fileCode ?: typedCode)

        work = viewModelScope.launch {
            // 3. Abrir la bóveda.
            val result: BridgeResult<VaultBridge> = callBridge {
                VaultBridge.open(credential, path, deviceChip)
            }

            // 4. Las credenciales nuevas, o el error.
            when (result) {
                is BridgeResult.Success -> {
                    typedCode = ""
                    credentials.restart()
                    state = RecoverAccessState.ChoosingCredentials(result.value)
                }

                is BridgeResult.Failure -> {
                    state = RecoverAccessState.EnteringCode(error = recoveryCodeError(result.error))
                }
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hacen la flecha y el botón «atrás» del móvil al elegir la contraseña maestra nueva? Los
     * dos vuelven a pedir el código. La bóveda no ha cambiado.
     */
    fun returnToCode() {
        if (state !is RecoverAccessState.ChoosingCredentials) {
            return
        }

        state = RecoverAccessState.EnteringCode()
    }

    /**
     * # Uso
     *
     * ¿La persona guardó de verdad su código nuevo? Si lo guardó, se empiezan a cambiar los
     * candados. Si no, no cambia nada: la pantalla lo avisa y la persona lo vuelve a intentar.
     *
     * # Parámetros
     *
     * - [typed]: los 8 caracteres que escribió la persona, sin espacios.
     *
     * # Return
     *
     * `true` si lo escrito coincide con el final del código.
     */
    fun confirmRecoveryCode(typed: String): Boolean {
        val currentState: RecoverAccessState = state
        if (currentState !is RecoverAccessState.ChoosingCredentials) {
            return false
        }

        val confirmed: VaultCredentials = credentials.confirmRecoveryCode(typed) ?: return false
        recoverAccess(currentState.bridge, confirmed)
        return true
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Intentar de nuevo» cuando no se pudieron cambiar los candados? Repite solo ese
     * paso, con las credenciales que la persona ya eligió y guardó.
     */
    fun retry() {
        val currentState: RecoverAccessState = state
        if (currentState !is RecoverAccessState.RecoveryFailed) {
            return
        }

        recoverAccess(currentState.bridge, currentState.credentials)
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Entrar en mi bóveda»? Entrega la bóveda abierta y deja de guardarla aquí.
     *
     * # Parámetros
     *
     * - [onFinished]: se llama con la bóveda abierta.
     */
    fun finishRecovery(onFinished: (VaultBridge) -> Unit) {
        val currentState: RecoverAccessState = state
        if (currentState !is RecoverAccessState.Finished) {
            return
        }

        state = RecoverAccessState.EnteringCode()
        onFinished(currentState.bridge)
    }

    /**
     * # Uso
     *
     * ¿Qué pasa si la persona sale sin terminar? Se suelta el código que hubiera dado, y si vuelve
     * a entrar empieza desde el principio.
     */
    fun leave() {
        work?.cancel()
        typedCode = ""
        state = RecoverAccessState.EnteringCode()
    }

    /**
     * # Uso
     *
     * ¿Cómo se queda la bóveda con las credenciales nuevas?
     *
     * Se cambian sus dos candados, fuera del hilo principal, de acuerdo con los siguientes pasos:
     *
     * 1. Muestra «Recuperando tu bóveda…».
     * 2. Cambia los candados con [changeLocks].
     * 3. Si falló, se avisa enseguida. La bóveda sigue con los candados de antes.
     * 4. Si salió bien, pasa la otra frase y se avisa de que el código anterior ya no sirve.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     * - [confirmed]: la contraseña maestra y el código de recuperación nuevos, ya confirmados.
     */
    private fun recoverAccess(bridge: VaultBridge, confirmed: VaultCredentials) {
        // 1. La primera frase.
        state = RecoverAccessState.RecoveringVault(RecoveryStep.RECOVERING)

        work = viewModelScope.launch {
            val phraseTime: Job = launch { delay(PHRASE_MILLIS.milliseconds) }

            // 2. Cambiar los candados. Pase lo que pase, `credentials` ya no guarda los secretos:
            //    si falla, quedan en el estado para poder repetirlo.
            val result: BridgeResult<Unit> = callBridge { changeLocks(bridge, confirmed) }
            credentials.restart()

            when (result) {
                // 3. Falló: ya no hay nada que esperar.
                is BridgeResult.Failure -> {
                    phraseTime.cancel()
                    state = RecoverAccessState.RecoveryFailed(bridge, confirmed)
                }

                // 4. Los candados ya están en el archivo: lo que queda es la transición.
                is BridgeResult.Success -> {
                    phraseTime.join()
                    state = RecoverAccessState.RecoveringVault(RecoveryStep.PREPARING)
                    delay(PHRASE_MILLIS.milliseconds)
                    state = RecoverAccessState.Finished(bridge)
                }
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hay que hacer para cambiar los candados?
     *
     * 1. Crear la llave de Android, si no existe. Es lo que arregla el móvil cuando la llave se
     *    dañó o se borró. Se hace aquí, al final, y no al empezar: si la persona lo dejara a
     *    medias, la app pensaría que la llave está bien y que lo equivocado es la contraseña
     *    maestra.
     * 2. Pedirle al puente que cambie los dos candados. Cambian los dos o ninguno.
     *
     * Se llama desde un hilo de fondo.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     * - [confirmed]: la contraseña maestra y el código de recuperación nuevos.
     *
     * # Errores
     *
     * El `MobileException` del puente. Si Android no pudo crear la llave, es
     * `MobileException.ChipFailedException`, el mismo que da el puente cuando falla el chip.
     */
    private fun changeLocks(bridge: VaultBridge, confirmed: VaultCredentials) {
        // 1. La llave.
        try {
            createMasterPasswordKey()
        } catch (error: DeviceChipException) {
            throw MobileException.ChipFailedException()
        }

        // 2. Los candados. Cuidado: `RecoveryAccessDto.RecoveryCode` es una `data class` y lleva
        // los dos secretos. Nunca a un log.
        bridge.recoverAccess(
            RecoveryAccessDto.RecoveryCode(confirmed.masterPassword, confirmed.recoveryCode),
            deviceChip,
        )
    }
}
