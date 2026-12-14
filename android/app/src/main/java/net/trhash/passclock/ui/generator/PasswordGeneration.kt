package net.trhash.passclock.ui.generator

import net.trhash.passclock.ui.errorMessage
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.generatePassword

// Los tres valores de abajo copian los del núcleo (crates/passclock/src/generator.rs). Si el núcleo
// los cambia, hay que cambiarlos aquí también: si no, el núcleo rechaza la longitud con un error.

/**
 * # Uso
 *
 * ¿Cuál es la contraseña más corta que se puede generar? Una de 8 caracteres: es el extremo
 * izquierdo del deslizador de la longitud.
 */
const val MIN_PASSWORD_LENGTH = 8

/**
 * # Uso
 *
 * ¿Cuál es la contraseña más larga que se puede generar? Una de 33 caracteres: es el extremo
 * derecho del deslizador de la longitud.
 */
const val MAX_PASSWORD_LENGTH = 33

/**
 * # Uso
 *
 * ¿Qué longitud tiene una contraseña si nadie la elige? 16 caracteres: con ella arranca el
 * generador, y es la que usa «Generar contraseña segura» en el formulario de una cuenta nueva.
 */
const val DEFAULT_PASSWORD_LENGTH = 16

/**
 * # Uso
 *
 * ¿Qué recibe una pantalla cuando le pide una contraseña al núcleo? Un `GenerationResult`: la
 * contraseña ([Success]) o el texto del error que se muestra en su lugar ([Failure]). Es el
 * equivalente al `Result` de Rust, con el error ya convertido en texto.
 *
 * Son clases normales y no `data class` a propósito: una `data class` escribe sus valores al
 * convertirse en texto (por ejemplo, en un log), y la contraseña no debe salir así.
 */
sealed interface GenerationResult {

    /**
     * # Uso
     *
     * ¿Cómo llega la contraseña cuando el núcleo pudo generarla? Dentro de esta clase.
     *
     * # Parámetros
     *
     * - [password]: la contraseña generada.
     */
    class Success(val password: String) : GenerationResult

    /**
     * # Uso
     *
     * ¿Cómo llega la respuesta cuando el núcleo no pudo generar la contraseña? Dentro de esta
     * clase, con el texto que lo explica a la persona.
     *
     * # Parámetros
     *
     * - [message]: el texto del error, el que se muestra en lugar de la contraseña.
     */
    class Failure(val message: String) : GenerationResult
}

/**
 * # Uso
 *
 * ¿Cómo se le pide una contraseña al núcleo sin que la app se cierre si falla? Con esta función:
 * llama al generador de Rust y, si devuelve un error, lo atrapa y lo cambia por su texto.
 *
 * Llama al núcleo en el mismo hilo, sin pasar a uno de fondo: el generador no usa la bóveda ni el
 * disco, y responde al instante.
 *
 * # Parámetros
 *
 * - [length]: cuántos caracteres debe tener la contraseña, de [MIN_PASSWORD_LENGTH] a
 *   [MAX_PASSWORD_LENGTH].
 *
 * # Errores
 *
 * No lanza los errores del núcleo: si la longitud está fuera de los límites o el sistema no puede
 * dar números al azar, el error llega dentro de [GenerationResult.Failure].
 *
 * # Return
 *
 * La contraseña, en [GenerationResult.Success], o el texto del error, en [GenerationResult.Failure].
 */
fun tryGeneratePassword(length: Int): GenerationResult =
    try {
        // El puente recibe la longitud como un byte sin signo (`u8` en Rust, `UByte` en Kotlin).
        GenerationResult.Success(generatePassword(length.toUByte()))
    } catch (error: MobileException) {
        GenerationResult.Failure(errorMessage(error))
    }
