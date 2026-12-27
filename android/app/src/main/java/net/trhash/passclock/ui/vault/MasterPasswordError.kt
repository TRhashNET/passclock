package net.trhash.passclock.ui.vault

import net.trhash.passclock.ui.errorMessage
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Dónde se muestra un error al crear o al abrir la bóveda?
 *
 * Depende de quién tenga la culpa. Si es de lo que escribió la persona, va debajo del campo
 * ([OnField]). Si no, va en una tarjeta aparte ([OnCard]): debajo del campo parecería que la
 * contraseña maestra está mal cuando no lo está.
 */
sealed interface MasterPasswordError {

    /**
     * # Uso
     *
     * ¿Cómo llega un error de lo que escribió la persona? Dentro de esta clase.
     *
     * # Parámetros
     *
     * - [message]: qué hay que corregir.
     */
    class OnField(val message: String) : MasterPasswordError

    /**
     * # Uso
     *
     * ¿Cómo llega un error que no es de la contraseña maestra? Dentro de esta clase.
     *
     * # Parámetros
     *
     * - [message]: qué ha pasado.
     * - [detail]: qué puede hacer la persona, o `null` si el mensaje ya lo dice todo.
     */
    class OnCard(val message: String, val detail: String? = null) : MasterPasswordError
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
fun masterPasswordError(error: MobileException): MasterPasswordError =
    // Sin `else` a propósito: si el puente añade un error nuevo, la app no compila hasta decidir
    // dónde se muestra.
    when (error) {
        // Lo que escribió la persona
        is MobileException.EmptySecretException,
        is MobileException.ControlCharacterException,
        is MobileException.SecretTooShortException,
        is MobileException.InvalidCredentialException ->
            MasterPasswordError.OnField(errorMessage(error))

        // El chip del móvil
        is MobileException.ChipKeyLostException -> MasterPasswordError.OnCard(
            message = errorMessage(error),
            detail = "Tus cuentas siguen a salvo: por favor, usa tu código de recuperación para " +
                "abrir la bóveda.",
        )
        is MobileException.ChipFailedException -> MasterPasswordError.OnCard(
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
            MasterPasswordError.OnCard(errorMessage(error))
    }
