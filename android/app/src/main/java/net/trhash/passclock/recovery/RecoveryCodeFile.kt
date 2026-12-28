package net.trhash.passclock.recovery

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import uniffi.passclock_mobile.recoveryCodeFromFileText
import uniffi.passclock_mobile.recoveryCodeToFileText
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/**
 * # Uso
 *
 * ¿Con qué nombre llega el código de recuperación al otro aparato? Con `passclock.txt`.
 *
 * El nombre dice de qué app es, para que su dueño lo reconozca años después, pero no para qué
 * sirve, para no dar pistas a quien lo encuentre en un correo o en un chat ajeno.
 */
private const val RECOVERY_CODE_FILE_NAME = "passclock.txt"

/**
 * # Uso
 *
 * ¿En qué carpeta se deja la copia temporal del archivo mientras se comparte? En `recovery`, dentro
 * de la carpeta temporal de la app.
 *
 * Es una carpeta solo para esa copia, porque Android comparte carpetas y no archivos sueltos: así,
 * lo demás que haya en la carpeta temporal queda fuera. El mismo nombre está escrito en
 * `res/xml/recovery_code_paths.xml`, y los dos tienen que coincidir.
 */
private const val RECOVERY_CODE_FOLDER_NAME = "recovery"

/**
 * # Uso
 *
 * ¿Cómo sabe Android que una dirección `content://` tiene que pedírsela a PassClock? Por este
 * nombre, que es con el que empiezan todas las suyas.
 *
 * El mismo nombre está escrito en `android:authorities`, en el manifiesto, y los dos tienen que
 * coincidir.
 */
private const val FILE_PROVIDER_AUTHORITY = "net.trhash.passclock.files"

/**
 * # Uso
 *
 * ¿Cuánto se lee, como mucho, del archivo que elige la persona? 1024 caracteres.
 *
 * El nuestro mide 122, pero el límite es más alto a propósito: algunos programas alargan los saltos
 * de línea al guardarlo, y la persona puede haber añadido una nota al final. Solo está para no
 * cargar entero en la memoria un archivo enorme elegido por error, como un vídeo.
 */
private const val MAX_FILE_CHARACTERS = 1024

/**
 * # Uso
 *
 * ¿Cómo saca la persona su código de recuperación del móvil?
 *
 * Lo comparte como un archivo de texto con la app que ella elija, de acuerdo con los siguientes
 * pasos:
 *
 * 1. Se convierte el código en el texto del archivo.
 * 2. Se crea la carpeta de la copia temporal, dentro de la carpeta privada de la app.
 * 3. Se escribe ahí la copia. Si había otra, la sustituye.
 * 4. Se convierte la ruta de la copia en una dirección que otra app pueda abrir.
 * 5. Se prepara el envío con esa dirección y con permiso para leer la copia, pero no para cambiarla.
 * 6. Se abre la ventana de compartir de Android, donde la persona elige la app.
 *
 * Android no dice si el envío terminó bien, así que la función tampoco. Que el código quedó guardado
 * se comprueba después, al pedir sus 8 últimos caracteres.
 *
 * # Parámetros
 *
 * - [recoveryCode]: el código de recuperación que se está enseñando en la pantalla, en claro.
 * - [context]: el contexto de la pantalla. Conoce la carpeta privada de la app y abre la ventana de
 *   compartir.
 *
 * # Errores
 *
 * - `MobileException.EmptySecretException` si el código está vacío o solo tiene espacios.
 * - `MobileException.InvalidRecoveryCodeException` si el código está incompleto o mal escrito.
 * - `IOException` si no se puede escribir la copia, por ejemplo porque el móvil no tiene espacio.
 */
