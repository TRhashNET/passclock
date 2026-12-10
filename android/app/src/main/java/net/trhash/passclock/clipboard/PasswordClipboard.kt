package net.trhash.passclock.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

// La marca de «contenido sensible» del portapapeles. Es el valor de la constante
// ClipDescription.EXTRA_IS_SENSITIVE, que solo existe desde Android 13: se escribe el texto
// directamente para poder usarla desde Android 7, el mínimo de la app. Las versiones anteriores
// a la 13 no la conocen y la ignoran sin error.
private const val EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"

// Nombre del recorte que se copia. Algunos sistemas lo muestran, pero no lleva la contraseña.
private const val CLIP_LABEL = "Contraseña"

// Cuánto tiempo se queda la contraseña en el portapapeles antes de borrarse.
private const val CLEAR_DELAY_SECONDS = 60L

// Nombre de la tarea de borrado. Con un nombre fijo, WorkManager sabe que es siempre la misma
// tarea, y al copiar otra vez puede cambiar la pendiente por una nueva.
private const val CLEAR_WORK_NAME = "clear-clipboard"

/**
 * Copia [password] al portapapeles del sistema, marcada como sensible, y la borra al minuto.
 *
 * La marca pide al sistema y al teclado que no la muestren en sus vistas previas. No la cifra:
 * cualquier app que pueda leer el portapapeles la sigue leyendo entera.
 */
fun copyPassword(context: Context, password: String) {
    // Todo teléfono Android tiene portapapeles: si el sistema no lo da, algo está muy roto.
    val clipboard = checkNotNull(context.getSystemService(ClipboardManager::class.java)) {
        "El sistema no tiene servicio de portapapeles"
    }

    val clip = ClipData.newPlainText(CLIP_LABEL, password)
    clip.description.extras = PersistableBundle().apply {
        putBoolean(EXTRA_IS_SENSITIVE, true)
    }

    // Se llama al método y no a la propiedad `primaryClip`: su getter puede devolver null y su
    // setter no lo acepta, así que en Kotlin la propiedad es de solo lectura. El aviso del IDE
    // que sugiere la propiedad es un falso positivo.
    clipboard.setPrimaryClip(clip)


    // Programa el borrado. Si ya había uno pendiente (se copió otra contraseña hace poco), lo
    // reemplaza: la cuenta empieza de nuevo desde la última copia, para no borrar la contraseña
    // nueva antes de tiempo.
    val clearRequest = OneTimeWorkRequestBuilder<ClearClipboardWorker>()
        .setInitialDelay(CLEAR_DELAY_SECONDS, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context)
        .enqueueUniqueWork(CLEAR_WORK_NAME, ExistingWorkPolicy.REPLACE, clearRequest)
}