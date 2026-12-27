package net.trhash.passclock.ui.vault.create

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.ui.generator.DEFAULT_PASSWORD_LENGTH
import net.trhash.passclock.ui.generator.GenerationResult
import net.trhash.passclock.ui.generator.tryGeneratePassword
import uniffi.passclock_mobile.CreateAccountDto
import uniffi.passclock_mobile.CreateVaultEntryDto
import uniffi.passclock_mobile.CreateVaultEntryTypeDto
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Dónde se guarda lo que la persona lleva escrito en el formulario de una cuenta nueva? En este
 * borrador, junto con los errores que el núcleo devolvió al intentar guardarla y con el estado del
 * guardado.
 *
 * Es un ViewModel para que lo escrito no se pierda al girar el móvil ni al cambiar de sección, y
 * para que un guardado que está en camino termine aunque la pantalla se cree de nuevo. Se queda en
 * la memoria de la app: no se entrega al sistema, como haría `rememberSaveable`, porque lleva la
 * contraseña y las notas.
 *
 * Lo que no protege: la contraseña es un `String` de Kotlin, que no se puede borrar; [clear] suelta
 * la referencia y el recolector de basura la libera cuando quiere (la decisión 0006 lo cuenta).
 *
 * Cada valor es un estado de Compose: al cambiar, la pantalla se vuelve a dibujar sola. Desde fuera
 * solo se leen; se cambian con sus funciones, que además borran el error que ya no vale.
 */
class NewAccountViewModel : ViewModel() {
    /** El nombre con el que la persona reconocerá la cuenta («Correo personal»). */
    var name by mutableStateOf("")
        private set

    /** Si el servicio es una web o una app: decide cómo lo valida el núcleo. */
    var serviceKind by mutableStateOf(ServiceKind.WEB)
        private set

    /**
     * El servicio, tal como lo escribió la persona: un dominio, una dirección, una IP o un
     * paquete.
     */
    var service by mutableStateOf("")
        private set

    /** El usuario o el correo de la cuenta. Es opcional: puede quedar vacío. */
    var username by mutableStateOf("")
        private set

    /** La contraseña, escrita o generada. Es un secreto: nunca a un log. */
    var password by mutableStateOf("")
        private set

    /** Las notas de la cuenta. Son opcionales: pueden quedar vacías. */
    var notes by mutableStateOf("")
        private set

    /** El error del nombre, o `null` si no hay. */
    var nameError by mutableStateOf<String?>(null)
        private set

    /** El error del servicio, o `null` si no hay. */
    var serviceError by mutableStateOf<String?>(null)
        private set

    /** El error de la contraseña, o `null` si no hay. */
    var passwordError by mutableStateOf<String?>(null)
        private set

    /** Un error que no es de ningún campo (el sistema falló, por ejemplo), o `null` si no hay. */
    var formError by mutableStateOf<String?>(null)
        private set

    /** Si hay un guardado en camino. Mientras tanto no se puede guardar otra vez ni salir. */
    var isSaving by mutableStateOf(false)
        private set

