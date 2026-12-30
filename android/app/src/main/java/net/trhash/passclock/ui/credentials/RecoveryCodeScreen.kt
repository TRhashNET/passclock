package net.trhash.passclock.ui.credentials

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.ui.components.ActionScreen
import net.trhash.passclock.ui.components.BackButton
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.components.StepProgress
import net.trhash.passclock.ui.setup.SetupStep
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Dónde ve la persona su código de recuperación? En esta pantalla, al crear la bóveda y al
 * recuperar el acceso. Lo copia en un papel o lo comparte como archivo, y avisa de que ya lo
 * guardó.
 *
 * Un código que ya se enseñó no se vuelve a enseñar (decisión 0013). Por eso, cuando la persona
 * vuelve aquí desde la confirmación, el código es otro, y la pantalla se lo dice.
 *
 * # Parámetros
 *
 * - [recoveryCode]: el código de recuperación en claro, sus 64 caracteres sin espacios.
 * - [purpose]: si es para crear la bóveda o para recuperar el acceso. De ahí salen los textos.
 * - [isReplacement]: si este código sustituye a otro que la persona ya vio.
 * - [onBack]: se llama al volver, con la flecha o con el botón «atrás» del móvil.
 * - [onSaved]: se llama al pulsar «Ya lo guardé».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun RecoveryCodeScreen(
    recoveryCode: String,
    purpose: CredentialsPurpose,
    isReplacement: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    ActionScreen(
        buttonLabel = "Ya lo guardé",
        onButtonClick = onSaved,
        modifier = modifier,
        header = { BackButton(description = "Volver a la contraseña maestra", onClick = onBack) },
    ) {
        StepProgress(step = purpose.recoveryCodeStep)

        ScreenHeader(
            title = purpose.recoveryCodeTitle,
            subtitle = if (isReplacement) {
                "Este código sustituye al que viste antes. Cópialo en un papel o sácalo como " +
                    "archivo."
            } else {
                "Cópialo en un papel o sácalo como archivo. PassClock no se queda con ninguna " +
                    "copia."
            },
        )

        RecoveryCodeCard(recoveryCode = recoveryCode)

        ShareRecoveryCodeButton(recoveryCode = recoveryCode)

        InfoNotice(
            message = purpose.recoveryCodeNotice,
            isJustified = true,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla con el primer código? Esta vista previa la dibuja en Android Studio con
 * un código de mentira.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun RecoveryCodeScreenPreview() {
    PassClockTheme {
        RecoveryCodeScreen(
            recoveryCode = SAMPLE_RECOVERY_CODE,
            purpose = CredentialsPurpose.CreateVault(SetupStep.entries),
            isReplacement = false,
            onBack = {},
            onSaved = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla cuando el código sustituye a otro? Esta vista previa la dibuja en Android
 * Studio con un código de mentira.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun RecoveryCodeScreenReplacementPreview() {
    PassClockTheme {
        RecoveryCodeScreen(
            // El mismo, al revés, para que se vea que es otro.
            recoveryCode = SAMPLE_RECOVERY_CODE.reversed(),
            purpose = CredentialsPurpose.RecoverAccess,
            isReplacement = true,
            onBack = {},
            onSaved = {},
        )
    }
}
