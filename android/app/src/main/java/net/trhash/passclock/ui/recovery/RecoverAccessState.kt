package net.trhash.passclock.ui.recovery

import net.trhash.passclock.ui.credentials.VaultCredentials
import net.trhash.passclock.ui.vault.CredentialError
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿En qué punto está la persona mientras recupera el acceso a su bóveda?
 *
 * Siempre en uno, y solo uno, de estos estados. De él depende qué pantalla se ve. El camino es:
 *
 * 1. [EnteringCode]: da su código de recuperación, con el archivo o a mano.
 * 2. [ChoosingCredentials]: el código abrió la bóveda, y la persona elige otra contraseña maestra y
 *    guarda otro código. Lo que pasa dentro lo cuenta `NewCredentialsState`, en el paquete
 *    `credentials`.
 * 3. [RecoveringVault]: se cambian los dos candados de la bóveda. Si falla, [RecoveryFailed].
 * 4. [Finished]: el código anterior ya no sirve, y se le dice que puede deshacerse de él.
 *
 * Hasta el paso 3, el código con el que entró sigue abriendo la bóveda: puede dejarlo a medias sin
 * perder nada.
 *
 * Los que guardan un dato son clases normales y no `data class`, para que los secretos no acaben
 * escritos en un log al convertir el estado en texto.
 */
sealed interface RecoverAccessState {

    /**
     * # Uso
     *
     * ¿Qué se ve al empezar? La pantalla para subir el archivo o escribir el código.
     *
     * # Parámetros
     *
     * - [fileCode]: el código que se leyó del archivo, o `null` si no se ha leído ninguno.
     * - [error]: el error con el que falló el último intento, o `null` si no hay.
     */
    class EnteringCode(
        val fileCode: String? = null,
        val error: CredentialError? = null,
    ) : RecoverAccessState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando el código abrió la bóveda? Las pantallas para elegir la contraseña maestra
     * y guardar el código nuevos.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda, ya abierta. No se entra en ella hasta el final.
     */
    class ChoosingCredentials(val bridge: VaultBridge) : RecoverAccessState

    /**
     * # Uso
     *
     * ¿Qué se ve mientras se cambian los candados? La transición con los aros y sus frases.
     *
     * # Parámetros
     *
     * - [step]: qué parte de la transición toca.
     */
    class RecoveringVault(val step: RecoveryStep) : RecoverAccessState

    /**
     * # Uso
     *
     * ¿Qué pasa si no se pudieron cambiar los candados? La bóveda sigue con los de antes, y la
     * persona puede repetir solo ese último paso.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     * - [credentials]: las credenciales nuevas, que la persona ya eligió y guardó.
     */
    class RecoveryFailed(
        val bridge: VaultBridge,
        val credentials: VaultCredentials,
    ) : RecoverAccessState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando los candados ya cambiaron? El aviso de que el código anterior ya no sirve.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta, lista para entrar.
     */
    class Finished(val bridge: VaultBridge) : RecoverAccessState
}

/**
 * # Uso
 *
 * ¿Qué frases se ven mientras se recupera la bóveda? Estas dos, en este orden.
 *
 * # Parámetros
 *
 * - [phrase]: la frase que se ve debajo de los aros.
 */
enum class RecoveryStep(val phrase: String) {
    /** El núcleo está cambiando los candados. */
    RECOVERING("Recuperando tu bóveda…"),

    /** Los candados ya cambiaron. Es una pausa, para que dé tiempo a leer. */
    PREPARING("Estamos preparando todo para ti…"),
}
