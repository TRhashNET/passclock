package net.trhash.passclock.ui.vault.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.trhash.passclock.R
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.ui.components.ButtonIcon
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.ItemClass
import net.trhash.passclock.ui.vault.components.ClassIcon
import net.trhash.passclock.ui.vault.components.DetailCard
import net.trhash.passclock.ui.vault.components.DetailCardDivider
import net.trhash.passclock.ui.vault.components.DetailField
import net.trhash.passclock.ui.vault.detailItemClass
import uniffi.passclock_mobile.ExposeAccountDto
import uniffi.passclock_mobile.ExposeItemTypeDto
import uniffi.passclock_mobile.GetAccountDto
import uniffi.passclock_mobile.GetItemDto
import uniffi.passclock_mobile.GetItemTypeDto
import uniffi.passclock_mobile.Site
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Qué texto sale debajo de la tarjeta de secretos mientras están a la vista? Este, que aclara que
 * los espacios entre los grupos de caracteres no forman parte de la contraseña.
 */
private const val REVEALED_CAPTION =
    "La contraseña va sin espacios, solo están para una mejor visualización."

/**
 * # Uso
 *
 * ¿Qué se ve al abrir un elemento de la lista? Esta pantalla, la misma para todas las clases: pide
 * al puente el elemento y muestra lo común a todas (la cabecera con su nombre y su clase, la
 * tarjeta de secretos con «Mostrar / Ocultar» y sus notas). Los campos propios de cada clase los
 * pone el archivo de esa clase; los de la cuenta, AccountFields.kt.
 *
 * Los secretos llegan tapados. «Mostrar» los pide al puente, todos los del elemento a la vez, y
 * vuelven a taparse al pulsar «Ocultar», al girar el móvil, al cambiar de sección y al pasar la app
 * a segundo plano.
 *
 * No tiene vista previa: llama al núcleo de Rust, que no corre en el PC. El detalle dibujado sí la
 * tiene, con datos de prueba.
 *
 * # Parámetros
 *
 * - [bridge]: la bóveda, a la que se le piden el elemento y sus secretos.
 * - [id]: el identificador del elemento que se abre.
 * - [onBack]: se llama al pulsar la flecha o el botón atrás del sistema.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ItemDetailScreen(
    bridge: VaultBridge,
    id: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // El elemento, pedido al puente fuera del hilo principal al abrir la pantalla. Mientras llega
    // vale `null`. No trae secretos: el puente los da aparte, al pulsar «Mostrar».
    val result by produceState<BridgeResult<GetItemDto>?>(
        initialValue = null,
        key1 = bridge,
        key2 = id,
    ) {
        value = callBridge { bridge.getItem(id) }
    }

    // Los secretos a la vista, o `null` mientras están tapados. Con remember, y no en un ViewModel
    // ni con rememberSaveable: se pierden al girar el móvil o al cambiar de sección, porque la
    // pantalla se crea de nuevo, y así vuelven a taparse solos. Nunca a un log: el texto que da su
    // `toString()` lleva la contraseña.
    var secrets by remember(id) { mutableStateOf<ExposeItemTypeDto?>(null) }

    // El texto del error, si el puente no pudo dar los secretos. Sale debajo de su tarjeta.
    var secretsError by remember(id) { mutableStateOf<String?>(null) }

    // La petición de «Mostrar» que está en camino, si la hay. Se guarda para poder cancelarla.
    val scope = rememberCoroutineScope()
    var revealRequest by remember { mutableStateOf<Job?>(null) }

    // Al pasar la app a segundo plano, cuando la pantalla sigue ahí, se tapan. Y si había una
    // petición en camino, se cancela: si no, sus secretos llegarían con la app ya en segundo plano
    // y se verían al volver.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        revealRequest?.cancel()
        secrets = null
    }

    // El botón atrás del sistema vuelve a la lista, como la flecha.
    BackHandler(onBack = onBack)

    // «Mostrar» pide los secretos al puente; «Ocultar» los suelta. Un segundo toque mientras la
    // petición está en camino no hace nada, para no pedirlos dos veces.
    fun toggleSecrets() {
        if (secrets != null) {
            secrets = null
            return
        }
        if (revealRequest?.isActive == true) {
            return
        }
        revealRequest = scope.launch {
            when (val exposed = callBridge { bridge.exposeSecrets(id) }) {
                is BridgeResult.Success -> {
                    secrets = exposed.value
                    secretsError = null
                }
                is BridgeResult.Failure -> secretsError = exposed.message
            }
        }
    }

    // Se copia el resultado en `current` para que Kotlin deje leer lo que hay dentro después de
    // comprobar de qué clase es: `result` es un estado y podría cambiar a mitad del `when`.
    when (val current = result) {
        // Mientras llega el elemento, la pantalla queda vacía: hoy tarda menos de un fotograma.
        null -> Unit
        is BridgeResult.Success -> ItemDetail(
            item = current.value,
            secrets = secrets,
            secretsError = secretsError,
            onToggleSecrets = ::toggleSecrets,
            onBack = onBack,
            modifier = modifier,
        )
        is BridgeResult.Failure -> Column(modifier = modifier.fillMaxSize()) {
            BackButton(onBack = onBack)
            ErrorCard(
                message = current.message,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp),
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se dibuja el detalle de un elemento? Así: la cabecera, la tarjeta con los datos de la
 * clase, la de los secretos y la de las notas, si las tiene.
 *
 * Recibe el elemento y sus secretos ya leídos y no llama al puente, así que se puede ver en la
 * vista previa.
 *
 * # Parámetros
 *
 * - [item]: el elemento, tal como lo manda el puente al abrirlo.
 * - [secrets]: sus secretos a la vista, o `null` mientras están tapados.
 * - [secretsError]: el texto del error si el puente no pudo dar los secretos, o `null`.
 * - [onToggleSecrets]: se llama al pulsar «Mostrar» u «Ocultar».
 * - [onBack]: se llama al pulsar la flecha.
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
private fun ItemDetail(
    item: GetItemDto,
    secrets: ExposeItemTypeDto?,
    secretsError: String?,
    onToggleSecrets: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRevealed = secrets != null

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        DetailHeader(name = item.name, itemClass = detailItemClass(item.itemType), onBack = onBack)

        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DetailCard {
                ClassDataFields(itemType = item.itemType)
            }

            // La tarjeta de secretos y, debajo, la aclaración de los espacios o el error.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailCard {
                    SecretsHeader(isRevealed = isRevealed, onToggle = onToggleSecrets)
                    DetailCardDivider()
                    ClassSecretFields(itemType = item.itemType, secrets = secrets)
                }
                if (isRevealed) {
                    Text(
                        text = REVEALED_CAPTION,
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                secretsError?.let { message -> ErrorCard(message = message) }
            }

            // Las notas son opcionales: sin notas, no hay tarjeta.
            if (item.notes.isNotBlank()) {
                DetailCard {
                    DetailField(label = "Notas", value = item.notes)
                }
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Qué datos de un elemento se ven sin pulsar «Mostrar»? Los que no son secretos, y cuáles son
 * depende de su clase: esta función elige los campos de la clase del elemento.
 *
 * # Parámetros
 *
 * - [itemType]: la clase del elemento, con sus datos.
 */
