package net.trhash.passclock.ui.vault

import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿En qué punto está la persona, desde que toca el icono de PassClock hasta que tiene su bóveda
 * abierta?
 *
 * Siempre en uno, y solo uno, de estos estados. De él depende qué se ve:
 *
 * - La primera vez, [SettingUp] y [Open]. Todo lo que pasa en medio lo cuenta `SetupState`, en el
 *   paquete `setup`.
 * - Las demás veces, [Locked], [OpeningVault] y [Open].
 * - Si olvidó la contraseña maestra, [Locked], [RecoveringAccess] y [Open]. Lo que pasa en medio lo
 *   cuenta `RecoverAccessState`, en el paquete `recovery`.
 *
 * Los que guardan un dato son clases normales y no `data class`, para que la bóveda no acabe
 * escrita en un log al convertir el estado en texto.
 */
sealed interface AccessState {

    /** Todavía no hay bóveda: se ve el primer arranque. */
    data object SettingUp : AccessState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando ya hay una bóveda guardada y está cerrada? La pantalla para escribir la
     * contraseña maestra.
     *
     * # Parámetros
     *
     * - [error]: el error con el que falló el último intento, o `null` si no hay.
     */
    class Locked(val error: CredentialError? = null) : AccessState

    /** Se abre la bóveda con la contraseña maestra que escribió la persona. */
    data object OpeningVault : AccessState

    /** La persona no puede usar su contraseña maestra: entra con su código de recuperación. */
    data object RecoveringAccess : AccessState

    /**
     * # Uso
     *
     * ¿Dónde está la bóveda una vez abierta? En este estado, que la guarda mientras se usa.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda abierta.
     */
    class Open(val bridge: VaultBridge) : AccessState
}
