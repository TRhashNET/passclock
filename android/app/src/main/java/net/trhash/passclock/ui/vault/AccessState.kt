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
 * - Si su biometría dejó de servir, [Locked], [OpeningVault], [ReactivatingBiometrics] y [Open].
 *   Si es porque ya no queda ninguna registrada en el móvil, sin [ReactivatingBiometrics].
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

    /** Se abre la bóveda, con la contraseña maestra o con la biometría. */
    data object OpeningVault : AccessState

    /** La persona no puede usar su contraseña maestra: entra con su código de recuperación. */
    data object RecoveringAccess : AccessState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando la biometría dejó de servir y la persona ya abrió la bóveda, con su
     * contraseña maestra o con su código de recuperación? La pantalla para activarla otra vez, si
     * quiere.
     *
     * # Parámetros
     *
     * - [bridge]: la bóveda, ya abierta. No se entra en ella hasta activarla o saltárselo.
     * - [error]: por qué no se pudo activar en el último intento, o `null` si no hay ningún fallo
     *   que enseñar.
     */
    class ReactivatingBiometrics(
        val bridge: VaultBridge,
        val error: CredentialError.OnCard? = null,
    ) : AccessState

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

/**
 * # Uso
 *
 * ¿Se puede abrir la bóveda cerrada con la biometría? De la respuesta depende lo que ofrece la
 * pantalla de la contraseña maestra.
 */
enum class BiometricAccess {
    /** No, porque la persona no la ha activado. También mientras se está mirando. */
    NOT_ACTIVATED,

    /** Sí. Se ofrece junto a la contraseña maestra. */
    READY,

    /** No, porque dejó de servir. Hay que entrar con la contraseña maestra y activarla otra vez. */
    LOST,

    /**
     * No, porque ya no queda ninguna registrada en el móvil. Hay que entrar con la contraseña
     * maestra, y no se puede activar hasta registrar una.
     */
    NOT_ENROLLED,
}
