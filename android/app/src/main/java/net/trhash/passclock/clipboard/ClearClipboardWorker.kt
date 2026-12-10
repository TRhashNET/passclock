package net.trhash.passclock.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.work.Worker
import androidx.work.WorkerParameters

/**
 * Tarea de WorkManager que vacía el portapapeles. Se programa al copiar una contraseña, para que
 * se ejecute un minuto después.
 *
 * No recibe la contraseña ni la guarda: vacía el portapapeles, tenga lo que tenga. Android no deja
 * leer el portapapeles a una app en segundo plano, así que no puede comprobar antes si la
 * contraseña sigue ahí.
 */
class ClearClipboardWorker(
    context: Context,
    params: WorkerParameters,
) : Worker(context, params) {

    override fun doWork(): Result {
        // Todo teléfono Android tiene portapapeles: si el sistema no lo da, algo está muy roto.
        val clipboard = checkNotNull(applicationContext.getSystemService(ClipboardManager::class.java)) {
            "El sistema no tiene servicio de portapapeles"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // Android 9 o más: hay una función que vacía el portapapeles.
            clipboard.clearPrimaryClip()
        } else {
            // Android 7 y 8 no la tienen: se pisa la contraseña con un texto vacío.
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }

        return Result.success()
    }
}