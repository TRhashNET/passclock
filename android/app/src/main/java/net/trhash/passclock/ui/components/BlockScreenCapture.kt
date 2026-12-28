package net.trhash.passclock.ui.components

import android.app.Activity
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * # Uso
 *
 * ¿Cuántos secretos se están viendo ahora mismo en la pantalla?
 *
 * Hace falta contarlos porque puede haber más de uno, como las dos contraseñas al crear la bóveda:
 * si se tapa una y la otra sigue a la vista, las capturas tienen que seguir bloqueadas.
 *
 * Solo la cambia [BlockScreenCapture], siempre desde el hilo principal.
 */
private var visibleSecrets: Int = 0

/**
 * # Uso
 *
 * ¿Cómo se evita que un secreto a la vista acabe en una captura de pantalla?
 *
 * Con esta función, que se llama desde el componente que enseña el secreto y solo mientras se ve.
 * Bloquea las capturas de acuerdo con los siguientes pasos:
 *
 * 1. En las vistas previas de Android Studio no hace nada, porque no hay ventana que proteger.
 * 2. Encuentra la ventana de la app.
 * 3. Cuenta el secreto y le dice a Android que esa ventana no puede salir en capturas.
 * 4. Cuando el secreto deja de verse, lo descuenta. Si era el último, vuelve a permitirlas.
 *
 * No dibuja nada. Todo componente nuevo que enseñe un secreto tiene que llamarla.
 *
 * Lo que no protege: una foto de la pantalla hecha con otro móvil.
 */
@Composable
fun BlockScreenCapture() {
    // 1. En las vistas previas de Android Studio no hay ventana que proteger.
    if (LocalInspectionMode.current) return

    // 2. Encontrar la ventana de la app.
    val window: Window = (LocalContext.current as Activity).window

    DisposableEffect(window) {
        // 3. Contar este secreto y bloquear las capturas.
        visibleSecrets += 1
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        onDispose {
            // 4. Descontarlo. Solo el último permite las capturas otra vez.
            visibleSecrets -= 1
            if (visibleSecrets == 0) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}