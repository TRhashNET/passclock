package net.trhash.passclock.ui.vault.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.trhash.passclock.R
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import net.trhash.passclock.ui.components.ErrorCard
import net.trhash.passclock.ui.components.ScreenHeader
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.VaultEntryType
import net.trhash.passclock.ui.vault.listEntrySummary
import net.trhash.passclock.ui.vault.listEntryType
import uniffi.passclock_mobile.ListAccountDto
import uniffi.passclock_mobile.ListVaultEntryDto
import uniffi.passclock_mobile.ListVaultEntryTypeDto
import uniffi.passclock_mobile.Platform
import uniffi.passclock_mobile.Service
import uniffi.passclock_mobile.VaultBridge

/**
 * # Uso
 *
 * ¿Qué título lleva la sección? «Bóveda», el mismo nombre que en el menú de abajo.
 */
private const val TITLE = "Bóveda"

/**
 * # Uso
 *
 * ¿Qué se ve al entrar en la Bóveda? Esta pantalla: pide al puente las entradas de la bóveda y las
 * muestra agrupadas por tipos. Si el puente devuelve un error, muestra su texto en lugar de la
 * lista.
 *
 * La lista se pide cada vez que la pantalla aparece. Como la sección la vuelve a crear al volver de
 * otra pantalla (crear una cuenta, por ejemplo), sale siempre al día. No lleva contraseñas: el
 * puente no las entrega en la lista.
 *
 * No tiene vista previa: llama al núcleo de Rust, que no corre en el PC. La lista dibujada sí la
 * tiene, con datos de prueba.
 *
 * # Parámetros
 *
 * - [bridge]: la bóveda, a la que se le pide la lista.
 * - [onOpenEntry]: se llama con el identificador de la entrada que se toca. Qué pantalla se abre
 *   lo decide la sección.
 * - [onCreate]: se llama con el tipo que se elige en «¿Qué quieres guardar?».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun EntryListScreen(
    bridge: VaultBridge,
    onOpenEntry: (id: String) -> Unit,
    onCreate: (VaultEntryType) -> Unit,
    modifier: Modifier = Modifier,
) {
    // La lista, pedida al puente fuera del hilo principal en cuanto la pantalla aparece. Mientras
    // llega vale `null`.
    val result by produceState<BridgeResult<List<ListVaultEntryDto>>?>(
        initialValue = null,
        key1 = bridge,
    ) {
        value = callBridge { bridge.listEntries() }
    }

    // Se copia el resultado en `current` para que Kotlin deje leer lo que hay dentro después de
    // comprobar de qué clase es: `result` es un estado y podría cambiar a mitad del `when`.
    when (val current = result) {
        // Mientras llega la lista, la pantalla queda vacía: hoy tarda menos de un fotograma.
        null -> Unit
        is BridgeResult.Success -> EntryList(
            entries = current.value,
            onOpenEntry = onOpenEntry,
            onCreate = onCreate,
            modifier = modifier,
        )
        is BridgeResult.Failure -> Column(
            modifier = modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ScreenHeader(title = TITLE)
            ErrorCard(message = current.message)
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se dibuja la lista de la bóveda? Así: el título con el total, los chips por tipo, una
 * sección por tipo con sus entradas y el botón «+», que abre «¿Qué quieres guardar?». Con la
 * bóveda vacía, la bienvenida en lugar de la lista.
 *
 * Recibe las entradas ya leídas y no llama al puente, así que se puede ver en la vista previa.
 *
 * # Parámetros
 *
 * - [entries]: las entradas de la bóveda, tal como las manda el puente.
 * - [onOpenEntry]: se llama con el identificador de la entrada que se toca.
 * - [onCreate]: se llama con el tipo que se elige en «¿Qué quieres guardar?».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
private fun EntryList(
    entries: List<ListVaultEntryDto>,
    onOpenEntry: (id: String) -> Unit,
    onCreate: (VaultEntryType) -> Unit,
    modifier: Modifier = Modifier,
) {
    // El tipo elegido en los chips (`null` es «Todo») y si la hoja de «+» está abierta. Con
    // rememberSaveable siguen igual al girar el móvil y al volver de otra sección: no son
    // secretos, así que pueden guardarse fuera de la app.
    var selectedType by rememberSaveable { mutableStateOf<VaultEntryType?>(null) }
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }

    val entriesByType = entries.groupBy { entry -> listEntryType(entry.entryType) }

    // Las secciones que se ven: la del tipo elegido, o todas con «Todo». Un tipo sin entradas no
    // tiene sección.
    val visibleTypes = VaultEntryType.entries.filter { entryType ->
        val isChosen = selectedType == null || selectedType == entryType
        isChosen && entriesByType.containsKey(entryType)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = TITLE,
                subtitle = countLabel(entries.size),
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp),
            )
            EntryTypeChips(
                counts = entriesByType.mapValues { (_, typeEntries) -> typeEntries.size },
                selected = selectedType,
                onSelect = { entryType -> selectedType = entryType },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            // Con la bóveda vacía, el aviso en lugar de la lista.
            if (entries.isEmpty()) {
                EmptyVaultMessage()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Abajo, sitio para que el botón «+» no tape la última entrada.
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 96.dp),
                ) {
                    visibleTypes.forEach { entryType ->
                        val typeEntries = entriesByType.getValue(entryType)
                        item(key = "section-${entryType.name}") {
                            SectionHeader(entryType = entryType, count = typeEntries.size)
                        }
                        items(typeEntries, key = { entry -> entry.id }) { entry ->
                            EntryRow(
                                name = entry.name,
                                summary = listEntrySummary(entry.entryType),
                                onClick = { onOpenEntry(entry.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { isSheetOpen = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).size(60.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(
                painter = painterResource(R.drawable.icon_add),
                contentDescription = "Guardar algo nuevo",
                modifier = Modifier.size(26.dp),
            )
        }
    }

    if (isSheetOpen) {
        NewEntrySheet(
            onPick = { entryType ->
                isSheetOpen = false
                onCreate(entryType)
            },
            onDismiss = { isSheetOpen = false },
        )
    }
}

/**
 * # Uso
 *
 * ¿Qué encabeza cada sección de la lista? Este título: el icono del tipo en su color, su nombre
 * en plural y cuántas entradas tiene. El lector de pantalla lo anuncia como título, para poder
 * saltar de sección en sección.
 *
 * # Parámetros
 *
 * - [entryType]: el tipo de la sección.
 * - [count]: cuántas entradas tiene.
 */
