package net.trhash.passclock.ui

import net.trhash.passclock.ui.generator.MAX_PASSWORD_LENGTH
import net.trhash.passclock.ui.generator.MIN_PASSWORD_LENGTH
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

        // Elementos de la bóveda
        is MobileException.ItemNotFoundException ->
            "Ese elemento ya no existe en la bóveda."
        is MobileException.ItemNameTooShortException ->
            "El nombre debe tener al menos 3 caracteres."
        is MobileException.InvalidItemIdException ->
            "El identificador del elemento no es válido."

        // Generador
        is MobileException.InvalidPasswordLengthException ->
            "La longitud tiene que estar entre $MIN_PASSWORD_LENGTH y $MAX_PASSWORD_LENGTH caracteres."
        is MobileException.PasswordGenerationException ->
            "El sistema no pudo generar la contraseña. Intenta de nuevo."

        // Secretos. Hoy el único secreto es la contraseña de una cuenta.
        is MobileException.EmptySecretException ->
            "La contraseña no puede estar vacía."

        // Sitio de una cuenta
        is MobileException.InvalidSiteNameException ->
            "La dirección del servicio no es válida: revisa que no tenga espacios ni esté vacía."
        is MobileException.InvalidIpAddressException ->
            "La dirección IP está mal escrita."
        is MobileException.InvalidDomainException ->
            "La dirección no tiene un dominio válido, como ejemplo.com."
        is MobileException.InvalidSchemeException ->
            "Solo se aceptan direcciones web que empiecen por http o https."
        is MobileException.InvalidPlatformIdentifierException ->
            "El identificador de la app no es válido."
    }
