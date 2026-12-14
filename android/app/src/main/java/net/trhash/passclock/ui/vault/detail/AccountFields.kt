package net.trhash.passclock.ui.vault.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import net.trhash.passclock.ui.theme.PassClockTheme
import net.trhash.passclock.ui.vault.components.DetailCard
import net.trhash.passclock.ui.vault.components.DetailCardDivider
import net.trhash.passclock.ui.vault.components.DetailField
import net.trhash.passclock.ui.vault.components.SecretDetailField
import net.trhash.passclock.ui.vault.siteText
import uniffi.passclock_mobile.ExposeAccountDto
import uniffi.passclock_mobile.GetAccountDto
import uniffi.passclock_mobile.Site

// Los campos propios de la cuenta en el detalle. Lo común a todas las clases (la cabecera, el botón
// «Mostrar», las notas) lo pone ItemDetailScreen: aquí solo va lo que tiene la cuenta y no las demás.

/**
 * # Uso
 *
 * ¿Qué datos de una cuenta se ven sin pulsar «Mostrar»? Su sitio y, si tiene, su usuario. Van en
 * la primera tarjeta del detalle.
 *
 * # Parámetros
 *
 * - [account]: la cuenta, tal como la manda el puente al abrirla.
 */
@Composable
fun AccountDataFields(account: GetAccountDto) {
    DetailField(label = "Servicio", value = siteText(account.site))
    // Una cuenta puede no tener usuario (la de un router, por ejemplo): entonces no sale su fila.
    if (account.username.isNotBlank()) {
        DetailCardDivider()
        DetailField(label = "Usuario", value = account.username)
    }
}

/**
 * # Uso
 *
 * ¿Qué secretos tiene una cuenta? Su contraseña, que va en la tarjeta de secretos, tapada mientras
 * no se pulse «Mostrar».
 *
 * # Parámetros
 *
 * - [secrets]: los secretos de la cuenta a la vista, o `null` mientras están tapados.
 */
@Composable
fun AccountSecretFields(secrets: ExposeAccountDto?) {
    SecretDetailField(label = "Contraseña", secret = secrets?.password)
}

/**
 * # Uso
 *
 * ¿Cómo se ven los datos de una cuenta? Esta vista previa los dibuja en Android Studio con una
 * cuenta de prueba.
 */
@Preview
@Composable
private fun AccountDataFieldsPreview() {
    PassClockTheme {
        DetailCard {
            AccountDataFields(
                account = GetAccountDto(
                    site = Site.Web(address = "correo.ejemplo"),
                    username = "usuario@correo.ejemplo",
                ),
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve la contraseña de una cuenta a la vista? Esta vista previa la dibuja en Android Studio
 * con una contraseña de prueba.
 */
@Preview
@Composable
private fun AccountSecretFieldsPreview() {
    PassClockTheme {
        DetailCard {
            AccountSecretFields(secrets = ExposeAccountDto(password = "Prueba#1234-Demo"))
        }
    }
}
