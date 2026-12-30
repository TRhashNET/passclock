package net.trhash.passclock.ui.setup

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.trhash.passclock.biometric.BiometricAnswer
import net.trhash.passclock.biometric.BiometricStatus
import net.trhash.passclock.biometric.activateBiometrics
import net.trhash.passclock.biometric.biometricStatus
import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.chip.createMasterPasswordKey
import net.trhash.passclock.chip.isSecureHardware
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.ui.components.PHRASE_MILLIS
import net.trhash.passclock.ui.credentials.NewCredentials
import net.trhash.passclock.ui.credentials.VaultCredentials
import net.trhash.passclock.ui.vault.activationError
import net.trhash.passclock.ui.vault.masterPasswordError
import net.trhash.passclock.vault.vaultFilePath
import uniffi.passclock_mobile.DeviceChipException
import uniffi.passclock_mobile.DeviceChipKeyDto
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Cuánto dura, como mínimo, «Comprobando tu móvil…»? 3 segundos. Android suele contestar mucho
 * antes, y sin este mínimo no daría tiempo a leerla.
 *
 * Es más que las frases de la transición porque cuenta desde que la app arranca, y parte de ese
 * tiempo se va antes de que se dibuje la primera pantalla.
 */
private const val MIN_CHECK_MILLIS = 3000L

/**
 * # Uso
 *
 * ¿Cuánto se ve «Tu bóveda está lista» antes de seguir? 2 segundos, que incluyen el cierre de los
 * aros.
 */
private const val READY_MILLIS = 2000L

/**
 * # Uso
 *
 * ¿Quién lleva a la persona por el primer arranque, desde que se comprueba el móvil hasta que tiene
 * su bóveda y ha decidido si la abre con la biometría?
 *
 * Este ViewModel, que sobrevive al giro del móvil. Lo importante está en [state], que dice en qué
 * punto está la persona, y cada función de aquí la lleva al siguiente. El recorrido completo está
 * en [SetupState].
 *
 * Solo se crea cuando todavía no hay bóveda, porque al crearse prepara la llave de Android. Con una
 * bóveda ya guardada, una llave nueva dejaría sin abrir el candado hecho con la anterior.
 *
 * De la contraseña maestra y del código de recuperación se encarga [credentials]. La bóveda no nace
 * hasta que la persona confirma que guardó el código (decisión 0012): si la app se cierra antes, no
 * se ha creado nada y se empieza de nuevo.
 *
 * La biometría va después, con la bóveda ya creada. Si la app se cierra ahí, no se pierde nada: la
 * persona entra con su contraseña maestra.
 *
 * # Parámetros
 *
 * - [application]: la app, que conoce su carpeta privada. Android la entrega sola al crear el
 *   ViewModel con `by viewModels()`.
 */
class SetupViewModel(application: Application) : AndroidViewModel(application) {

    /** La ruta completa del archivo de la bóveda, la que recibe el puente al crearla. */
    private val path: String = vaultFilePath(application)

    /**
     * El chip del móvil. El puente lo usa al crear la bóveda, para que la contraseña maestra solo
     * la abra en este móvil.
     */
    private val deviceChip: AndroidDeviceChip = AndroidDeviceChip()

    /**
     * El trabajo en camino: comprobar el móvil, crear la bóveda o activar la biometría. Solo hay
     * uno a la vez.
     */
    private var work: Job? = null

    /**
     * Si la persona ya terminó la introducción. Sirve para no enseñársela otra vez cuando falla la
     * creación de la bóveda y hay que volver a comprobar el móvil.
     */
    private var isIntroductionFinished: Boolean = false

    /** La contraseña maestra y el código de recuperación, mientras la persona los elige. */
    val credentials: NewCredentials = NewCredentials(application)

    /** En qué punto está la persona. De él depende qué pantalla se ve. */
    var state: SetupState by mutableStateOf<SetupState>(SetupState.CheckingDevice)
        private set

    /** Los pasos que se hacen en este móvil. Se deciden al comprobarlo, en [checkDevice]. */
    var steps: List<SetupStep> by mutableStateOf<List<SetupStep>>(SetupStep.entries)
        private set

