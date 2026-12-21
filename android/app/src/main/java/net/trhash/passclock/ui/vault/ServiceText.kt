package net.trhash.passclock.ui.vault

import uniffi.passclock_mobile.Platform
import uniffi.passclock_mobile.Service

/**
 * # Uso
 *
 * ¿Cómo se escribe en pantalla el servicio de una cuenta? Como lo arma esta función. Una web, por
 * su dirección («correo.ejemplo»); una app, por su plataforma y su identificador («App de
 * Android · com.mensajes.ejemplo»).
 *
 * Lo usan la lista y el detalle de una cuenta, para que el servicio se lea igual en las dos.
 *
 * # Parámetros
 *
 * - [service]: el servicio, tal como lo manda el puente.
 *
 * # Return
 *
 * El texto del servicio.
 */
fun serviceText(service: Service): String =
    // Sin `else` a propósito: si el puente añade otra forma de servicio, la app no compila hasta
    // que tenga aquí su texto.
    when (service) {
        is Service.Web -> service.address
        is Service.App -> "${platformName(service.platform)} · ${service.id}"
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
