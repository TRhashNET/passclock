package net.trhash.passclock.ui.credentials

import net.trhash.passclock.ui.components.Step
import net.trhash.passclock.ui.setup.SetupStep
import net.trhash.passclock.ui.setup.setupProgress

/**
 * # Uso
 *
 * ¿Para qué elige la persona una contraseña maestra y guarda un código de recuperación? Para crear
 * su bóveda o para recuperar el acceso a ella.
 *
 * Los pasos son los mismos en los dos casos, y también las pantallas. Solo cambian los textos, que
 * salen de aquí.
 *
 * # Parámetros
 *
 * - [masterPasswordStep]: por qué paso va la persona al elegir la contraseña maestra.
 * - [masterPasswordTitle]: el título de esa pantalla.
 * - [masterPasswordSubtitle]: la explicación que va debajo del título.
 * - [masterPasswordNotice]: el aviso del final de esa pantalla, o `null` si no lleva.
 * - [masterPasswordBackDescription]: adónde vuelve la flecha de esa pantalla, para el lector de
 *   pantalla.
 * - [recoveryCodeStep]: por qué paso va al ver el código de recuperación y al confirmarlo.
 * - [recoveryCodeTitle]: el título de la pantalla del código.
 * - [recoveryCodeNotice]: el aviso que va debajo del código.
 */
sealed class CredentialsPurpose(
    val masterPasswordStep: Step,
    val masterPasswordTitle: String,
    val masterPasswordSubtitle: String,
    val masterPasswordNotice: String?,
    val masterPasswordBackDescription: String,
    val recoveryCodeStep: Step,
    val recoveryCodeTitle: String,
    val recoveryCodeNotice: String,
) {
    /**
     * # Uso
     *
     * ¿Qué textos se ven cuando todavía no hay bóveda? Estos: son sus primeras credenciales.
     *
     * # Parámetros
     *
     * - [steps]: los pasos del primer arranque en este móvil, para decir cuántos son.
     */
    class CreateVault(steps: List<SetupStep>) : CredentialsPurpose(
        masterPasswordStep = setupProgress(SetupStep.MASTER_PASSWORD, steps),
        masterPasswordTitle = "Crea tu contraseña maestra",
        masterPasswordSubtitle = "Es la llave que abre tu bóveda. Solo tú la conoces: PassClock " +
            "no puede verla ni recuperarla.",
        masterPasswordNotice = "Si la olvidas, solo el código de recuperación (el paso " +
            "siguiente) te deja volver a entrar.",
        masterPasswordBackDescription = "Volver a los pasos",
        recoveryCodeStep = setupProgress(SetupStep.RECOVERY_CODE, steps),
        recoveryCodeTitle = "Guarda tu código de recuperación",
        recoveryCodeNotice = "Se recomienda guardar este archivo en un lugar seguro, bien sea " +
            "escribirlo en un papel y guardar el papel, o en una USB y asegurarla en tu casa. " +
            "Este archivo te permite recuperar el acceso si olvidas la contraseña maestra.",
    )

    /** La persona entró con su código de recuperación: cambia las dos credenciales. */
    data object RecoverAccess : CredentialsPurpose(
        masterPasswordStep = Step(number = 2, total = 3, title = "Contraseña maestra nueva"),
        masterPasswordTitle = "Crea una contraseña maestra nueva",
        masterPasswordSubtitle = "Tus cuentas no cambian. Solo cambia la llave que abre tu bóveda.",
        masterPasswordNotice = null,
        masterPasswordBackDescription = "Volver al código de recuperación",
        recoveryCodeStep = Step(number = 3, total = 3, title = "Código nuevo"),
        recoveryCodeTitle = "Guarda tu código nuevo",
        recoveryCodeNotice = "El código que acabas de usar dejará de servir cuando termines. No " +
            "lo tires todavía, te avisaremos.",
    )
}
