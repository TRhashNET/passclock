package net.trhash.passclock.ui.setup

/**
 * # Uso
 *
 * ¿En qué punto está la persona mientras configura su bóveda por primera vez?
 *
 * Siempre en uno, y solo uno, de estos estados. De él depende qué pantalla se ve. El camino es:
 *
 * 1. [CheckingDevice]: se comprueba el móvil. Si no sirve, [DeviceNotSupported]; si no se pudo
 *    comprobar, [DeviceCheckFailed].
 * 2. [Introduction]: se cuenta qué hace PassClock.
 * 3. [SetupSteps]: se enseñan los pasos que hay que hacer.
 * 4. [ChoosingCredentials]: la persona elige su contraseña maestra y guarda su código de
 *    recuperación. Lo que pasa dentro lo cuenta `NewCredentialsState`, en el paquete `credentials`.
 * 5. [CreatingVault]: se crea la bóveda. Si el móvil falla, [CreationFailed].
 */
sealed interface SetupState {

    /** Se crea la llave de Android y se le pregunta si la protege la zona segura. */
    data object CheckingDevice : SetupState

    /** La zona segura no protege la llave: en este móvil no se puede usar PassClock. */
    data object DeviceNotSupported : SetupState

    /** Android falló al crear la llave o al decir dónde está. Se puede volver a intentar. */
    data object DeviceCheckFailed : SetupState

    /** El móvil sirve y todavía no hay bóveda: se ve la introducción. */
    data object Introduction : SetupState

    /** La introducción ya se vio: se enseñan los pasos para configurar la bóveda. */
    data object SetupSteps : SetupState

    /** La persona elige su contraseña maestra y guarda su código de recuperación. */
    data object ChoosingCredentials : SetupState

    /**
     * # Uso
     *
     * ¿Qué se ve mientras se crea la bóveda? La transición con los aros y sus frases.
     *
     * # Parámetros
     *
     * - [step]: qué parte de la transición toca.
     */
    class CreatingVault(val step: CreationStep) : SetupState

    /** El chip del móvil falló al crear la bóveda, así que no se ha creado nada. */
    data object CreationFailed : SetupState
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
