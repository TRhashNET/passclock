package net.trhash.passclock.ui.credentials

import androidx.compose.runtime.Composable
import net.trhash.passclock.ui.components.FadingContent

/**
 * # Uso
 *
 * ¿Qué pantalla se ve mientras la persona elige sus credenciales nuevas?
 *
 * La que corresponde a [state], una por cada estado de [NewCredentialsState]. No decide nada: solo
 * dibuja el estado y avisa de lo que pulsa la persona.
 *
 * # Parámetros
 *
 * - [state]: en qué punto está la persona.
 * - [purpose]: para qué son las credenciales. De ahí salen los textos.
 * - [onBack]: se llama al volver atrás desde la contraseña maestra, que es la primera pantalla.
 * - [onChooseMasterPassword]: se llama con la contraseña maestra elegida.
 * - [onReturnToMasterPassword]: se llama al volver atrás desde el código de recuperación.
 * - [onAskConfirmation]: se llama al pulsar «Ya lo guardé».
 * - [onRegenerateRecoveryCode]: se llama para generar otro código, al volver atrás desde la
 *   confirmación o si la persona dice que no lo guardó.
 * - [onConfirmRecoveryCode]: se llama con los 8 caracteres escritos. Devuelve si coinciden.
 */
@Composable
fun NewCredentialsScreen(
    state: NewCredentialsState,
    purpose: CredentialsPurpose,
    onBack: () -> Unit,
    onChooseMasterPassword: (String) -> Unit,
    onReturnToMasterPassword: () -> Unit,
    onAskConfirmation: () -> Unit,
    onRegenerateRecoveryCode: () -> Unit,
    onConfirmRecoveryCode: (String) -> Boolean,
) {
    FadingContent(state = state) { currentState ->
        // Sin `else` a propósito: si se añade un estado, la app no compila hasta que tenga su
        // pantalla.
        when (currentState) {
            is NewCredentialsState.ChoosingPassword -> NewMasterPasswordScreen(
                purpose = purpose,
                error = currentState.error,
                onBack = onBack,
                onSubmit = onChooseMasterPassword,
            )

            is NewCredentialsState.ShowingRecoveryCode -> RecoveryCodeScreen(
                recoveryCode = currentState.credentials.recoveryCode,
                purpose = purpose,
                isReplacement = currentState.isReplacement,
                onBack = onReturnToMasterPassword,
                onSaved = onAskConfirmation,
            )

            is NewCredentialsState.ConfirmingRecoveryCode -> ConfirmRecoveryCodeScreen(
                purpose = purpose,
                onConfirm = onConfirmRecoveryCode,
                onRegenerate = onRegenerateRecoveryCode,
            )
        }
    }
}
