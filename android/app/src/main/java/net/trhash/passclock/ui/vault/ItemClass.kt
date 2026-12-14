package net.trhash.passclock.ui.vault

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.Blue400
import uniffi.passclock_mobile.GetItemTypeDto
import uniffi.passclock_mobile.ListItemTypeDto

/**
 * # Uso
 *
 * ¿Qué clases de elemento puede guardar la bóveda, y cómo se muestra cada una? Las de este enum,
 * cada una con su nombre, su descripción, su icono y su color. Hoy solo existe la cuenta.
 *
 * Lo que llega del puente trae los datos de un elemento, pero no cómo se muestra; esto lo pone la
 * app. El orden de aquí es el de los chips, el de las secciones de la lista y el de «¿Qué quieres
 * guardar?». Añadir una clase (la tarjeta, por ejemplo) es añadir aquí una entrada.
 *
 * El color sale de la paleta y no de un papel del tema: Material no tiene papeles para las clases.
 *
 * # Parámetros
 *
 * - [singular]: su nombre para un solo elemento («Cuenta»).
 * - [plural]: su nombre para varios («Cuentas»), el de los chips y las secciones de la lista.
 * - [description]: la línea gris que dice qué guarda, en «¿Qué quieres guardar?».
 * - [icon]: su icono, uno de los de `res/drawable`.
 * - [color]: su color, para reconocerla de un vistazo.
 */
enum class ItemClass(
    val singular: String,
    val plural: String,
    val description: String,
    @DrawableRes val icon: Int,
    val color: Color,
) {
    ACCOUNT(
        singular = "Cuenta",
        plural = "Cuentas",
        description = "Usuario y contraseña de una web, una app o una IP",
        icon = R.drawable.ic_account,
        color = Blue400,
    ),
}

/**
 * # Uso
 *
 * ¿De qué clase es un elemento de la lista? Esta función lo responde: recibe lo que el puente manda
 * de una fila de la lista y devuelve su entrada de [ItemClass]. La lista la usa para agrupar los
 * elementos por clase y pintar cada sección con su nombre, su icono y su color.
 *
 * # Parámetros
 *
 * - [itemType]: la clase del elemento, tal como la manda el puente en la lista.
 *
 * # Return
 *
 * La clase del elemento, con lo que hace falta para mostrarla.
 */
fun listItemClass(itemType: ListItemTypeDto): ItemClass =
    // Sin `else` a propósito: si el puente añade una clase nueva, la app no compila hasta que esa
    // clase tenga su entrada en ItemClass.
    when (itemType) {
        is ListItemTypeDto.Account -> ItemClass.ACCOUNT
    }

/**
 * # Uso
 *
 * ¿De qué clase es el elemento abierto en el detalle? Esta función lo responde, igual que
 * [listItemClass] pero con lo que manda el puente al abrir un elemento. El detalle la usa para
 * poner en la cabecera el icono y el nombre de la clase.
 *
 * # Parámetros
 *
 * - [itemType]: la clase del elemento, tal como la manda el puente al abrirlo.
 *
 * # Return
 *
 * La clase del elemento, con lo que hace falta para mostrarla.
 */
fun detailItemClass(itemType: GetItemTypeDto): ItemClass =
    // Sin `else`, por lo mismo que en listItemClass.
    when (itemType) {
        is GetItemTypeDto.Account -> ItemClass.ACCOUNT
    }

/**
 * # Uso
 *
 * ¿Qué línea gris va debajo del nombre de un elemento en la lista? La que arma esta función. De una
 * cuenta, su sitio y, si tiene, su usuario: «correo.ejemplo · usuario@correo.ejemplo».
 *
 * # Parámetros
 *
 * - [itemType]: la clase del elemento, con sus datos, tal como la manda el puente en la lista.
 *
 * # Return
 *
 * El texto de la línea gris.
 */
fun listItemSummary(itemType: ListItemTypeDto): String =
    when (itemType) {
        is ListItemTypeDto.Account -> {
            // `v1` es la cuenta que va dentro de la variante: UniFFI llama así al dato sin nombre.
            val account = itemType.v1
            val site = siteText(account.site)
            // Una cuenta puede no tener usuario (la de un router, por ejemplo): entonces, solo el
            // sitio.
            if (account.username.isBlank()) site else "$site · ${account.username}"
        }
    }
