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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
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
 * La contraseña, la longitud y el brillo viven en el [generator], así que siguen ahí al cambiar de
 * sección y al girar el móvil. La contraseña vuelve tapada en esos dos casos y al pasar la app a
 * segundo plano.
 *
 * No tiene vista previa: llama al núcleo de Rust, que no corre en el PC. Sus piezas sí la tienen.
 *
 * # Parámetros
 *
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [generator]: lo que muestra el generador. Por defecto, el de la actividad, que sobrevive al
 *   cambio de sección y al giro.
 */
@Composable
fun GeneratorScreen(
    modifier: Modifier = Modifier,
    generator: GeneratorViewModel = viewModel(),
) {
    // Si la contraseña se ve. Va en la pantalla y no en el generador, y con remember: así vuelve a
    // taparse sola al girar el móvil o al cambiar de sección, porque la pantalla se crea de nuevo.
    var isPasswordVisible by remember { mutableStateOf(false) }

    // Y al pasar la app a segundo plano, cuando la pantalla sigue ahí: se tapa al dejar de verse.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isPasswordVisible = false
    }

    // Si el núcleo falló, no hay contraseña que copiar, ver en grande ni guardar.
    val hasPassword = generator.result is GenerationResult.Success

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
            // `generator.result` es un estado que sí puede cambiar.
            when (val current = generator.result) {
                is GenerationResult.Success -> PasswordCard(
                    password = current.password,
                    isVisible = isPasswordVisible,
                    onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                )
                is GenerationResult.Failure -> ErrorCard(message = current.message)
            }

            LengthSelector(length = generator.length, onLengthChange = generator::changeLength)

            Button(
                onClick = {
                    generator.generate()
                    // Cada contraseña nueva empieza oculta.
                    isPasswordVisible = false

                    // Si el núcleo falló, la tarjeta roja ya lo dice: ni aviso ni borde.
                    if (generator.isCopyHighlighted) {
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
                ButtonIcon(icon = R.drawable.icon_refresh, size = 20.dp)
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
                        val current = generator.result
                        if (current is GenerationResult.Success) {
                            copyPassword(context, current.password)
                        }
                        // Ya está copiada: el brillo sobra.
                        generator.markCopied()
                        // Igual que en «Generar»: se lanza sin esperarlo, y el aviso de «cópiala»,
                        // si sigue en pantalla, deja su sitio al de «copiada».
                        scope.launch {
                            notices.currentSnackbarData?.dismiss()
                            notices.showSnackbar(COPIED_NOTICE)
                        }
                    },
                    isGlowing = generator.isCopyHighlighted,
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = hasPassword,
                ) {
                    ButtonIcon(icon = R.drawable.icon_copy)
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
                    ButtonIcon(icon = R.drawable.icon_fullscreen)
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