@Composable
private fun ClassDataFields(itemType: GetItemTypeDto) {
    // Sin `else` a propósito: si el puente añade una clase nueva, la app no compila hasta que esa
    // clase tenga aquí sus campos.
    when (itemType) {
        is GetItemTypeDto.Account -> AccountDataFields(account = itemType.v1)
    }
}

/**
 * # Uso
 *
 * ¿Qué secretos tiene un elemento, y cómo se muestran? Los de su clase: esta función elige los
 * campos secretos de la clase del elemento, tapados mientras no se pulse «Mostrar».
 *
 * Los secretos llegan del puente aparte, así que se comprueba que sean de la misma clase que el
 * elemento; si no lo fueran, se quedan tapados.
 *
 * # Parámetros
 *
 * - [itemType]: la clase del elemento.
 * - [secrets]: sus secretos a la vista, o `null` mientras están tapados.
 */
@Composable
private fun ClassSecretFields(itemType: GetItemTypeDto, secrets: ExposeItemTypeDto?) {
    // Sin `else`, por lo mismo que en ClassDataFields.
    when (itemType) {
        is GetItemTypeDto.Account -> AccountSecretFields(
            secrets = (secrets as? ExposeItemTypeDto.Account)?.v1,
        )
    }
}

/**
 * # Uso
 *
 * ¿Qué hay arriba del detalle? Esta cabecera: la flecha para volver y, debajo, el icono de la clase
 * con el nombre del elemento y, en gris, su clase («Cuenta»).
 *
 * # Parámetros
 *
 * - [name]: el nombre del elemento.
 * - [itemClass]: su clase.
 * - [onBack]: se llama al pulsar la flecha.
 */
