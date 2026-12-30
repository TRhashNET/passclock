package net.trhash.passclock.ui.vault.create

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import net.trhash.passclock.R
import net.trhash.passclock.ui.components.ButtonIcon
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.GlowingOutlinedButton
import net.trhash.passclock.ui.components.HelpTip
import net.trhash.passclock.ui.vault.VaultEntryType
import net.trhash.passclock.ui.vault.components.FieldLabel
import net.trhash.passclock.ui.vault.components.LabeledTextField
import net.trhash.passclock.ui.vault.components.SecretTextField
import net.trhash.passclock.ui.vault.components.SegmentedPicker
import net.trhash.passclock.ui.vault.components.TextInput
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Cómo se crea una cuenta? Con esta pantalla: el formulario del boceto («Nueva cuenta ·
 * formulario») y el botón «Guardar cuenta», fijo abajo.
 *
 * Lo escrito vive en el borrador ([draft]), que sobrevive al giro del móvil y al cambio de sección.
 * Al guardar, el núcleo valida la cuenta: si la rechaza, el error sale debajo del campo que falló;
 * si la acepta, la pantalla avisa con [onSaved]. Con la flecha o con el botón atrás del sistema se
 * sale sin guardar: el borrador se vacía y la pantalla avisa con [onClose]. Mientras un guardado
 * está en camino no se puede salir: la cuenta podría quedar guardada sin que nadie lo avise.
 *
 * No tiene vista previa: llama al núcleo de Rust, que no corre en el PC. Sus piezas sí la tienen.
 *
 * # Parámetros
 *
 * - [bridge]: la bóveda en la que se guarda la cuenta.
 * - [onClose]: se llama al salir sin guardar.
 * - [onSaved]: se llama cuando la cuenta ya está guardada.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 * - [draft]: el borrador del formulario. Por defecto, el de la actividad, que sobrevive al giro.
 */