fun shareRecoveryCode(recoveryCode: String, context: Context) {
    // 1. Convertir el código en el texto del archivo.
    val fileText: String = recoveryCodeToFileText(recoveryCode)

    // 2. Crear la carpeta de la copia temporal, dentro de la carpeta privada de la app
    val folder: File = File(context.cacheDir, RECOVERY_CODE_FOLDER_NAME)
    folder.mkdirs()

    // 3. Escribir la copia.
    val file: File = File(folder, RECOVERY_CODE_FILE_NAME)
    file.writeText(fileText)

    // 4. Convertir la ruta del archivo en una dirección que otra app pueda abrir.
    //
    //    Ruta: `/data/user/0/net.trhash.passclock/cache/recovery/passclock.txt`
    //    Dirección: `content://net.trhash.passclock.files/shared/passclock.txt`
    //
    //    La ruta no le sirve a Gmail, porque no puede entrar en la carpeta privada de PassClock.
    //    Con la dirección, Gmail le pide el archivo a PassClock, y se lo entrega
    //    RecoveryCodeFileProvider.
    val uri: Uri = FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file)

    // 5. Preparar el envío del archivo
    val sendIntent: Intent = Intent(Intent.ACTION_SEND)
    sendIntent.type = "text/plain"
    sendIntent.putExtra(Intent.EXTRA_STREAM, uri)
    sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    // 6. Abrir la ventana de compartir desde donde la persona elige la app
    val chooser: Intent = Intent.createChooser(sendIntent, null)
    context.startActivity(chooser)
}

/**
 * # Uso
 *
 * ¿Cómo se evita que el código de recuperación se quede en el móvil después de compartirlo?
 *
 * Se borra la copia temporal que dejó [shareRecoveryCode], de acuerdo con los siguientes pasos:
 *
 * 1. Se encuentra la carpeta de la copia.
 * 2. Se borra con lo que tenga dentro.
 *
 * Se llama en dos momentos: cuando la persona confirma que guardó el código, y cada vez que se abre
 * la app, por si se cerró antes de confirmarlo.
 *
 * Si la carpeta no existe, no hace nada. Si no consigue borrarla tampoco avisa, porque se vuelve a
 * intentar la próxima vez que se abra la app.
 *
 * # Parámetros
 *
 * - [context]: el contexto de la app, que es quien conoce su carpeta privada.
 */
fun deleteRecoveryCodeCopy(context: Context) {
    // 1. Encontrar la carpeta de la copia temporal
    val folder: File = File(context.cacheDir, RECOVERY_CODE_FOLDER_NAME)

    // 2. Borrarla con lo que tenga dentro
    folder.deleteRecursively()
}

/**
 * # Uso
 *
 * ¿Cómo recupera PassClock el código del archivo que elige la persona?
 *
 * Es el camino contrario al de [shareRecoveryCode], de acuerdo con los siguientes pasos:
 *
 * 1. Se abre el archivo con la dirección que dio Android cuando la persona lo eligió.
 * 2. Se lee su texto, hasta un tamaño máximo, y se cierra.
 * 3. Se saca el código del texto, y se comprueba que el archivo es de PassClock y está completo.
 *
 * El nombre del archivo no se mira, porque la persona o su correo pueden haberlo cambiado. Tampoco
 * se sabe aquí si el código es el de esta bóveda: eso se descubre al intentar abrirla con él.
 *
 * Puede tardar si el archivo está en la nube, así que no se llama desde el hilo principal.
 *
 * # Parámetros
 *
 * - [uri]: la dirección del archivo que eligió la persona.
 * - [context]: el contexto de la app, que es quien puede abrir esa dirección.
 *
 * # Errores
 *
 * - `IOException` si el archivo no se puede abrir o leer. Incluye `FileNotFoundException`.
 * - `MobileException.InvalidRecoveryFileException` si no es un archivo de recuperación.
 * - `MobileException.IncompatibleRecoveryFileException` si esta app no conoce la versión del archivo.
 * - `MobileException.EmptySecretException` si debajo de la primera línea no hay ningún código.
 * - `MobileException.InvalidRecoveryCodeException` si el código está incompleto o mal escrito.
 *
 * # Return
 *
 * El código de recuperación, en claro.
 */
fun readRecoveryCode(uri: Uri, context: Context): String {
    // 1. Abrir el archivo que eligió la persona
    val stream: InputStream = context.contentResolver.openInputStream(uri)
        ?: throw FileNotFoundException()

    // 2. Leer su texto, hasta el tamaño máximo. Al terminar, `use` cierra el archivo
    val fileText: StringBuilder = StringBuilder()
    stream.bufferedReader().use {
        reader -> while (fileText.length < MAX_FILE_CHARACTERS) {
            val character: Int = reader.read()
            if (character == -1) break
            fileText.append(character.toChar())
        }
    }

    // 3. Sacar el código del texto y se verifica que el archivo es de PassCLock y está completo.
    return recoveryCodeFromFileText(fileText.toString())

}