package net.trhash.passclock.ui.generator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.trhash.passclock.R
import net.trhash.passclock.clipboard.copyPassword
import net.trhash.passclock.ui.components.ButtonIcon
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.GlowingTonalButton
import net.trhash.passclock.ui.components.InfoNotice
import net.trhash.passclock.ui.components.PasswordCard
import net.trhash.passclock.ui.components.ScreenHeader

/**
 * # Uso
 *
 * ¿Qué aviso sale al generar una contraseña? Este. La contraseña nueva aparece oculta, y sin el
 * aviso no se nota que cambió.
 */
private const val NEW_PASSWORD_NOTICE = "Contraseña generada, cópiala y ¡mantenla segura!"

/**
 * # Uso
 *
 * ¿Qué aviso sale al copiar la contraseña? Este. Confirma que la copia se hizo, porque el
 * portapapeles no se ve.
 */
private const val COPIED_NOTICE = "Contraseña copiada"

/**
 * # Uso
 *
 * ¿Qué se ve en la sección Generador? Esta pantalla: una contraseña generada por el núcleo, oculta
 * hasta que se pide verla, el selector de su longitud y el botón «Generar». Si el núcleo no puede
 * generarla, muestra el texto del error en lugar de la contraseña.
 *
 * Al generar, avisa abajo de que la contraseña está lista y hace brillar el borde de «Copiar». Al
 * copiar, apaga el brillo y avisa de que la contraseña se copió.
 *
 * No tiene vista previa: llama al núcleo de Rust, que no corre en el PC. Sus piezas sí la tienen.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun GeneratorScreen(modifier: Modifier = Modifier) {
    // Lo que muestra la pantalla. Al cambiar cualquiera de estos valores, Compose vuelve a dibujar
    // lo que lo usa. Se guardan con remember y no con rememberSaveable: este último le entrega el
    // valor al sistema para restaurarlo más tarde, y una contraseña no debe salir de la app.
    var length by remember { mutableIntStateOf(DEFAULT_PASSWORD_LENGTH) }
    var result by remember { mutableStateOf(tryGeneratePassword(DEFAULT_PASSWORD_LENGTH)) }
    var isPasswordVisible by remember { mutableStateOf(false) }

    // Si el núcleo falló, no hay contraseña que copiar, ver en grande ni guardar.
    val hasPassword = result is GenerationResult.Success

    // Después de generar, el borde de «Copiar» brilla para señalar el siguiente paso: la
    // contraseña sale oculta y no hace falta verla para usarla. Se apaga al copiarla.
    var isCopyHighlighted by remember { mutableStateOf(false) }

    // Los avisos que aparecen abajo unos segundos. `notices` lleva la cola de avisos y `scope`
    // permite lanzarlos desde un botón (ver el botón «Generar»).
    val notices = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Lo que hace falta para pedirle algo al sistema, como el portapapeles. Se toma aquí y no
    // dentro del botón: dentro de un onClick no se puede leer.
    val context = LocalContext.current

    // Una caja para poner los avisos encima del resto de la pantalla, pegados abajo.
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ScreenHeader(title = "Generador", subtitle = "Genera tu contraseña segura")

            // Se copia el resultado en `current` porque Kotlin solo deja leer `current.password`
            // tras comprobar `is Success` en un valor que no puede cambiar a mitad del `when`, y
            // `result` es un estado que sí puede cambiar.
            when (val current = result) {
                is GenerationResult.Success -> PasswordCard(
                    password = current.password,
                    isVisible = isPasswordVisible,
                    onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                )
                is GenerationResult.Failure -> ErrorCard(message = current.message)
            }

            LengthSelector(length = length, onLengthChange = { newLength -> length = newLength })

            Button(
                onClick = {
                    result = tryGeneratePassword(length)
                    // Cada contraseña nueva empieza oculta.
                    isPasswordVisible = false

                    // Si el núcleo falló, la tarjeta roja ya lo dice: ni aviso ni borde.
                    isCopyHighlighted = result is GenerationResult.Success
                    if (isCopyHighlighted) {
                        // `showSnackbar` espera a que el aviso desaparezca, así que no puede ir
                        // directamente en el botón: `launch` lo pone en marcha sin esperarlo,
                        // como llamar a una función async de TS sin el await.
                        scope.launch {
                            // Si ya había un aviso en pantalla, se quita para que el nuevo salga
                            // enseguida y no espere su turno en la cola.
                            notices.currentSnackbarData?.dismiss()
                            notices.showSnackbar(NEW_PASSWORD_NOTICE)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                ButtonIcon(icon = R.drawable.ic_refresh, size = 20.dp)
                Text(text = "Generar", style = MaterialTheme.typography.titleMedium)
            }

            // Las dos acciones sobre la contraseña, una al lado de la otra y del mismo ancho.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlowingTonalButton(
                    onClick = {
                        // El botón solo está activo si hay contraseña, pero Kotlin pide
                        // comprobarlo igual para dejar leer `password`.
                        val current = result
                        if (current is GenerationResult.Success) {
                            copyPassword(context, current.password)
                        }
                        // Ya está copiada: el brillo sobra.
                        isCopyHighlighted = false
                        // Igual que en «Generar»: se lanza sin esperarlo, y el aviso de «cópiala»,
                        // si sigue en pantalla, deja su sitio al de «copiada».
                        scope.launch {
                            notices.currentSnackbarData?.dismiss()
                            notices.showSnackbar(COPIED_NOTICE)
                        }
                    },
                    isGlowing = isCopyHighlighted,
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = hasPassword,
                ) {
                    ButtonIcon(icon = R.drawable.ic_copy)
                    Text(text = "Copiar")
                }
                FilledTonalButton(
                    onClick = {
                        // Pendiente: abrir la pantalla «En grande». Hasta entonces, el botón no
                        // hace nada.
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = hasPassword,
                ) {
                    ButtonIcon(icon = R.drawable.ic_fullscreen)
                    Text(text = "En grande")
                }
            }

            TextButton(
                onClick = {
                    // Pendiente: guardar la contraseña en una cuenta nueva de la bóveda. Hasta
                    // entonces, el botón no hace nada.
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = hasPassword,
            ) {
                Text(text = "Guardar en una cuenta nueva")
            }
        }

        // Donde aparecen los avisos: abajo, encima del resto. Cada aviso dura unos segundos y el
        // lector de pantalla lo lee en voz alta.
        SnackbarHost(
            hostState = notices,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        ) { notice ->
            InfoNotice(message = notice.visuals.message)
        }
    }
}
