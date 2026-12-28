package net.trhash.passclock.ui.setup

import net.trhash.passclock.ui.components.Step

/**
 * # Uso
 *
 * ¿Qué hay que hacer la primera vez para tener la bóveda lista? Estos tres pasos, en este orden.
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
        title = "Huella o cara (opcional)",
        description = "Para abrir sin escribir la contraseña maestra.",
    ),
}

/**
 * # Uso
 *
 * ¿Qué se lee arriba de la pantalla de un paso? «Paso 1 de 3 · Contraseña maestra», por ejemplo.
 * Esta función prepara los datos para `StepProgress`, que lo dibuja.
 *
 * # Parámetros
 *
 * - [step]: el paso en el que está la persona.
 *
 * # Return
 *
 * El número del paso, cuántos hay y su nombre.
 */
fun setupProgress(step: SetupStep): Step = Step(
    // `ordinal` cuenta desde 0, y las personas, desde 1.
    number = step.ordinal + 1,
    total = SetupStep.entries.size,
    title = step.title,
)
