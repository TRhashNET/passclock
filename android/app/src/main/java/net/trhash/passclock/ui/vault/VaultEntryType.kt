package net.trhash.passclock.ui.vault

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import net.trhash.passclock.R
import net.trhash.passclock.ui.theme.Blue400
import uniffi.passclock_mobile.GetVaultEntryTypeDto
import uniffi.passclock_mobile.ListVaultEntryTypeDto

/**
 * # Uso
 *
 * ¿Qué tipos de entrada puede guardar la bóveda, y cómo se muestra cada uno? Los de este enum,
 * cada uno con su nombre, su descripción, su icono y su color. Hoy solo existe la cuenta.
 *
 * Lo que llega del puente trae los datos de una entrada, pero no cómo se muestra; esto lo pone la
 * app. El orden de aquí es el de los chips, el de las secciones de la lista y el de «¿Qué quieres
 * guardar?». Añadir un tipo (la tarjeta, por ejemplo) es añadir aquí un valor.
 *
 * El color sale de la paleta y no de un papel del tema: Material no tiene papeles para los tipos.
 *
 * # Parámetros
 *
 * - [singular]: su nombre para una sola entrada («Cuenta»).
 * - [plural]: su nombre para varios («Cuentas»), el de los chips y las secciones de la lista.
 * - [description]: la línea gris que dice qué guarda, en «¿Qué quieres guardar?».
 * - [icon]: su icono, uno de los de `res/drawable`.
 * - [color]: su color, para reconocerlo de un vistazo.
 */
enum class VaultEntryType(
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
        icon = R.drawable.icon_account,
        color = Blue400,
    ),
}

/**
 * # Uso
 *
 * ¿De qué tipo es una entrada de la lista? Esta función lo responde: recibe lo que el puente manda
 * de una fila de la lista y devuelve su valor de [VaultEntryType]. La lista la usa para agrupar las
 * entradas por tipo y pintar cada sección con su nombre, su icono y su color.
 *
 * # Parámetros
 *
 * - [entryType]: el tipo de la entrada, tal como lo manda el puente en la lista.
 *
 * # Return
 *
 * El tipo de la entrada, con lo que hace falta para mostrarlo.
 */
fun listEntryType(entryType: ListVaultEntryTypeDto): VaultEntryType =
    // Sin `else` a propósito: si el puente añade un tipo nuevo, la app no compila hasta que ese
    // tipo tenga su valor en VaultEntryType.
    when (entryType) {
        is ListVaultEntryTypeDto.Account -> VaultEntryType.ACCOUNT
    }

/**
 * # Uso
 *
 * ¿De qué tipo es la entrada abierta en el detalle? Esta función lo responde, igual que
 * [listEntryType] pero con lo que manda el puente al abrir una entrada. El detalle la usa para
 * poner en la cabecera el icono y el nombre del tipo.
 *
 * # Parámetros
 *
 * - [entryType]: el tipo de la entrada, tal como lo manda el puente al abrirla.
 *
 * # Return
 *
 * El tipo de la entrada, con lo que hace falta para mostrarlo.
 */
fun detailEntryType(entryType: GetVaultEntryTypeDto): VaultEntryType =
    // Sin `else`, por lo mismo que en listEntryType.
    when (entryType) {
        is GetVaultEntryTypeDto.Account -> VaultEntryType.ACCOUNT
    }

/**
 * # Uso
 *
 * ¿Qué línea gris va debajo del nombre de una entrada en la lista? La que arma esta función. De
 * una cuenta, su servicio y, si tiene, su usuario: «correo.ejemplo · usuario@correo.ejemplo».
 *
 * # Parámetros
 *
 * - [entryType]: el tipo de la entrada, con sus datos, tal como lo manda el puente en la lista.
 *
 * # Return
 *
 * El texto de la línea gris.
 */
fun listEntrySummary(entryType: ListVaultEntryTypeDto): String =
    when (entryType) {
        is ListVaultEntryTypeDto.Account -> {
            // `v1` es la cuenta que va dentro de la variante: UniFFI llama así al dato sin nombre.
            val account = entryType.v1
            val service = serviceText(account.service)
            // Una cuenta puede no tener usuario (la de un router, por ejemplo): entonces, solo el
            // servicio.
            if (account.username.isBlank()) service else "$service · ${account.username}"
        }
    }
