package net.trhash.passclock.ui.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.errorMessage
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.SecretTextField
import uniffi.passclock_mobile.MobileException

/**
 * # Uso
 *
 * ¿Cuántos caracteres tiene, como mínimo, una contraseña maestra? Ocho.
 *
 * Quien lo decide es el núcleo, en `MIN_MASTER_PASSWORD_LENGTH`
 * (crates/passclock/src/secret/master_password.rs). Aquí se repite para avisar antes de mandarla: si
 * cambia allí, hay que cambiarlo aquí.
 */
const val MIN_MASTER_PASSWORD_LENGTH = 8

/**
 * # Uso
 *
 * ¿Dónde escribe la persona su contraseña maestra?
 *
 * En esta pantalla, que la pide en uno de sus dos modos:
 *
 * - crear, la primera vez: la persona elige su contraseña maestra y la repite;
 * - abrir, las demás veces: la persona la escribe para abrir la bóveda.
 *
 * Lo escrito vive solo en la pantalla, con `remember`, nunca con `rememberSaveable`, que lo
 * entregaría al sistema. Los campos se vacían en cuanto se manda la contraseña maestra. Si es
 * demasiado corta o las dos no coinciden, no se manda, y lo escrito sigue ahí para corregirlo.
 *
 * # Parámetros
 *
 * - [vaultExists]: si ya hay una bóveda guardada. Decide el modo: abrir si es `true`, crear si es
 *   `false`.
 * - [error]: el error con el que falló el último intento, o `null` si no hay.
 * - [onSubmit]: se llama con la contraseña maestra escrita, al pulsar el botón.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun MasterPasswordScreen(
    vaultExists: Boolean,
    error: MasterPasswordError?,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    // Lo escrito, solo en la pantalla.
    var masterPassword by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }

    // Lo que hay que corregir, debajo de cada campo. El del primero empieza con el error que dio el
    // núcleo, si era de la contraseña maestra, y desaparece al volver a escribir.
    var passwordError by remember(error) {
        mutableStateOf((error as? MasterPasswordError.OnField)?.message)
    }
    var mismatchError by remember { mutableStateOf<String?>(null) }

    // Si se ven. Con remember se tapan solos al girar el móvil, porque la pantalla se crea de nuevo;
    // y al pasar la app a segundo plano, con el ON_STOP.
    var isMasterPasswordVisible by remember { mutableStateOf(false) }
    var isRepeatedPasswordVisible by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isMasterPasswordVisible = false
        isRepeatedPasswordVisible = false
    }

    // Al pulsar el botón. Lo que se puede comprobar aquí se comprueba antes de mandarla, porque al
    // mandarla se borra lo escrito.
    val submit: () -> Unit = {
        // Caracteres completos, como los cuenta el núcleo: un emoji es uno, aunque Kotlin lo guarde
        // en dos trozos.
        val characterCount: Int = masterPassword.codePointCount(0, masterPassword.length)

        if (characterCount < MIN_MASTER_PASSWORD_LENGTH) {
            // El mismo texto que se vería si la rechazara el núcleo.
            passwordError = errorMessage(MobileException.SecretTooShortException())
        } else if (!vaultExists && masterPassword != repeatedPassword) {
            mismatchError = "No coincide con la primera."
        } else {
            val typedPassword: String = masterPassword

            // La contraseña maestra sale de la pantalla en cuanto se manda.
            masterPassword = ""
            repeatedPassword = ""
            isMasterPasswordVisible = false
            isRepeatedPasswordVisible = false

            // Cierra el teclado ya, sin esperar a que esta pantalla termine de desvanecerse.
            focusManager.clearFocus()

            onSubmit(typedPassword)
        }
    }

    // El fondo de la app, con el color del texto explícito (ver «Interfaz de Android» en CLAUDE.md).
    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.background,
        contentColor = colors.onBackground,
    ) {
        // safeDrawingPadding: deja libres las barras del sistema y, con el teclado abierto, el
        // espacio del teclado, para que el botón suba con él.
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, top = 40.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (vaultExists) {
                    ScreenHeader(
                        title = "Bóveda cerrada",
                        subtitle = "Escribe tu contraseña maestra para abrirla.",
                    )
                } else {
                    ScreenHeader(
                        title = "Crea tu contraseña maestra",
                        subtitle = "Es la llave que abre tu bóveda. Solo tú la conoces: " +
                            "PassClock no puede verla ni recuperarla.",
                    )
                }

                SecretTextField(
                    label = "Contraseña maestra",
                    value = masterPassword,
                    onValueChange = { value ->
                        masterPassword = value
                        passwordError = null
                        mismatchError = null
                    },
                    isVisible = isMasterPasswordVisible,
                    onToggleVisibility = { isMasterPasswordVisible = !isMasterPasswordVisible },
                    helper = if (vaultExists) {
                        null
                    } else {
                        "Al menos $MIN_MASTER_PASSWORD_LENGTH caracteres. Mejor una frase larga " +
                            "que puedas recordar."
                    },
                    error = passwordError,
                )

                if (!vaultExists) {
                    SecretTextField(
                        label = "Repite la contraseña maestra",
                        value = repeatedPassword,
                        onValueChange = { value ->
                            repeatedPassword = value
                            mismatchError = null
                        },
                        isVisible = isRepeatedPasswordVisible,
                        onToggleVisibility = {
                            isRepeatedPasswordVisible = !isRepeatedPasswordVisible
                        },
                        error = mismatchError,
                    )
                }

                // Los errores que no son de lo que escribió la persona.
                if (error is MasterPasswordError.OnCard) {
                    ErrorCard(message = error.message, detail = error.detail)
                }

                if (!vaultExists) {
                    // Temporal: hasta que exista la recuperación, olvidarla es perder la bóveda.
                    InfoNotice(
                        message = "Si la olvidas, no podrás volver a abrir tu bóveda: todavía " +
                            "no hay forma de recuperarla.",
                    )
                }
            }

            // Abajo, fijo: el botón.
            Button(
                onClick = submit,
                modifier = Modifier
                    .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(
                    text = if (vaultExists) "Abrir la bóveda" else "Crear la bóveda",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla en el modo crear, con un error de la contraseña maestra? Esta vista previa
 * la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenCreatePreview() {
    PassClockTheme {
        MasterPasswordScreen(
            vaultExists = false,
            error = masterPasswordError(MobileException.SecretTooShortException()),
            onSubmit = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla en el modo abrir cuando ha fallado el chip del móvil? Esta vista previa la
 * dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenChipFailedPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            vaultExists = true,
            error = masterPasswordError(MobileException.ChipFailedException()),
            onSubmit = {},
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la pantalla en el modo abrir cuando la llave del chip ya no existe? Esta vista previa
 * la dibuja en Android Studio.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun MasterPasswordScreenKeyLostPreview() {
    PassClockTheme {
        MasterPasswordScreen(
            vaultExists = true,
            error = masterPasswordError(MobileException.ChipKeyLostException()),
            onSubmit = {},
        )
    }
}
