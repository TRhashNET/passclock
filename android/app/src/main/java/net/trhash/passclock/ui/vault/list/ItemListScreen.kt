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
import net.trhash.passclock.ui.vault.ItemClass
import net.trhash.passclock.ui.vault.listItemClass
import net.trhash.passclock.ui.vault.listItemSummary
import uniffi.passclock_mobile.ListAccountDto
import uniffi.passclock_mobile.ListItemDto
import uniffi.passclock_mobile.ListItemTypeDto
import uniffi.passclock_mobile.Platform
import uniffi.passclock_mobile.Site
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
 * ¿Qué se ve al entrar en la Bóveda? Esta pantalla: pide al puente los elementos de la bóveda y los
 * muestra agrupados por clases. Si el puente devuelve un error, muestra su texto en lugar de la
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
 * - [onOpenItem]: se llama con el identificador del elemento que se toca. Qué pantalla se abre lo
 *   decide la sección.
 * - [onCreate]: se llama con la clase que se elige en «¿Qué quieres guardar?».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun ItemListScreen(
    bridge: VaultBridge,
    onOpenItem: (id: String) -> Unit,
    onCreate: (ItemClass) -> Unit,
    modifier: Modifier = Modifier,
) {
    // La lista, pedida al puente fuera del hilo principal en cuanto la pantalla aparece. Mientras
    // llega vale `null`.
    val result by produceState<BridgeResult<List<ListItemDto>>?>(
        initialValue = null,
        key1 = bridge,
    ) {
        value = callBridge { bridge.listItems() }
    }

    // Se copia el resultado en `current` para que Kotlin deje leer lo que hay dentro después de
    // comprobar de qué clase es: `result` es un estado y podría cambiar a mitad del `when`.
    when (val current = result) {
        // Mientras llega la lista, la pantalla queda vacía: hoy tarda menos de un fotograma.
        null -> Unit
        is BridgeResult.Success -> ItemList(
            items = current.value,
            onOpenItem = onOpenItem,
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
 * ¿Cómo se dibuja la lista de la bóveda? Así: el título con el total, los chips por clase, una
 * sección por clase con sus elementos y el botón «+», que abre «¿Qué quieres guardar?». Con la
 * bóveda vacía, la bienvenida en lugar de la lista.
 *
 * Recibe los elementos ya leídos y no llama al puente, así que se puede ver en la vista previa.
 *
 * # Parámetros
 *
 * - [items]: los elementos de la bóveda, tal como los manda el puente.
 * - [onOpenItem]: se llama con el identificador del elemento que se toca.
 * - [onCreate]: se llama con la clase que se elige en «¿Qué quieres guardar?».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
private fun ItemList(
    items: List<ListItemDto>,
    onOpenItem: (id: String) -> Unit,
    onCreate: (ItemClass) -> Unit,
    modifier: Modifier = Modifier,
) {
    // La clase elegida en los chips (`null` es «Todo») y si la hoja de «+» está abierta. Con
    // rememberSaveable siguen igual al girar el móvil y al volver de otra sección: no son
    // secretos, así que pueden guardarse fuera de la app.
    var selectedClass by rememberSaveable { mutableStateOf<ItemClass?>(null) }
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }

    val itemsByClass = items.groupBy { item -> listItemClass(item.itemType) }

    // Las secciones que se ven: la de la clase elegida, o todas con «Todo». Una clase sin
    // elementos no tiene sección.
    val visibleClasses = ItemClass.entries.filter { itemClass ->
        val isChosen = selectedClass == null || selectedClass == itemClass
        isChosen && itemsByClass.containsKey(itemClass)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = TITLE,
                subtitle = countLabel(items.size),
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp),
            )
            ItemClassChips(
                counts = itemsByClass.mapValues { (_, classItems) -> classItems.size },
                selected = selectedClass,
                onSelect = { itemClass -> selectedClass = itemClass },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            // Con la bóveda vacía, el aviso en lugar de la lista.
            if (items.isEmpty()) {
                EmptyVaultMessage()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Abajo, sitio para que el botón «+» no tape el último elemento.
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 96.dp),
                ) {
                    visibleClasses.forEach { itemClass ->
                        val classItems = itemsByClass.getValue(itemClass)
                        item(key = "section-${itemClass.name}") {
                            SectionHeader(itemClass = itemClass, count = classItems.size)
                        }
                        items(classItems, key = { item -> item.id }) { item ->
                            ItemRow(
                                name = item.name,
                                summary = listItemSummary(item.itemType),
                                onClick = { onOpenItem(item.id) },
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
                painter = painterResource(R.drawable.ic_add),
                contentDescription = "Guardar algo nuevo",
                modifier = Modifier.size(26.dp),
            )
        }
    }

    if (isSheetOpen) {
        NewItemSheet(
            onPick = { itemClass ->
                isSheetOpen = false
                onCreate(itemClass)
            },
            onDismiss = { isSheetOpen = false },
        )
    }
}

/**
 * # Uso
 *
 * ¿Qué encabeza cada sección de la lista? Este título: el icono de la clase en su color, su nombre
 * en plural y cuántos elementos tiene. El lector de pantalla lo anuncia como título, para poder
 * saltar de sección en sección.
 *
 * # Parámetros
 *
 * - [itemClass]: la clase de la sección.
 * - [count]: cuántos elementos tiene.
 */
@Composable
private fun SectionHeader(itemClass: ItemClass, count: Int) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .padding(start = 10.dp, top = 16.dp, end = 10.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(itemClass.icon),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            // El color de la clase, el mismo que en «¿Qué quieres guardar?» y en el detalle.
            tint = itemClass.color,
        )
        Text(
            text = itemClass.plural,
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
 * ¿Cómo se dice cuántos elementos hay en la bóveda? Como lo escribe esta función: «1 elemento» o
 * «N elementos».
 *
 * # Parámetros
 *
 * - [count]: cuántos elementos hay.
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
 * cuentas de prueba de los tres tipos de sitio: web, app e IP.
 */
@Preview(heightDp = 640)
@Composable
private fun ItemListPreview() {
    val items = listOf(
        previewAccount(
            name = "Correo personal",
            site = Site.Web(address = "correo.ejemplo"),
            username = "usuario@correo.ejemplo",
        ),
        previewAccount(
            name = "Banco",
            site = Site.Web(address = "mibanco.ejemplo"),
            username = "",
        ),
        previewAccount(
            name = "Mensajería",
            site = Site.App(platform = Platform.ANDROID, id = "com.mensajes.ejemplo"),
            username = "",
        ),
        previewAccount(
            name = "Router de casa",
            site = Site.Web(address = "192.168.1.1"),
            username = "admin",
        ),
    )
    PassClockTheme {
        // El fondo de la app: sin él, la vista previa sale sobre blanco.
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ItemList(items = items, onOpenItem = {}, onCreate = {})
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
private fun ItemListEmptyPreview() {
    PassClockTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ItemList(items = emptyList(), onOpenItem = {}, onCreate = {})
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
 * - [site]: su sitio.
 * - [username]: su usuario; vacío si no tiene.
 *
 * # Return
 *
 * La cuenta, con la forma en que la manda el puente en la lista.
 */
private fun previewAccount(name: String, site: Site, username: String) = ListItemDto(
    id = name.hashCode().toString(),
    name = name,
    itemType = ListItemTypeDto.Account(ListAccountDto(site = site, username = username)),
)