    init {
        checkDevice()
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
     * 4. Pregunta si el móvil puede usar la biometría, que decide si los pasos son tres o dos.
     * 5. Según la respuesta de la zona segura, pasa a la introducción, avisa de que el móvil no
     *    sirve o avisa de que no se pudo comprobar. Si la introducción ya se vio, pasa a elegir la
     *    contraseña maestra.
     *
     * La función vuelve enseguida; el resultado llega después.
     */
    fun checkDevice() {
        // 1. Un solo trabajo a la vez.
        if (work?.isActive == true) {
            return
        }

        // 2. La pantalla de carga.
        state = SetupState.CheckingDevice

        // viewModelScope: el trabajo termina aunque la pantalla se cree de nuevo al girar el móvil.
        work = viewModelScope.launch {
            val minimumTime: Job = launch { delay(MIN_CHECK_MILLIS.milliseconds) }

            // 3. La llave y la pregunta.
            val checkedState: SetupState = checkSecureHardware()

            // 4. La biometría.
            val hasBiometrics: Boolean = withContext(Dispatchers.IO) {
                biometricStatus(getApplication<Application>()) == BiometricStatus.AVAILABLE
            }
            steps = setupSteps(hasBiometrics)

            // 5. La pantalla que toca, cuando ya se vio la de carga.
            minimumTime.join()
            state = checkedState
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hacen «Saltar» y «Empezar» en la introducción? Los dos llevan a los pasos para
     * configurar la bóveda.
     *
     * Si la introducción ya no es lo que toca, no hace nada: así, un segundo toque mientras la
     * pantalla se desvanece no tiene efecto. Las demás funciones de este recorrido hacen lo mismo.
     */
    fun finishIntroduction() {
        if (state !is SetupState.Introduction) {
            return
        }

        isIntroductionFinished = true
        state = SetupState.SetupSteps
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Continuar» en la pantalla de los pasos? Lleva al primero: elegir la contraseña
     * maestra.
     */
    fun startSetup() {
        if (state !is SetupState.SetupSteps) {
            return
        }

        credentials.restart()
        state = SetupState.ChoosingCredentials
    }

    /**
     * # Uso
     *
     * ¿Qué hacen la flecha y el botón «atrás» del móvil al elegir la contraseña maestra? Los dos
     * vuelven a los pasos para configurar la bóveda.
     */
    fun returnToSetupSteps() {
        if (state !is SetupState.ChoosingCredentials) {
            return
        }

        state = SetupState.SetupSteps
    }

    /**
     * # Uso
     *
     * ¿La persona guardó de verdad su código? Si lo guardó, se empieza a crear la bóveda. Si no, no
     * cambia nada: la pantalla lo avisa y la persona lo vuelve a intentar.
     *
     * # Parámetros
     *
     * - [typed]: los 8 caracteres que escribió la persona, sin espacios.
     * - [onFinished]: se llama con la bóveda abierta cuando termina la transición, si el móvil no
     *   puede usar la biometría. Si puede, se entra desde [finishSetup].
     *
     * # Return
     *
     * `true` si lo escrito coincide con el final del código.
     */
    fun confirmRecoveryCode(typed: String, onFinished: (VaultBridge) -> Unit): Boolean {
        if (state !is SetupState.ChoosingCredentials) {
            return false
        }

        val confirmed: VaultCredentials = credentials.confirmRecoveryCode(typed) ?: return false
        createVault(confirmed, onFinished)
        return true
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Activar» en el último paso?
     *
     * Activa la biometría en la bóveda recién creada, de acuerdo con los siguientes pasos:
     *
     * 1. Si ya se está activando, no hace nada. Así, un segundo toque no abre otra ventana.
     * 2. Llama a `activateBiometrics`, que abre la ventana de Android y espera a la persona.
     * 3. Si se activó, se le dice. Si no, la pantalla sigue ahí, con el error si lo hubo.
     *
     * La función vuelve enseguida; el resultado llega después.
     */
    fun startActivation() {
        val currentState: SetupState = state

        // 1. Un solo trabajo a la vez.
        if (currentState !is SetupState.OfferingBiometrics || work?.isActive == true) {
            return
        }

        val bridge: VaultBridge = currentState.bridge

        work = viewModelScope.launch {
            // 2. Recibe la app y no la pantalla: al girar el móvil, la pantalla se destruye, y la
            //    ventana de Android sigue abierta.
            val answer: BiometricAnswer = activateBiometrics(bridge, getApplication<Application>())

            // 3. La pantalla que toca.
            state = if (answer == BiometricAnswer.CONFIRMED) {
                SetupState.BiometricsActivated(bridge)
            } else {
                SetupState.OfferingBiometrics(
                    bridge = bridge,
                    error = activationError(answer, SETUP_FAILURE_DETAIL),
                )
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hacen «Saltar» e «Ir a mi bóveda» en el último paso? Los dos entregan la bóveda abierta
     * y dejan de guardarla aquí. Mientras se está activando la biometría no hacen nada.
     *
     * # Parámetros
     *
     * - [onFinished]: se llama con la bóveda abierta.
     */
    fun finishSetup(onFinished: (VaultBridge) -> Unit) {
        if (work?.isActive == true) {
            return
        }

        val bridge: VaultBridge = when (val currentState: SetupState = state) {
            is SetupState.OfferingBiometrics -> currentState.bridge
            is SetupState.BiometricsActivated -> currentState.bridge
            // Un segundo toque mientras la pantalla se desvanece: ya se entregó.
            else -> return
        }

        // El primer arranque acabó. Este estado no lleva la bóveda, así que aquí ya no se guarda.
        state = SetupState.CreatingVault(CreationStep.READY)
        onFinished(bridge)
    }

    /**
     * # Uso
     *
     * ¿Cómo se crea la bóveda cuando la persona ya confirmó su código?
     *
     * Se pide al puente, fuera del hilo principal, de acuerdo con los siguientes pasos:
     *
     * 1. Muestra «Construyendo tu bóveda…».
     * 2. El puente crea la bóveda con la contraseña maestra, el código de recuperación y el chip
     *    del móvil, y la guarda en el archivo.
     * 3. Si falló, se avisa enseguida, sin esperar al resto de la transición.
     * 4. Si salió bien, pasan las otras dos frases.
     * 5. Se ofrece la biometría, si el móvil la puede usar. Si no, se entrega la bóveda abierta.
     *
     * La función vuelve enseguida; el resultado llega después.
     *
     * # Parámetros
     *
     * - [confirmed]: la contraseña maestra y el código de recuperación que la persona confirmó.
     * - [onFinished]: se llama con la bóveda abierta cuando termina la transición, si el móvil no
     *   puede usar la biometría.
     */
    private fun createVault(confirmed: VaultCredentials, onFinished: (VaultBridge) -> Unit) {
        // 1. La primera frase.
        state = SetupState.CreatingVault(CreationStep.BUILDING)

        work = viewModelScope.launch {
            val phraseTime: Job = launch { delay(PHRASE_MILLIS.milliseconds) }

            // 2. Crear la bóveda.
            val result: BridgeResult<VaultBridge> = callBridge {
                VaultBridge(confirmed.masterPassword, confirmed.recoveryCode, path, deviceChip)
            }

            when (result) {
                // 3. Falló: ya no hay nada que esperar.
                is BridgeResult.Failure -> {
                    phraseTime.cancel()
                    state = creationFailure(result.error)
                }

                // 4. La bóveda ya está en el archivo: los secretos ya no hacen falta, y lo que
                //    queda es la transición.
                is BridgeResult.Success -> {
                    credentials.restart()
                    phraseTime.join()
                    state = SetupState.CreatingVault(CreationStep.PREPARING)
                    delay(PHRASE_MILLIS.milliseconds)
                    state = SetupState.CreatingVault(CreationStep.READY)
                    delay(READY_MILLIS.milliseconds)

                    // 5. El último paso, o la bóveda directamente.
                    if (SetupStep.BIOMETRICS in steps) {
                        state = SetupState.OfferingBiometrics(result.value)
                    } else {
                        onFinished(result.value)
                    }
                }
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Qué toca después de comprobar el móvil?
     *
     * Lo decide en un hilo de fondo, porque hablar con el almacén de llaves de Android puede
     * tardar, de acuerdo con los siguientes pasos:
     *
     * 1. Crea la llave de la contraseña maestra, si no existe.
     * 2. Pregunta si la protege la zona segura.
     *
     * # Return
     *
     * - [SetupState.Introduction] si el móvil sirve, o [SetupState.ChoosingCredentials] si además
     *   la introducción ya se vio.
     * - [SetupState.DeviceNotSupported] si la llave no quedó en la zona segura.
     * - [SetupState.DeviceCheckFailed] si Android falló en cualquiera de los dos pasos.
     */
    private suspend fun checkSecureHardware(): SetupState =
        withContext(Dispatchers.IO) {
            try {
                // 1. Crear la llave.
                createMasterPasswordKey()

                // 2. Preguntar quién la protege.
                if (!isSecureHardware(DeviceChipKeyDto.MASTER_PASSWORD)) {
                    SetupState.DeviceNotSupported
                } else if (isIntroductionFinished) {
                    SetupState.ChoosingCredentials
                } else {
                    SetupState.Introduction
                }
            } catch (error: DeviceChipException) {
                SetupState.DeviceCheckFailed
            }
        }

    /**
     * # Uso
     *
     * ¿Qué toca cuando no se pudo crear la bóveda?
     *
     * Depende de quién falló. Si fue el chip, se avisa en su propia pantalla, porque la contraseña
     * maestra estaba bien. Con cualquier otro error se vuelve al formulario, con su texto. En los
     * dos casos se sueltan las credenciales, y la persona las elige otra vez.
     *
     * # Parámetros
     *
     * - [error]: el error con el que falló el puente.
     *
     * # Return
     *
     * [SetupState.CreationFailed] si falló el chip; si no, [SetupState.ChoosingCredentials].
     */
    private fun creationFailure(error: MobileException): SetupState {
        val isChipError: Boolean = error is MobileException.ChipFailedException ||
            error is MobileException.ChipKeyLostException

        if (isChipError) {
            credentials.restart()
            return SetupState.CreationFailed
        }

        credentials.restart(masterPasswordError(error))
        return SetupState.ChoosingCredentials
    }
}
