package net.trhash.passclock.ui.settings

import net.trhash.passclock.ui.vault.CredentialError

/**
 * # Uso
 *
 * ¿Qué ventana está abierta encima de Ajustes? Una de estas, o ninguna.
 */
sealed interface SettingsDialog {

    /**
     * # Uso
     *
     * ¿Qué se ve al encender la biometría? La ventana que pide la contraseña maestra.
     *
     * # Parámetros
     *
     * - [error]: por qué no se aceptó la última, o `null` si no hay.
     * - [isChecking]: si se está comprobando la que escribió la persona.
     */
    class ConfirmingMasterPassword(
        val error: CredentialError? = null,
        val isChecking: Boolean = false,
    ) : SettingsDialog

    /** Al apagar la biometría: la ventana que pide confirmarlo. */
    data object RemovingBiometrics : SettingsDialog
}
