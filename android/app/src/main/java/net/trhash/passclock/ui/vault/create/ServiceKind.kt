package net.trhash.passclock.ui.vault.create

import uniffi.passclock_mobile.Platform
import uniffi.passclock_mobile.Service

/**
 * # Uso
 *
 * ¿El servicio de una cuenta nueva es una web o una app? Lo elige la persona en el formulario con
 * este enum, porque el puente necesita saberlo para validarlo: validar no es adivinar, y
 * `com.mensajes.ejemplo` vale como las dos cosas.
 *
 * Cada opción lleva lo que el formulario muestra de ella.
 *
 * # Parámetros
 *
 * - [label]: su nombre en el selector «Web | App».
 * - [placeholder]: el ejemplo que sale en el campo vacío.
 * - [whereToFind]: la explicación de la ventana «¿Dónde lo encuentro?», para quien no sabe qué
 *   escribir en el campo.
 */
enum class ServiceKind(val label: String, val placeholder: String, val whereToFind: String) {
    /** Una web: un dominio, una dirección o una IP. */
    WEB(
        label = "Web",
        placeholder = "correo.ejemplo",
        whereToFind = "Abre la web en el navegador y copia entera la dirección de la barra de arriba.",
    ),

    /** Una app de Android, por el nombre de su paquete. */
    APP(
        label = "App",
        placeholder = "com.mensajes.ejemplo",
        whereToFind = "Busca la app en Google Play y comparte su enlace. Copia lo que va después " +
            "de «id=»; por ejemplo, com.mensajes.ejemplo.",
    ),
    ;

    /**
     * # Uso
     *
     * ¿Cómo se convierte lo que escribió la persona en el servicio que recibe el puente? Con
     * esta función, que lo envuelve según la opción elegida sin cambiarle nada: lo valida el núcleo
     * al guardar. Una app es siempre de Android, porque es la plataforma en la que corre esta app.
     *
     * # Parámetros
     *
     * - [text]: el texto del servicio, tal como lo escribió la persona.
     *
     * # Return
     *
     * El servicio, en la forma que recibe el puente.
     */
    fun toService(text: String): Service = when (this) {
        WEB -> Service.Web(address = text)
        APP -> Service.App(platform = Platform.ANDROID, id = text)
    }
}