@Composable
fun NewAccountScreen(
    bridge: VaultBridge,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    draft: NewAccountViewModel = viewModel(),
) {
    // Si la contraseña se ve. Va en la pantalla y no en el borrador, y con remember: así vuelve a
    // taparse sola al girar el móvil o al cambiar de sección, porque la pantalla se crea de nuevo.
    var isPasswordVisible by remember { mutableStateOf(false) }

    // Y al pasar la app a segundo plano, cuando la pantalla sigue ahí: se tapa al dejar de verse.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isPasswordVisible = false
    }

    // Cuando el borrador avisa de que la cuenta se guardó, la pantalla se da por enterada y se lo
    // pasa a quien la usa. Funciona aunque el móvil haya girado a mitad del guardado.
    LaunchedEffect(draft.isSaved) {
        if (draft.isSaved) {
            draft.acknowledgeSaved()
            onSaved()
        }
    }

    // Salir sin guardar, con la flecha o con el botón atrás del sistema: se descarta lo escrito.
    val discard = {
        if (!draft.isSaving) {
            draft.clear()
            onClose()
        }
    }
    BackHandler(onBack = discard)

    // imePadding: con el teclado abierto, la pantalla se encoge hasta su borde, y el campo en el
    // que se escribe sube a la vista en vez de quedar debajo del teclado.
    Column(modifier = modifier.fillMaxSize().imePadding()) {
        FormHeader(title = "Nueva cuenta", entryType = VaultEntryType.ACCOUNT, onBack = discard)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            LabeledTextField(
                label = "Nombre",
                value = draft.name,
                onValueChange = draft::changeName,
                placeholder = "Ej.: Correo personal",
                error = draft.nameError,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            ServiceField(
                kind = draft.serviceKind,
                service = draft.service,
                error = draft.serviceError,
                onKindChange = draft::changeServiceKind,
                onServiceChange = draft::changeService,
            )

            LabeledTextField(
                label = "Usuario",
                value = draft.username,
                onValueChange = draft::changeUsername,
                isOptional = true,
                placeholder = "usuario@correo.ejemplo",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )

            PasswordField(
                password = draft.password,
                error = draft.passwordError,
                onPasswordChange = draft::changePassword,
                isVisible = isPasswordVisible,
                onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                onGenerate = {
                    draft.generatePassword()
                    // La contraseña nueva llega tapada, como en el generador.
                    isPasswordVisible = false
                },
            )

            LabeledTextField(
                label = "Notas",
                value = draft.notes,
                onValueChange = draft::changeNotes,
                isOptional = true,
                placeholder = "Preguntas de seguridad, códigos de respaldo…",
                singleLine = false,
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }

        // Abajo, fijo: el error que no es de ningún campo, si lo hay, y el botón de guardar.
        Column(
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            draft.formError?.let { message -> ErrorCard(message = message) }
            Button(
                onClick = { draft.save(bridge) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                // Apagado mientras guarda, para que un doble toque no la guarde dos veces.
                enabled = !draft.isSaving,
            ) {
                Text(text = "Guardar cuenta", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se escribe el servicio de la cuenta? En este campo: el selector «Web | App» y, debajo, el
 * texto, con el ejemplo de lo elegido y el «¿Dónde lo encuentro?» que explica de dónde sacarlo.
 *
 * # Parámetros
 *
 * - [kind]: si el servicio es una web o una app.
 * - [service]: el texto del servicio, tal como está escrito.
 * - [error]: el error del servicio, o `null` si no hay.
 * - [onKindChange]: se llama al elegir «Web» o «App».
 * - [onServiceChange]: se llama con el texto nuevo cada vez que la persona escribe.
 */
@Composable
private fun ServiceField(
    kind: ServiceKind,
    service: String,
    error: String?,
    onKindChange: (ServiceKind) -> Unit,
    onServiceChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(text = "Servicio")
        SegmentedPicker(
            options = ServiceKind.entries,
            selected = kind,
            label = { option -> option.label },
            onSelect = onKindChange,
        )
        TextInput(
            value = service,
            onValueChange = onServiceChange,
            modifier = Modifier.padding(top = 2.dp),
            placeholder = kind.placeholder,
            error = error,
            // Teclado de direcciones: sin mayúscula al empezar y con el punto a mano.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        // Para quien no sabe qué escribir: la explicación cambia con «Web» o «App».
        HelpTip(question = "¿Dónde lo encuentro?", answer = kind.whereToFind)
    }
}

/**
 * # Uso
 *
 * ¿Cómo se pone la contraseña de la cuenta? En este campo: el texto tapado con su ojo y, debajo,
 * «Generar contraseña segura», que la rellena con una del generador. Ese botón brilla mientras la
 * contraseña está vacía, para invitar a generarla.
 *
 * # Parámetros
 *
 * - [password]: la contraseña, tal como está escrita.
 * - [error]: el error de la contraseña, o `null` si no hay.
 * - [onPasswordChange]: se llama con el texto nuevo cada vez que la persona escribe.
 * - [isVisible]: si la contraseña se ve o está tapada.
 * - [onToggleVisibility]: se llama al pulsar el ojo.
 * - [onGenerate]: se llama al pulsar «Generar contraseña segura».
 */
@Composable
private fun PasswordField(
    password: String,
    error: String?,
    onPasswordChange: (String) -> Unit,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onGenerate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SecretTextField(
            label = "Contraseña",
            value = password,
            onValueChange = onPasswordChange,
            isVisible = isVisible,
            onToggleVisibility = onToggleVisibility,
            placeholder = "Escríbela o genérala",
            error = error,
        )
        GlowingOutlinedButton(
            onClick = onGenerate,
            // Brilla mientras no hay contraseña, para invitar a generarla; se apaga en cuanto hay
            // una, escrita o generada, y vuelve a brillar si se borra.
            isGlowing = password.isEmpty(),
            modifier = Modifier.height(44.dp),
        ) {
            ButtonIcon(icon = R.drawable.icon_refresh)
            Text(text = "Generar contraseña segura")
        }
    }
}