@Composable
private fun DetailHeader(name: String, itemClass: ItemClass, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Column {
        BackButton(onBack = onBack)
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClassIcon(itemClass = itemClass, size = 56.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = name,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Text(
                    text = itemClass.singular,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se vuelve del detalle a la lista? Con esta flecha.
 *
 * # Parámetros
 *
 * - [onBack]: se llama al pulsarla.
 */
@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 8.dp)) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = "Volver a la bóveda",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * # Uso
 *
 * ¿Qué va en la primera fila de la tarjeta de secretos? El candado, el título «Secretos» y el botón
 * para mostrarlos u ocultarlos. El candado va cerrado y en gris mientras están tapados, y abierto y
 * en azul (informativo) mientras están a la vista.
 *
 * # Parámetros
 *
 * - [isRevealed]: si los secretos están a la vista.
 * - [onToggle]: se llama al pulsar el botón.
 */
@Composable
private fun SecretsHeader(isRevealed: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(if (isRevealed) R.drawable.ic_lock_open else R.drawable.ic_lock),
            // Decorativo: el botón de al lado ya dice si están a la vista.
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (isRevealed) colors.tertiary else colors.outline,
        )
        Text(
            text = "Secretos",
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        RevealButton(isRevealed = isRevealed, onClick = onToggle)
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ven y se ocultan los secretos? Con este botón: «Mostrar», naranja, mientras están
 * tapados; «Ocultar», solo con el contorno, mientras están a la vista.
 *
 * # Parámetros
 *
 * - [isRevealed]: si los secretos están a la vista.
 * - [onClick]: se llama al pulsar el botón.
 */
@Composable
private fun RevealButton(isRevealed: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    if (isRevealed) {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.height(44.dp),
            border = BorderStroke(1.dp, colors.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
        ) {
            ButtonIcon(icon = R.drawable.ic_visibility_off)
            Text(text = "Ocultar")
        }
    } else {
        Button(onClick = onClick, modifier = Modifier.height(44.dp)) {
            ButtonIcon(icon = R.drawable.ic_visibility)
            Text(text = "Mostrar")
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el detalle con los secretos tapados? Esta vista previa lo dibuja en Android Studio
 * con una cuenta de prueba.
 */
@Preview(heightDp = 760)
@Composable
private fun ItemDetailHiddenPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ItemDetail(
                item = previewItem(),
                secrets = null,
                secretsError = null,
                onToggleSecrets = {},
                onBack = {},
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve el detalle con los secretos a la vista? Esta vista previa lo dibuja en Android
 * Studio con una cuenta y una contraseña de prueba.
 */
@Preview(heightDp = 760)
@Composable
private fun ItemDetailRevealedPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ItemDetail(
                item = previewItem(),
                secrets = ExposeItemTypeDto.Account(ExposeAccountDto(password = "Prueba#1234-Demo")),
                secretsError = null,
                onToggleSecrets = {},
                onBack = {},
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿De dónde sale la cuenta de las vistas previas? De esta función, que arma una cuenta de prueba.
 *
 * # Return
 *
 * La cuenta, con la forma en que la manda el puente al abrir un elemento.
 */
private fun previewItem() = GetItemDto(
    id = "1",
    name = "Correo personal",
    notes = "Correo de recuperación de las demás cuentas.",
    itemType = GetItemTypeDto.Account(
        GetAccountDto(
            site = Site.Web(address = "correo.ejemplo"),
            username = "usuario@correo.ejemplo",
        ),
    ),
)