    /**
     * Si la cuenta se acaba de guardar y la pantalla todavía no se ha enterado. La pantalla lo
     * atiende y llama a [acknowledgeSaved].
     */
    var isSaved by mutableStateOf(false)
        private set

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona escribe en el campo del nombre? Esta función guarda lo escrito y
     * borra el error del nombre, que ya no vale.
     *
     * # Parámetros
     *
     * - [value]: el texto del campo, completo.
     */
    fun changeName(value: String) {
        name = value
        nameError = null
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona elige «Web» o «App»? Esta función guarda la elección y borra el
     * error del servicio, que era del servicio con la otra opción y ya no vale.
     *
     * # Parámetros
     *
     * - [kind]: la forma de servicio elegida, web o app.
     */
    fun changeServiceKind(kind: ServiceKind) {
        serviceKind = kind
        serviceError = null
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona escribe en el campo del servicio? Esta función guarda lo
     * escrito y borra el error del servicio, que ya no vale.
     *
     * # Parámetros
     *
     * - [value]: el texto del campo, completo.
     */
    fun changeService(value: String) {
        service = value
        serviceError = null
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona escribe en el campo del usuario? Esta función guarda lo escrito.
     *
     * # Parámetros
     *
     * - [value]: el texto del campo, completo.
     */
    fun changeUsername(value: String) {
        username = value
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona escribe en el campo de la contraseña? Esta función guarda lo
     * escrito y borra el error de la contraseña, que ya no vale.
     *
     * # Parámetros
     *
     * - [value]: el texto del campo, completo.
     */
    fun changePassword(value: String) {
        password = value
        passwordError = null
    }

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona escribe en el campo de las notas? Esta función guarda lo escrito.
     *
     * # Parámetros
     *
     * - [value]: el texto del campo, completo.
     */
    fun changeNotes(value: String) {
        notes = value
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Generar contraseña segura»? Pide al núcleo una contraseña de la longitud por
     * defecto del generador y la pone en el campo, en lugar de la que hubiera, y borra el error de
     * la contraseña, que ya no vale. Si el núcleo no puede generarla, deja su error en [formError].
     */
    fun generatePassword() {
        when (val result = tryGeneratePassword(DEFAULT_PASSWORD_LENGTH)) {
            is GenerationResult.Success -> {
                password = result.password
                passwordError = null
                formError = null
            }
            is GenerationResult.Failure -> formError = result.message
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Guardar cuenta»? Manda la cuenta al puente, que la valida y la guarda, fuera del
     * hilo principal. La función vuelve enseguida; el resultado llega después:
     *
     * - si se guardó, el borrador queda vacío para la próxima y [isSaved] pasa a `true`;
     * - si el núcleo la rechazó, el texto del error queda en el campo que falló, o en [formError]
     *   si no es de ningún campo.
     *
     * Mientras el guardado está en camino, [isSaving] vale `true` y otra llamada no hace nada: así
     * un doble toque en el botón no guarda la cuenta dos veces.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda en la que se guarda la cuenta.
     */
    fun save(bridge: VaultBridge) {
        if (isSaving) {
            return
        }
        isSaving = true

        // Se arma con lo escrito en este momento, antes de salir del hilo principal. Cuidado:
        // `CreateVaultEntryDto` es una `data class` y lleva la contraseña. Nunca a un log.
        val input = CreateVaultEntryDto(
            name = name,
            notes = notes,
            entryType = CreateVaultEntryTypeDto.Account(
                CreateAccountDto(
                    service = serviceKind.toService(service),
                    username = username,
                    password = password,
                ),
            ),
        )

        // viewModelScope: el guardado sigue aunque la pantalla se cree de nuevo al girar el móvil.
        viewModelScope.launch {
            when (val result = callBridge { bridge.createEntry(input) }) {
                is BridgeResult.Success -> {
                    clear()
                    isSaved = true
                }
                is BridgeResult.Failure -> showError(result)
            }
            isSaving = false
        }
    }

    /**
     * # Uso
     *
     * ¿Cómo avisa la pantalla de que ya se enteró de que la cuenta se guardó? Llamando a esta
     * función, que devuelve [isSaved] a `false` para que el aviso no se repita.
     */
    fun acknowledgeSaved() {
        isSaved = false
    }

    /**
     * # Uso
     *
     * ¿Cómo se vacía el borrador? Con esta función, que borra lo escrito y los errores. Se llama al
     * guardar y al salir sin guardar.
     */
    fun clear() {
        name = ""
        serviceKind = ServiceKind.WEB
        service = ""
        username = ""
        password = ""
        notes = ""
        nameError = null
        serviceError = null
        passwordError = null
        formError = null
    }

    /**
     * # Uso
     *
     * ¿Dónde se muestra el error con el que el puente rechazó la cuenta? Debajo del campo al que
     * pertenece; si no es de ningún campo, abajo, encima del botón. Esta función lo pone ahí.
     *
     * # Parámetros
     *
     * - [failure]: el fallo del puente, con el error y su texto.
     */
    private fun showError(failure: BridgeResult.Failure) {
        when (fieldOf(failure.error)) {
            FormField.NAME -> nameError = failure.message
            FormField.SERVICE -> serviceError = failure.message
            FormField.PASSWORD -> passwordError = failure.message
            FormField.NONE -> formError = failure.message
        }
    }
}

/**
 * # Uso
 *
 * ¿Qué partes del formulario pueden mostrar un error propio? Las de este enum.
 */
private enum class FormField {
    /** El campo del nombre. */
    NAME,

    /** El campo del servicio. */
    SERVICE,

    /** El campo de la contraseña. */
    PASSWORD,

    /** Ningún campo: el error sale abajo, encima del botón. */
    NONE,
}

/**
 * # Uso
 *
 * ¿A qué campo del formulario pertenece un error del puente? Esta función lo decide, para que el
 * texto salga debajo del campo que hay que corregir.
 *
 * # Parámetros
 *
 * - [error]: el error con el que el puente rechazó la cuenta.
 *
 * # Return
 *
 * El campo del error, o [FormField.NONE] si no es de ninguno.
 */
private fun fieldOf(error: MobileException): FormField =
    // Sin `else` a propósito: si el puente añade un error nuevo, la app no compila hasta decidir
    // dónde se muestra.
    when (error) {
        is MobileException.EntryNameTooShortException -> FormField.NAME

        is MobileException.InvalidServiceNameException,
        is MobileException.InvalidIpAddressException,
        is MobileException.InvalidDomainException,
        is MobileException.InvalidSchemeException,
        is MobileException.InvalidPlatformIdentifierException -> FormField.SERVICE

        // En este formulario, el único secreto es la contraseña.
        is MobileException.EmptySecretException -> FormField.PASSWORD

        is MobileException.VaultUnavailableException,
        is MobileException.SystemException,
        is MobileException.EntryNotFoundException,
        is MobileException.InvalidEntryIdException,
        is MobileException.InvalidPasswordLengthException,
        is MobileException.PasswordGenerationException,
        is MobileException.ControlCharacterException,
        is MobileException.SecretTooShortException,
        is MobileException.InvalidRecoveryCodeException,
        is MobileException.InvalidRecoveryFileException,
        is MobileException.IncompatibleRecoveryFileException,
        is MobileException.LockNotFoundException,
        is MobileException.LockAlreadyExistsException,
        is MobileException.LockRequiredException,
        is MobileException.ChipKeyLostException,
        is MobileException.ChipFailedException,
        is MobileException.InvalidCredentialException,
        is MobileException.InvalidVaultFileException,
        is MobileException.IncompatibleVersionException,
        is MobileException.VaultAlreadyExistsException,
        is MobileException.DiskException -> FormField.NONE
    }
