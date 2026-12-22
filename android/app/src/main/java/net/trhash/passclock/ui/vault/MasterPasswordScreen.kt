package net.trhash.passclock.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.vault.components.SecretTextField

/**
 * # Uso
 *
 * ¿Qué ve la persona mientras la bóveda no está abierta?
 *
 * Esta pantalla, que pide la contraseña maestra en uno de sus dos modos:
 *
 * - crear, la primera vez: la persona elige su contraseña maestra, la repite y se crea la bóveda;
 * - abrir, las demás veces: la persona escribe su contraseña maestra y se abre la bóveda.
 *
 * Mientras el núcleo crea o abre la bóveda, que tarda a propósito, se ve el loader del boceto.
 *
 * Es la versión mínima de la parte 1 del primer arranque del boceto, para probar en el móvil que la
 * bóveda se guarda y se abre. La introducción, la recuperación y la huella llegarán con la
 * recuperación, y con ellas el primer arranque completo.
 *
 * Lo escrito vive solo en la pantalla, con `remember`, nunca con `rememberSaveable`, que lo
 * entregaría al sistema. Los campos se vacían en cuanto se manda la contraseña maestra.
 *
 * # Parámetros
 *
 * - [vaultExists]: si ya hay una bóveda guardada. Decide el modo: abrir si es `true`, crear si es
 *   `false`.
 * - [isWorking]: si la bóveda se está creando o abriendo; mientras tanto se ve el loader.
 * - [error]: el texto del error con el que falló el último intento, o `null` si no hay.
 * - [onCreate]: se llama con la contraseña maestra elegida, en el modo crear.
 * - [onOpen]: se llama con la contraseña maestra escrita, en el modo abrir.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun MasterPasswordScreen(
    vaultExists: Boolean,
    isWorking: Boolean,
    error: String?,
    onCreate: (String) -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    // Lo escrito, solo en la pantalla.
    var masterPassword by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }

    // El error de la repetición: lo decide la pantalla, porque el núcleo no sabe que hay dos campos.
    var mismatchError by remember { mutableStateOf<String?>(null) }

    // Si se ven. Con remember se tapan solos al girar el móvil, porque la pantalla se crea de nuevo;
    // y al pasar la app a segundo plano, con el ON_STOP.
    var isMasterPasswordVisible by remember { mutableStateOf(false) }
    var isRepeatedPasswordVisible by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isMasterPasswordVisible = false
        isRepeatedPasswordVisible = false
    }

    // Al pulsar el botón: en el modo crear, las dos tienen que coincidir. Si está vacía, lo dice el
    // núcleo, que lo comprueba con todos los secretos.
    val submit: () -> Unit = {
        if (!vaultExists && masterPassword != repeatedPassword) {
            mismatchError = "No coincide con la primera."
        } else {
            val typedPassword: String = masterPassword

            // La contraseña maestra sale de la pantalla en cuanto se manda.
            masterPassword = ""
            repeatedPassword = ""
            isMasterPasswordVisible = false
            isRepeatedPasswordVisible = false

            if (vaultExists) {
                onOpen(typedPassword)
            } else {
                onCreate(typedPassword)
            }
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
            if (isWorking) {
                WorkingMessage(isCreating = !vaultExists, modifier = Modifier.weight(1f))
            } else {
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
                            mismatchError = null
                        },
                        isVisible = isMasterPasswordVisible,
                        onToggleVisibility = { isMasterPasswordVisible = !isMasterPasswordVisible },
                        helper = if (vaultExists) null else "Mejor una frase larga que puedas recordar.",
                        error = error,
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

                        // Temporal: hasta que exista la recuperación, olvidarla es perder la bóveda.
                        InfoNotice(
                            message = "Si la olvidas, no podrás volver a abrir tu bóveda: todavía " +
                                "no hay forma de recuperarla.",
                        )
                    }
                }
            }

            // Abajo, fijo: el botón. Apagado mientras trabaja, para que un doble toque no lo repita.
            Button(
                onClick = submit,
                modifier = Modifier
                    .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isWorking,
            ) {
                Text(
                    text = submitLabel(vaultExists = vaultExists, isWorking = isWorking),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Qué se ve mientras el núcleo crea o abre la bóveda?
 *
 * Este aviso, en el centro de la pantalla: el loader dentro de un círculo y el texto que explica
 * por qué tarda. El lector de pantalla lo lee en cuanto aparece.
 *
 * # Parámetros
 *
 * - [isCreating]: si se está creando la bóveda (`true`) o abriendo (`false`); cambia el título.
 * - [modifier]: ajustes de tamaño y posición que pone quien lo usa.
 */
@Composable
private fun WorkingMessage(isCreating: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.size(112.dp),
            shape = CircleShape,
            color = colors.surface,
            contentColor = colors.primary,
            border = BorderStroke(1.dp, colors.surfaceVariant),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(52.dp), color = colors.primary)
            }
        }

        Column(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isCreating) "Creando tu bóveda…" else "Abriendo tu bóveda…",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Tarda un momento a propósito: así, adivinar tu contraseña maestra es " +
                    "lentísimo para cualquiera.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Qué dice el botón de abajo? Depende del modo y de si la bóveda se está creando o abriendo.
 *
 * # Parámetros
 *
 * - [vaultExists]: si ya hay una bóveda guardada (modo abrir) o no (modo crear).
 * - [isWorking]: si la bóveda se está creando o abriendo.
 *
 * # Return
 *
 * El texto del botón.
 */
private fun submitLabel(vaultExists: Boolean, isWorking: Boolean): String =
    when {
        vaultExists && isWorking -> "Abriendo…"
        vaultExists -> "Abrir la bóveda"
        isWorking -> "Creando…"
        else -> "Crear la bóveda"
    }
