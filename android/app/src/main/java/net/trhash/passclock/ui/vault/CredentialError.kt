package net.trhash.passclock.ui.vault

import net.trhash.passclock.biometric.BiometricAnswer
import net.trhash.passclock.ui.errorMessage
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Dónde se muestra un error al crear la bóveda, al abrirla, al recuperar el acceso o al activar la
 * biometría?
 *
 * Depende de quién tenga la culpa. Si es de lo que escribió la persona, va debajo del campo
 * ([OnField]). Si no, va en una tarjeta aparte ([OnCard]): debajo del campo parecería que lo
 * escrito está mal cuando no lo está.
 */
sealed interface CredentialError {

    /**
     * # Uso
     *
     * ¿Cómo llega un error de lo que escribió la persona? Dentro de esta clase.
     *
     * # Parámetros
     *
     * - [message]: qué hay que corregir.
     */
    class OnField(val message: String) : CredentialError

    /**
     * # Uso
     *
     * ¿Cómo llega un error que no es de lo que escribió la persona? Dentro de esta clase.
     *
     * # Parámetros
     *
     * - [message]: qué ha pasado.
     * - [detail]: qué puede hacer la persona, o `null` si el mensaje ya lo dice todo.
     * - [offersRecovery]: si la salida es entrar con el código de recuperación. La tarjeta lleva
     *   entonces un botón para hacerlo.
     */
    class OnCard(
        val message: String,
        val detail: String? = null,
        val offersRecovery: Boolean = false,
    ) : CredentialError
}

/**
 * # Uso
 *
 * ¿Este error es de la contraseña maestra o de otra cosa? Esta función lo decide, y añade qué puede
 * hacer la persona cuando falla el chip del móvil.
 *
 * # Parámetros
 *
 * - [error]: el error con el que el puente no pudo crear o abrir la bóveda.
 *
 * # Return
 *
 * El error con su texto, listo para mostrarse en su sitio.
 */
fun masterPasswordError(error: MobileException): CredentialError =
    // Sin `else` a propósito: si el puente añade un error nuevo, la app no compila hasta decidir
    // dónde se muestra.
    when (error) {
        // Lo que escribió la persona
        is MobileException.EmptySecretException,
        is MobileException.ControlCharacterException,
        is MobileException.SecretTooShortException,
        is MobileException.InvalidCredentialException ->
            CredentialError.OnField(errorMessage(error))

        // El chip del móvil
        is MobileException.ChipKeyLostException -> CredentialError.OnCard(
            message = errorMessage(error),
            detail = "Tus cuentas siguen a salvo: por favor, usa tu código de recuperación para " +
                "abrir la bóveda.",
            offersRecovery = true,
        )
        is MobileException.ChipFailedException -> CredentialError.OnCard(
            message = errorMessage(error),
            detail = "Por favor, inténtalo nuevamente. Si el problema persiste, por favor, reinicia " +
                "el móvil.",
        )

        // Todo lo demás
        is MobileException.VaultUnavailableException,
        is MobileException.SystemException,
        is MobileException.EntryNotFoundException,
        is MobileException.EntryNameTooShortException,
        is MobileException.InvalidEntryIdException,
        is MobileException.InvalidPasswordLengthException,
        is MobileException.PasswordGenerationException,
        is MobileException.InvalidServiceNameException,
        is MobileException.InvalidIpAddressException,
        is MobileException.InvalidDomainException,
        is MobileException.InvalidSchemeException,
        is MobileException.InvalidPlatformIdentifierException,
        is MobileException.InvalidRecoveryCodeException,
        is MobileException.InvalidRecoveryFileException,
        is MobileException.IncompatibleRecoveryFileException,
        is MobileException.LockNotFoundException,
        is MobileException.LockAlreadyExistsException,
        is MobileException.LockRequiredException,
        is MobileException.InvalidVaultFileException,
        is MobileException.IncompatibleVersionException,
        is MobileException.VaultAlreadyExistsException,
        is MobileException.DiskException ->
            CredentialError.OnCard(errorMessage(error))
    }

/**
 * # Uso
 *
 * ¿Qué se le dice a la persona cuando la biometría no se activó?
 *
 * Depende de qué pasó en la ventana de Android. Si la cerró ella, nada: no ha fallado nada, y un
 * error la confundiría. Si la bloqueó Android, cuándo puede volver a intentarlo.
 *
 * # Parámetros
 *
 * - [answer]: lo que contestó `activateBiometrics`.
 * - [failureDetail]: qué puede hacer si el fallo no fue un bloqueo. Por defecto, volver a
 *   intentarlo.
 *
 * # Return
 *
 * El error con su texto, o `null` si no hay nada que avisar.
 */
fun activationError(
    answer: BiometricAnswer,
    failureDetail: String = "Inténtalo de nuevo. Si el problema persiste, reinicia el móvil.",
): CredentialError.OnCard? =
    // Sin `else` a propósito: si se añade una respuesta, la app no compila hasta decidir qué se
    // dice.
    when (answer) {
        BiometricAnswer.CONFIRMED,
        BiometricAnswer.CANCELLED -> null

        BiometricAnswer.LOCKED_FOR_A_MOMENT -> CredentialError.OnCard(
            message = "Demasiados intentos.",
            detail = "Espera 30 segundos e inténtalo de nuevo.",
        )

        BiometricAnswer.LOCKED_UNTIL_UNLOCK -> CredentialError.OnCard(
            message = "Tu biometría está bloqueada.",
            detail = "Bloquea el móvil, desbloquéalo con tu PIN e inténtalo de nuevo.",
        )

        BiometricAnswer.FAILED -> CredentialError.OnCard(
            message = "No se pudo activar la biometría.",
            detail = failureDetail,
        )
    }

/**
 * # Uso
 *
 * ¿Qué se le dice a la persona cuando la bóveda no se abrió con la biometría?
 *
 * Lo mismo que en [activationError], pero con otra salida: aquí siempre puede escribir su
 * contraseña maestra, y no tiene que esperar.
 *
 * # Parámetros
 *
 * - [answer]: lo que contestó `openWithBiometrics` dentro de `NotOpened`.
 *
 * # Return
 *
 * El error con su texto, o `null` si no hay nada que avisar.
 */
fun openingError(answer: BiometricAnswer): CredentialError.OnCard? =
    // Sin `else` a propósito, por lo mismo que en `activationError`.
    when (answer) {
        BiometricAnswer.CONFIRMED,
        BiometricAnswer.CANCELLED -> null

        BiometricAnswer.LOCKED_FOR_A_MOMENT -> CredentialError.OnCard(
            message = "Demasiados intentos.",
            detail = "Espera 30 segundos o escribe tu contraseña maestra.",
        )

        BiometricAnswer.LOCKED_UNTIL_UNLOCK -> CredentialError.OnCard(
            message = "Tu biometría está bloqueada.",
            detail = "Escribe tu contraseña maestra, o bloquea el móvil y desbloquéalo con tu PIN.",
        )

        BiometricAnswer.FAILED -> CredentialError.OnCard(
            message = "No se pudo usar tu biometría.",
            detail = "Inténtalo de nuevo o escribe tu contraseña maestra.",
        )
    }
