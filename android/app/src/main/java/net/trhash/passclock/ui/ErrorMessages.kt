package net.trhash.passclock.ui

import net.trhash.passclock.ui.generator.MAX_PASSWORD_LENGTH
import net.trhash.passclock.ui.generator.MIN_PASSWORD_LENGTH
import net.trhash.passclock.ui.vault.MIN_MASTER_PASSWORD_LENGTH
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Qué frase ve la persona cuando el puente devuelve un error? La que decide esta función. Del
 * puente solo llega qué error fue, sin texto, así que el texto se escribe aquí, y lo usan todas las
 * pantallas que llaman al núcleo.
 *
 * Los casos van en el mismo orden y con los mismos grupos que `MobileError`
 * (crates/passclock-mobile/src/error.rs), para encontrar cada uno en los dos lados.
 *
 * # Parámetros
 *
 * - [error]: el error que lanzó el puente.
 *
 * # Return
 *
 * La frase en castellano que se le muestra a la persona.
 */
fun errorMessage(error: MobileException): String =
    // Sin `else` a propósito: si el puente añade un error nuevo, la app no compila hasta que ese
    // error tenga aquí su texto.
    when (error) {
        // Generales
        is MobileException.VaultUnavailableException ->
            "La bóveda no está disponible por un error interno. Cierra la app y vuelve a abrirla."
        is MobileException.SystemException ->
            "Error del sistema. Intenta de nuevo."

        // Entradas de la bóveda
        is MobileException.EntryNotFoundException ->
            "Esa entrada ya no existe en la bóveda."
        is MobileException.EntryNameTooShortException ->
            "El nombre debe tener al menos 3 caracteres."
        is MobileException.InvalidEntryIdException ->
            "El identificador de la entrada no es válido."

        // Generador
        is MobileException.InvalidPasswordLengthException ->
            "La longitud tiene que estar entre $MIN_PASSWORD_LENGTH y $MAX_PASSWORD_LENGTH caracteres."
        is MobileException.PasswordGenerationException ->
            "El sistema no pudo generar la contraseña. Intenta de nuevo."

        // Secretos: la contraseña de una cuenta o la contraseña maestra.
        is MobileException.EmptySecretException ->
            "La contraseña no puede estar vacía."
        is MobileException.ControlCharacterException ->
            "La contraseña maestra no puede tener caracteres invisibles, como tabuladores o " +
                "saltos de línea."
        is MobileException.SecretTooShortException ->
            "La contraseña maestra debe tener al menos $MIN_MASTER_PASSWORD_LENGTH caracteres."
        is MobileException.InvalidRecoveryCodeException ->
            "El código de recuperación está mal escrito."
        is MobileException.InvalidRecoveryFileException ->
            "El archivo no es un archivo de recuperación."
        is MobileException.IncompatibleRecoveryFileException ->
            "Esta app no sabe leer esa versión del archivo de recuperación."

        // Candados de la bóveda
        is MobileException.LockNotFoundException ->
            "La bóveda no se abre con ese tipo de credencial."
        is MobileException.LockAlreadyExistsException ->
            "La bóveda ya tiene un candado de ese tipo."
        is MobileException.LockRequiredException ->
            "Ese candado no se puede quitar."
        is MobileException.ChipKeyLostException ->
            "La llave de seguridad de este dispositivo se ha dañado o ya no existe."
        is MobileException.ChipFailedException ->
            "No fue posible abrir la bóveda, no es tu culpa."

        // Servicio de una cuenta
        is MobileException.InvalidServiceNameException ->
            "La dirección del servicio no es válida: revisa que no tenga espacios ni esté vacía."
        is MobileException.InvalidIpAddressException ->
            "La dirección IP está mal escrita."
        is MobileException.InvalidDomainException ->
            "La dirección no tiene un dominio válido, como ejemplo.com."
        is MobileException.InvalidSchemeException ->
            "Solo se aceptan direcciones web que empiecen por http o https."
        is MobileException.InvalidPlatformIdentifierException ->
            "El identificador de la app no es válido."

        // Archivo de la bóveda
        is MobileException.InvalidCredentialException ->
            "La contraseña maestra no es correcta."
        is MobileException.InvalidVaultFileException ->
            "El archivo de la bóveda está dañado."
        is MobileException.IncompatibleVersionException ->
            "Esta bóveda es de una versión más nueva de passclock. Actualiza la app para abrirla."
        is MobileException.VaultAlreadyExistsException ->
            "Ya existe una bóveda en este dispositivo."
        is MobileException.DiskException ->
            "No se pudo leer o escribir la bóveda en el disco."
    }