@Composable
private fun SectionHeader(entryType: VaultEntryType, count: Int) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .padding(start = 10.dp, top = 16.dp, end = 10.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(entryType.icon),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            // El color del tipo, el mismo que en «¿Qué quieres guardar?» y en el detalle.
            tint = entryType.color,
        )
        Text(
            text = entryType.plural,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = colors.outline,
        )
    }
}

/**
 * # Uso
 *
 * ¿Cómo se dice cuántas entradas hay en la bóveda? Como lo escribe esta función: «1 elemento» o
 * «N elementos».
 *
 * # Parámetros
 *
 * - [count]: cuántas entradas hay.
 *
 * # Return
 *
 * El texto que va debajo del título.
 */
private fun countLabel(count: Int): String = if (count == 1) "1 elemento" else "$count elementos"

/**
 * # Uso
 *
 * ¿Cómo se ve la lista con varias cuentas? Esta vista previa la dibuja en Android Studio con
 * cuentas de prueba de los tres servicios posibles: una web, una app y una IP.
 */
@Preview(heightDp = 640)
@Composable
private fun EntryListPreview() {
    val entries = listOf(
        previewAccount(
            name = "Correo personal",
            service = Service.Web(address = "correo.ejemplo"),
            username = "usuario@correo.ejemplo",
        ),
        previewAccount(
            name = "Banco",
            service = Service.Web(address = "mibanco.ejemplo"),
            username = "",
        ),
        previewAccount(
            name = "Mensajería",
            service = Service.App(platform = Platform.ANDROID, id = "com.mensajes.ejemplo"),
            username = "",
        ),
        previewAccount(
            name = "Router de casa",
            service = Service.Web(address = "192.168.1.1"),
            username = "admin",
        ),
    )
    PassClockTheme {
        // El fondo de la app: sin él, la vista previa sale sobre blanco.
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            EntryList(entries = entries, onOpenEntry = {}, onCreate = {})
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la lista con la bóveda vacía? Esta vista previa la dibuja en Android Studio.
 */
@Preview(heightDp = 640)
@Composable
private fun EntryListEmptyPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            EntryList(entries = emptyList(), onOpenEntry = {}, onCreate = {})
        }
    }
}

/**
 * # Uso
 *
 * ¿De dónde salen las cuentas de las vistas previas? De esta función, que arma una cuenta de
 * prueba con un identificador distinto para cada nombre.
 *
 * # Parámetros
 *
 * - [name]: el nombre de la cuenta.
 * - [service]: su servicio.
 * - [username]: su usuario; vacío si no tiene.
 *
 * # Return
 *
 * La cuenta, con la forma en que la manda el puente en la lista.
 */
private fun previewAccount(name: String, service: Service, username: String) = ListVaultEntryDto(
    id = name.hashCode().toString(),
    name = name,
    entryType = ListVaultEntryTypeDto.Account(
        ListAccountDto(service = service, username = username),
    ),
)
