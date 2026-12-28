package net.trhash.passclock.ui.recovery

import net.trhash.passclock.ui.errorMessage
import net.trhash.passclock.ui.vault.CredentialError
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Qué se le dice a la persona cuando su código no abre la bóveda, y dónde?
 *
 * Si el código no es el correcto o está mal escrito, se dice debajo del campo. Lo demás no es culpa
 * del código, como un fallo del disco, y va en una tarjeta.
 *
 * El texto de cada error sale de [errorMessage], menos el del código equivocado: allí habla de la
 * contraseña maestra, porque el puente da el mismo error en los dos casos.
 *
 * # Parámetros
 *
 * - [error]: el error con el que el puente no pudo abrir la bóveda.
 *
 * # Return
 *
 * El error con su texto, listo para mostrarse en su sitio.
 */
fun recoveryCodeError(error: MobileException): CredentialError =
    if (error is MobileException.InvalidCredentialException) {
        CredentialError.OnField(
            "Este código no abre tu bóveda. Comprueba que es el último que guardaste.",
        )
    } else if (error is MobileException.InvalidRecoveryCodeException) {
        CredentialError.OnField(errorMessage(error))
    } else {
        CredentialError.OnCard(errorMessage(error))
    }

/**
 * # Uso
 *
 * ¿Qué se le dice a la persona cuando el archivo que subió no sirve?
 *
 * Depende de lo que le pase:
 *
 * - Si es de PassClock pero al código le falta algo o tiene algo que no debería, está corrupto:
 *   subirlo otra vez no lo arregla, y solo queda escribir el código a mano.
 * - Si la app no conoce su versión, puede que el archivo sea de una PassClock más nueva o que
 *   alguien cambiara ese número. No se pueden distinguir, así que se dan las dos salidas:
 *   actualizar la app o escribir el código a mano.
 * - Los demás casos, como haber elegido una foto, llevan el texto de [errorMessage].
 *
 * # Parámetros
 *
 * - [error]: el error con el que el núcleo rechazó el archivo.
 *
 * # Return
 *
 * El error con su texto, para una tarjeta.
 */
fun recoveryFileError(error: MobileException): CredentialError {
    val isCorrupt: Boolean = error is MobileException.InvalidRecoveryCodeException ||
        error is MobileException.EmptySecretException

    return if (isCorrupt) {
        CredentialError.OnCard(
            message = "El archivo está corrupto.",
            detail = "Escribe el código a mano.",
        )
    } else if (error is MobileException.IncompatibleRecoveryFileException) {
        CredentialError.OnCard(
            message = "El archivo es de una versión más nueva de PassClock.",
            detail = "Actualiza la app e inténtalo de nuevo, o escribe el código a mano.",
        )
    } else {
        CredentialError.OnCard(errorMessage(error))
    }
}

/**
 * # Uso
 *
 * ¿Qué se le dice a la persona cuando el archivo ni siquiera se pudo abrir, por ejemplo porque
 * quitó la USB? Que lo intente otra vez o escriba el código.
 *
 * # Return
 *
 * El error con su texto, para una tarjeta.
 */
fun unreadableFileError(): CredentialError = CredentialError.OnCard(
    message = "No se pudo leer el archivo.",
    detail = "Inténtalo de nuevo o escribe el código a mano.",
)
