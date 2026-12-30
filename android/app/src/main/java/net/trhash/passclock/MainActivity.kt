package net.trhash.passclock

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import net.trhash.passclock.ui.AccessScreen
import net.trhash.passclock.ui.credentials.CredentialsPurpose
import net.trhash.passclock.ui.credentials.NewCredentials
import net.trhash.passclock.ui.credentials.NewCredentialsScreen
import net.trhash.passclock.ui.recovery.RecoverAccessScreen
import net.trhash.passclock.ui.recovery.RecoverAccessViewModel
import net.trhash.passclock.ui.setup.SetupScreen
import net.trhash.passclock.ui.setup.SetupViewModel
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultViewModel

/**
 * # Uso
 *
 * ¿Por dónde entra Android a la app? Por esta actividad: es la ventana que abre al tocar el icono
 * de PassClock. Aplica el tema y muestra la pantalla que toca en cada momento.
 */
class MainActivity : ComponentActivity() {

    /**
     * La bóveda, guardada en su `ViewModel` y no en la pantalla. Al girar el móvil, Android destruye
     * esta actividad y crea otra, pero `by viewModels()` le entrega a la nueva el mismo `ViewModel`,
     * con la misma bóveda dentro.
     */
    private val vault: VaultViewModel by viewModels()

    /**
     * El primer arranque. `by viewModels()` no lo crea hasta que alguien lo usa, y eso solo pasa en
     * [Setup], cuando todavía no hay bóveda. Tiene que seguir así: al crearse prepara la llave de
     * Android, y con una bóveda ya guardada eso podría dejarla sin abrir.
     */
    private val setup: SetupViewModel by viewModels()

    /** La recuperación. Tampoco se crea hasta que la persona la necesita, en [RecoverAccess]. */
    private val recovery: RecoverAccessViewModel by viewModels()

    /**
     * # Uso
     *
     * ¿Qué hace la actividad al abrirse, o al crearse otra vez tras girar el móvil?
     *
     * Dibuja de borde a borde de la pantalla, con el tema de PassClock, la pantalla que corresponde
     * al estado de [vault], y conecta cada botón con lo que tiene que hacer.
     *
     * # Parámetros
     *
     * - [savedInstanceState]: lo que Android guardó de la actividad anterior, si la hubo. La app no
     *   lo lee directamente: lo usa Compose para lo que se guarda con `rememberSaveable`.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // PassClock siempre es oscura, también con el móvil en tema claro. `dark` pinta en claro la
        // hora, la batería y los botones del sistema; sin decirlo, seguirían el tema del móvil y
        // saldrían en negro sobre el fondo oscuro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            PassClockTheme {
                AccessScreen(
                    state = vault.state,
                    biometricAccess = vault.biometricAccess,
                    onOpen = vault::openVault,
                    onRecover = vault::startRecovery,
                    onOfferBiometrics = vault::offerBiometrics,
                    onUseBiometrics = vault::openVaultWithBiometrics,
                    onReactivateBiometrics = vault::startReactivation,
                    onSkipReactivation = vault::skipReactivation,
                    setup = { Setup() },
                    recoverAccess = { RecoverAccess() },
                )
            }
        }
    }

    /**
     * # Uso
     *
     * ¿Cómo se unen las pantallas del primer arranque con lo que hace cada botón? Aquí: cada uno
     * llama a su función de [setup]. Al terminar, con la biometría o sin ella, la bóveda nueva pasa
     * a [vault]. «Salir» cierra la app del todo y la quita de las apps recientes.
     */
    @Composable
    private fun Setup() {
        SetupScreen(
            state = setup.state,
            steps = setup.steps,
            onCheckDevice = setup::checkDevice,
            onFinishIntroduction = setup::finishIntroduction,
            onStartSetup = setup::startSetup,
            onActivateBiometrics = setup::startActivation,
            onFinish = { setup.finishSetup(onFinished = vault::enterVault) },
            onExit = ::finishAndRemoveTask,
            newCredentials = {
                ChooseCredentials(
                    credentials = setup.credentials,
                    purpose = CredentialsPurpose.CreateVault(setup.steps),
                    onBack = setup::returnToSetupSteps,
                    onConfirmRecoveryCode = { typed ->
                        setup.confirmRecoveryCode(typed, onFinished = vault::enterVault)
                    },
                )
            },
        )
    }

    /**
     * # Uso
     *
     * ¿Cómo se unen las pantallas de la recuperación con lo que hace cada botón? Aquí: cada uno
     * llama a su función de [recovery]. Al terminar, la bóveda abierta pasa a [vault]; al salir sin
     * terminar, [vault] vuelve a la bóveda cerrada.
     */
    @Composable
    private fun RecoverAccess() {
        RecoverAccessScreen(
            state = recovery.state,
            typedCode = recovery.typedCode,
            onTypedCodeChange = recovery::updateTypedCode,
            onFileChosen = recovery::readFile,
            onSubmitCode = recovery::openWithCode,
            onLeave = {
                recovery.leave()
                vault.cancelRecovery()
            },
            onRetry = recovery::retry,
            onFinish = { recovery.finishRecovery(onFinished = vault::enterVault) },
            newCredentials = {
                ChooseCredentials(
                    credentials = recovery.credentials,
                    purpose = CredentialsPurpose.RecoverAccess,
                    onBack = recovery::returnToCode,
                    onConfirmRecoveryCode = recovery::confirmRecoveryCode,
                )
            },
        )
    }

    /**
     * # Uso
     *
     * ¿Cómo se unen las pantallas de la contraseña maestra y del código de recuperación con lo que
     * hace cada botón? Aquí, igual para el primer arranque y para la recuperación. Solo cambian el
     * principio y el final, que ponen ellos.
     *
     * # Parámetros
     *
     * - [credentials]: las credenciales que está eligiendo la persona.
     * - [purpose]: si son para crear la bóveda o para recuperar el acceso.
     * - [onBack]: se llama al volver atrás desde la primera pantalla.
     * - [onConfirmRecoveryCode]: se llama con los 8 caracteres escritos. Devuelve si coinciden.
     */
    @Composable
    private fun ChooseCredentials(
        credentials: NewCredentials,
        purpose: CredentialsPurpose,
        onBack: () -> Unit,
        onConfirmRecoveryCode: (String) -> Boolean,
    ) {
        NewCredentialsScreen(
            state = credentials.state,
            purpose = purpose,
            onBack = onBack,
            onChooseMasterPassword = credentials::chooseMasterPassword,
            onReturnToMasterPassword = credentials::returnToMasterPassword,
            onAskConfirmation = credentials::askConfirmation,
            onRegenerateRecoveryCode = credentials::regenerateRecoveryCode,
            onConfirmRecoveryCode = onConfirmRecoveryCode,
        )
    }
}
