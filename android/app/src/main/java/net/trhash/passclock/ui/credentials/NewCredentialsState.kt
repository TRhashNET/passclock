package net.trhash.passclock.ui.credentials

import net.trhash.passclock.ui.vault.CredentialError

/**
 * # Uso
 *
 * ¿En qué punto está la persona mientras elige sus credenciales nuevas?
 *
 * Siempre en uno, y solo uno, de estos estados, en este orden:
 *
 * 1. [ChoosingPassword]: elige su contraseña maestra.
 * 2. [ShowingRecoveryCode]: ve su código de recuperación y lo guarda.
 * 3. [ConfirmingRecoveryCode]: escribe los 8 últimos caracteres, para comprobar que lo guardó.
 *
 * Son clases normales y no `data class`, para que los secretos no acaben escritos en un log al
 * convertir el estado en texto. Al pasar de estado, el anterior se suelta con los suyos.
 */
sealed interface NewCredentialsState {

    /**
     * # Uso
     *
     * ¿Qué se ve al empezar? La pantalla para elegir la contraseña maestra.
     *
     * # Parámetros
     *
     * - [error]: el error con el que falló el último intento, o `null` si no hay.
     */
    class ChoosingPassword(val error: CredentialError? = null) : NewCredentialsState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando la contraseña maestra ya está elegida? El código de recuperación, para que
     * la persona lo guarde.
     *
     * # Parámetros
     *
     * - [credentials]: la contraseña maestra elegida y el código que se enseña.
     * - [isReplacement]: si este código sustituye a otro que la persona ya vio.
     */
    class ShowingRecoveryCode(
        val credentials: VaultCredentials,
        val isReplacement: Boolean,
    ) : NewCredentialsState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando la persona dice que ya guardó el código? La pantalla que lo comprueba, con
     * el código ya oculto.
     *
     * # Parámetros
     *
     * - [credentials]: la contraseña maestra elegida y el código con el que se compara lo escrito.
     */
    class ConfirmingRecoveryCode(val credentials: VaultCredentials) : NewCredentialsState
}

/**
 * # Uso
 *
 * ¿Qué credenciales abren una bóveda? Estas dos, que se eligen juntas y se entregan juntas al
 * puente.
 *
 * Es una clase normal y no una `data class`, porque lleva secretos: así no acaban en un log.
 *
 * # Parámetros
 *
 * - [masterPassword]: la contraseña maestra que eligió la persona.
 * - [recoveryCode]: su código de recuperación en claro, sus 64 caracteres sin espacios.
 */
class VaultCredentials(val masterPassword: String, val recoveryCode: String)
