package net.trhash.passclock.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Qué recibe una pantalla cuando le pide algo a la bóveda? Recibe un `BridgeResult`: o lo que
 * devolvió el puente ([Success]), o el error que dio en su lugar ([Failure]). Es el equivalente al
 * `Result` de Rust, y obliga a la pantalla a decidir qué muestra en cada caso.
 *
 * Son clases normales y no `data class` a propósito: una `data class` escribe sus valores al
 * convertirse en texto (por ejemplo, en un log), y lo que devuelve el puente puede llevar datos de
 * la bóveda, incluso secretos.
 */
sealed interface BridgeResult<out T> {

    /**
     * # Uso
     *
     * ¿Cómo llega la respuesta cuando el puente pudo hacer lo que se le pidió? Dentro de esta clase.
     *
     * # Parámetros
     *
     * - [value]: lo que devolvió el puente.
     */
    class Success<T>(val value: T) : BridgeResult<T>

    /**
     * # Uso
     *
     * ¿Cómo llega la respuesta cuando el puente no pudo hacer lo que se le pidió? Dentro de esta
     * clase, que guarda qué error fue y el texto que lo explica a la persona.
     *
     * # Parámetros
     *
     * - [error]: el error que lanzó el puente. Se guarda para que un formulario pueda saber a qué
     *   campo pertenece.
     */
    class Failure(val error: MobileException) : BridgeResult<Nothing> {

        /** El texto del error, el que se le muestra a la persona. Sale de [errorMessage]. */
        val message: String = errorMessage(error)
    }
}

/**
 * # Uso
 *
 * ¿Cómo se le pide algo a la bóveda sin congelar la pantalla ni cerrar la app si falla? Con esta
 * función. Ejecuta [call] en un hilo de fondo, el que Android reserva para el trabajo que hace
 * esperar, y devuelve el resultado envuelto en un [BridgeResult].
 *
 * Toda llamada a la bóveda pasa por aquí. El puente tiene un solo candado, así que una llamada
 * lenta (cuando guardar cifre y escriba en el disco) haría esperar a todas las demás; en el hilo
 * principal, esa espera congelaría la pantalla. El generador no pasa por aquí: no usa la bóveda y
 * responde al instante.
 *
 * Es una función `suspend`: se llama desde una corrutina, como un `await` de TypeScript.
 *
 * # Parámetros
 *
 * - [call]: la llamada al puente, por ejemplo `{ bridge.listEntries() }`.
 *
 * # Errores
 *
 * No lanza los errores del puente: si [call] falla, el error llega dentro de
 * [BridgeResult.Failure].
 *
 * # Return
 *
 * Lo que devolvió el puente, en [BridgeResult.Success], o su error, en [BridgeResult.Failure].
 */
suspend fun <T> callBridge(call: () -> T): BridgeResult<T> =
    withContext(Dispatchers.IO) {
        try {
            BridgeResult.Success(call())
        } catch (error: MobileException) {
            BridgeResult.Failure(error)
        }
    }
