package net.trhash.passclock.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import net.trhash.passclock.R
import net.trhash.passclock.biometric.BiometricAnswer
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.CredentialError
import net.trhash.passclock.ui.vault.activationError
import net.trhash.passclock.ui.vault.components.IconTile
import net.trhash.passclock.ui.vault.components.TileRow
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Qué se puede cambiar en la sección Ajustes? De momento, si la bóveda se abre con la biometría.
 *
 * Une lo que se ve con lo que hace [SettingsViewModel], y abre la ventana que toque encima.
 *
 * # Parámetros
 *
 * - [bridge]: la bóveda abierta, a la que se le pone o se le quita la biometría.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [settings]: quien enciende y apaga la biometría. Sobrevive al giro del móvil y al cambio de
 *   sección.
 */
@Composable
fun SettingsScreen(
    bridge: VaultBridge,
    modifier: Modifier = Modifier,
    settings: SettingsViewModel = viewModel(),
) {
    // Al entrar en la sección y al volver a la app.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        settings.refresh(bridge)
    }

    SettingsContent(
        isBiometricsActivated = settings.isBiometricsActivated,
        hasBiometrics = settings.hasBiometrics,
        error = settings.error,
        onChangeBiometrics = settings::askToChangeBiometrics,
        modifier = modifier,
    )

    // Sin `else` a propósito: si se añade una ventana, la app no compila hasta que se dibuje.
    when (val dialog: SettingsDialog? = settings.dialog) {
        null -> Unit

        is SettingsDialog.ConfirmingMasterPassword -> ConfirmMasterPasswordDialog(
            error = dialog.error,
            isChecking = dialog.isChecking,
            onConfirm = { masterPassword -> settings.startActivation(bridge, masterPassword) },
            onDismiss = settings::closeDialog,
        )

        is SettingsDialog.RemovingBiometrics -> RemoveBiometricsDialog(
            onConfirm = { settings.remove(bridge) },
            onDismiss = settings::closeDialog,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se coloca Ajustes en la pantalla? De arriba abajo: el título, el interruptor de la
 * biometría y, si hace falta, por qué no se puede usar o por qué falló.
 *
 * Solo dibuja lo que recibe, así que sirve también para las vistas previas.
 *
 * # Parámetros
 *
 * - [isBiometricsActivated]: si la biometría está encendida, o `null` mientras no se sabe.
 * - [hasBiometrics]: si este móvil puede usarla.
 * - [error]: por qué no se pudo encender o apagar, o `null` si no hay.
 * - [onChangeBiometrics]: se llama al tocar el interruptor.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
private fun SettingsContent(
    isBiometricsActivated: Boolean?,
    hasBiometrics: Boolean,
    error: CredentialError.OnCard?,
    onChangeBiometrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Apagada y sin poder encenderla. Encendida se puede quitar siempre, aunque el móvil ya no la
    // pueda usar.
    val isUnavailable: Boolean = isBiometricsActivated == false && !hasBiometrics

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ScreenHeader(title = "Ajustes")

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Abrir la bóveda",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge,
            )

            BiometricsRow(
                isActivated = isBiometricsActivated == true,
                enabled = isBiometricsActivated != null && !isUnavailable,
                onClick = onChangeBiometrics,
            )

            if (isUnavailable) {
                InfoNotice(
                    message = "Para activarla, registra antes tu biometría en los ajustes del " +
                        "móvil. Si no aparece esa opción, este móvil no la tiene.",
                    isJustified = true,
                )
            }

            if (error != null) {
                ErrorCard(message = error.message, detail = error.detail)
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se enciende y se apaga la biometría? Con esta fila, que se puede tocar entera y lleva un
 * interruptor a la derecha. El lector de pantalla dice si está activada.
 *
 * # Parámetros
 *
 * - [isActivated]: si la biometría está encendida.
 * - [enabled]: si se puede cambiar.
 * - [onClick]: se llama al tocar la fila.
 */
@Composable
private fun BiometricsRow(isActivated: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.surfaceVariant),
    ) {
        TileRow(
            title = "Biometría",
            subtitle = "Abre sin escribir la contraseña maestra.",
            onClick = onClick,
            tile = {
                IconTile(size = 44.dp, contentColor = colors.onSurface) {
                    Icon(
                        painter = painterResource(R.drawable.icon_fingerprint),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                }
            },
            modifier = Modifier.semantics {
                role = Role.Switch
                stateDescription = if (isActivated) "Activada" else "Desactivada"
            },
            enabled = enabled,
            trailing = {
                // Sin su propio toque: se toca la fila entera.
                Switch(checked = isActivated, onCheckedChange = null, enabled = enabled)
            },
            maxSubtitleLines = 2,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve Ajustes con la biometría encendida? Esta vista previa lo dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun SettingsScreenPreview() {
    SettingsPreview(isBiometricsActivated = true, hasBiometrics = true, error = null)
}

/**
 * # Uso
 *
 * ¿Cómo se ve Ajustes en un móvil que no puede usar la biometría? Esta vista previa lo dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun SettingsScreenUnavailablePreview() {
    SettingsPreview(isBiometricsActivated = false, hasBiometrics = false, error = null)
}

/**
 * # Uso
 *
 * ¿Cómo se ve Ajustes cuando no se pudo activar la biometría? Esta vista previa lo dibuja en
 * Android Studio.
 */
@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun SettingsScreenFailedPreview() {
    SettingsPreview(
        isBiometricsActivated = false,
        hasBiometrics = true,
        error = activationError(BiometricAnswer.FAILED),
    )
}

/**
 * # Uso
 *
 * ¿Qué tienen en común las tres vistas previas? Esto: el tema y el fondo de la app, que en Ajustes
 * los pone el menú de secciones.
 *
 * # Parámetros
 *
 * Los mismos que [SettingsContent].
 */
@Composable
private fun SettingsPreview(
    isBiometricsActivated: Boolean?,
    hasBiometrics: Boolean,
    error: CredentialError.OnCard?,
) {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            SettingsContent(
                isBiometricsActivated = isBiometricsActivated,
                hasBiometrics = hasBiometrics,
                error = error,
                onChangeBiometrics = {},
            )
        }
    }
}
