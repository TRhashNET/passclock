package net.trhash.passclock.ui.vault

import uniffi.passclock_mobile.Platform
import uniffi.passclock_mobile.Site

/**
 * # Uso
 *
 * ¿Cómo se escribe en pantalla el sitio de una cuenta? Como lo arma esta función. Una web, por su
 * dirección («correo.ejemplo»); una app, por su plataforma y su identificador («App de Android ·
 * com.mensajes.ejemplo»).
 *
 * Lo usan la lista y el detalle de una cuenta, para que el sitio se lea igual en las dos.
 *
 * # Parámetros
 *
 * - [site]: el sitio, tal como lo manda el puente.
 *
 * # Return
 *
 * El texto del sitio.
 */
fun siteText(site: Site): String =
    // Sin `else` a propósito: si el puente añade otra clase de sitio, la app no compila hasta que
    // tenga aquí su texto.
    when (site) {
        is Site.Web -> site.address
        is Site.App -> "${platformName(site.platform)} · ${site.id}"
    }

/**
 * # Uso
 *
 * ¿Con qué nombre se presenta cada plataforma de apps? Con el que devuelve esta función: «App de
 * Android» o «App de iOS».
 *
 * # Parámetros
 *
 * - [platform]: la plataforma de la app.
 *
 * # Return
 *
 * El nombre de la plataforma, listo para ir delante del identificador de la app.
 */
private fun platformName(platform: Platform): String =
    // Sin `else`: si llega una plataforma nueva, la app no compila hasta que tenga aquí su nombre.
    when (platform) {
        Platform.ANDROID -> "App de Android"
        Platform.IOS -> "App de iOS"
    }
