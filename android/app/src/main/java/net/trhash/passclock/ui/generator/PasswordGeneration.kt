package net.trhash.passclock.ui.generator

import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.generatePassword

// Los mismos límites y la misma longitud inicial que el núcleo (crates/passclock/src/generator.rs).
// Si el núcleo los cambia, hay que cambiarlos aquí también: si no, el núcleo rechaza la longitud
// con un error.
const val MIN_PASSWORD_LENGTH = 8
const val MAX_PASSWORD_LENGTH = 33
const val DEFAULT_PASSWORD_LENGTH = 16

/**
 * Lo que sale de pedirle una contraseña al núcleo: la contraseña, o el texto del error que se
 * muestra en su lugar. Es como un `Result` de Rust, con el error ya convertido en texto.
 *
 * Son clases normales y no `data class` a propósito: una `data class` escribe sus valores al
 * convertirse en texto (por ejemplo, en un log), y la contraseña no debe salir así.
 */
sealed interface GenerationResult {
    class Success(val password: String) : GenerationResult
    class Failure(val message: String) : GenerationResult
}

/**
 * Pide al núcleo una contraseña de [length] caracteres. Si el núcleo devuelve un error, lo atrapa
 * y lo cambia por su texto, en vez de dejar que la app se cierre.
 */
fun tryGeneratePassword(length: Int): GenerationResult =
    try {
        GenerationResult.Success(generatePassword(length.toUByte()))
    } catch (error: MobileException) {
        GenerationResult.Failure(errorMessage(error))
    }

/**
 * El texto que ve la persona para cada error del núcleo. Del puente solo llega qué error fue, sin
 * texto: el texto se escribe aquí.
 *
 * El `when` cubre todos los casos y no tiene `else` a propósito: si el núcleo añade un error nuevo,
 * la app deja de compilar hasta que ese error tenga aquí su texto.
 */
private fun errorMessage(error: MobileException): String = when (error) {
    is MobileException.InvalidPasswordLengthException ->
        "La longitud tiene que estar entre $MIN_PASSWORD_LENGTH y $MAX_PASSWORD_LENGTH caracteres."
    is MobileException.PasswordGenerationException ->
        "El sistema no pudo generar la contraseña. Intenta de nuevo."
}
