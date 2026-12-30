package net.trhash.passclock.ui.setup

import net.trhash.passclock.ui.components.Step

/**
 * # Uso
 *
 * ¿Qué hay que hacer la primera vez para tener la bóveda lista? Estos tres pasos, en este orden. Si
 * el móvil no puede usar la biometría, son los dos primeros: lo decide [setupSteps].
 *
 * # Parámetros
 *
 * - [title]: qué se configura en el paso.
 * - [description]: para qué sirve, en una frase.
 */
enum class SetupStep(val title: String, val description: String) {
    /** La persona elige su contraseña maestra. */
    MASTER_PASSWORD(
        title = "Contraseña maestra",
        description = "La llave que abre tu bóveda.",
    ),

    /** La persona guarda su código de recuperación fuera del móvil. */
    RECOVERY_CODE(
        title = "Código de recuperación",
        description = "Por si un día olvidas la contraseña maestra.",
    ),

    /** La persona activa la biometría, si quiere. */
    BIOMETRICS(
        title = "Biometría (opcional)",
        description = "Para abrir sin escribir la contraseña maestra.",
    ),
}

/**
 * # Uso
 *
 * ¿Qué pasos se hacen en este móvil? Los tres de [SetupStep], o solo los dos primeros si el móvil
 * no puede usar la biometría: no se ofrece algo que no va a funcionar.
 *
 * # Parámetros
 *
 * - [hasBiometrics]: si el móvil puede usar la biometría.
 *
 * # Return
 *
 * Los pasos, en el orden en que se hacen.
 */
fun setupSteps(hasBiometrics: Boolean): List<SetupStep> =
    if (hasBiometrics) SetupStep.entries else SetupStep.entries - SetupStep.BIOMETRICS

/**
 * # Uso
 *
 * ¿Qué se lee arriba de la pantalla de un paso? «Paso 1 de 3 · Contraseña maestra», por ejemplo.
 * Esta función prepara los datos para `StepProgress`, que lo dibuja.
 *
 * # Parámetros
 *
 * - [step]: el paso en el que está la persona.
 * - [steps]: los pasos que se hacen en este móvil, los que devuelve [setupSteps].
 *
 * # Return
 *
 * El número del paso, cuántos hay y su nombre.
 */
fun setupProgress(step: SetupStep, steps: List<SetupStep>): Step = Step(
    // `indexOf` cuenta desde 0, y las personas, desde 1.
    number = steps.indexOf(step) + 1,
    total = steps.size,
    title = step.title,
)
