package net.trhash.passclock.ui.vault

import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿En qué punto está la persona, desde que toca el icono de PassClock hasta que tiene su bóveda
 * abierta?
 *
 * Siempre en uno, y solo uno, de estos estados. De él depende qué pantalla se ve. La primera vez, el
 * camino es este:
 *
 * 1. [CheckingDevice]: se comprueba el móvil. Si no sirve, [DeviceNotSupported]; si no se pudo
 *    comprobar, [DeviceCheckFailed].
 * 2. [ChoosingPassword]: la persona elige su contraseña maestra.
 * 3. [CreatingVault]: se crea la bóveda. Si el móvil falla, [CreationFailed].
 * 4. [Open]: la bóveda está abierta.
 *
 * Las demás veces es más corto: [Locked], [OpeningVault] y [Open].
 *
 * Los que guardan un dato son clases normales y no `data class`, para que la bóveda no acabe escrita
 * en un log al convertir el estado en texto.
 */
sealed interface AccessState {

    /** Se crea la llave de Android y se le pregunta si la protege la zona segura. */
    data object CheckingDevice : AccessState

    /** La zona segura no protege la llave: en este móvil no se puede usar PassClock. */
    data object DeviceNotSupported : AccessState

    /** Android falló al crear la llave o al decir dónde está. Se puede volver a intentar. */
    data object DeviceCheckFailed : AccessState

    /**
     * # Uso
     *
     * ¿Qué se ve cuando todavía no hay bóveda y el móvil sirve? La pantalla para elegir la
     * contraseña maestra.
     *
     * # Parámetros
     *
     * - [error]: el error con el que falló el último intento, o `null` si no hay.
     */
    class ChoosingPassword(val error: MasterPasswordError? = null) : AccessState

    /**
     * # Uso
     *
     * ¿Qué se ve mientras se crea la bóveda? La transición con los aros y sus frases.
     *
     * # Parámetros
     *
     * - [step]: qué parte de la transición toca.
     */
    class CreatingVault(val step: CreationStep) : AccessState

    /** El chip del móvil falló al crear la bóveda, así que no se ha creado nada. */
    data object CreationFailed : AccessState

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
    class Locked(val error: MasterPasswordError? = null) : AccessState

    /** Se abre la bóveda con la contraseña maestra que escribió la persona. */
    data object OpeningVault : AccessState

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
 * ¿Qué frases se ven mientras se crea la bóveda? Estas tres, en este orden.
 *
 * # Parámetros
 *
 * - [phrase]: la frase que se ve debajo de los aros.
 */
enum class CreationStep(val phrase: String) {
    /** El núcleo está creando la bóveda. */
    BUILDING("Construyendo tu bóveda…"),

    /** La bóveda ya está creada. Es una pausa, para que dé tiempo a leer. */
    PREPARING("Estamos preparando todo para ti…"),

    /** El final: los aros se cierran. */
    READY("Tu bóveda está lista"),
}
