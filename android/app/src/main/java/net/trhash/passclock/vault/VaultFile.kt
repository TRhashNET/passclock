package net.trhash.passclock.vault

import android.content.Context
import java.io.File

/**
 * # Uso
 *
 * ¿Cómo se llama el archivo de la bóveda? `vault.trhn`.
 *
 * El nombre no cambia nunca: las bóvedas ya guardadas se buscan por él, y cambiarlo obligaría a la
 * app a buscar también el nombre viejo para no perderlas.
 */
private const val VAULT_FILE_NAME = "vault.trhn"

/**
 * # Uso
 *
 * ¿Dónde está el archivo de la bóveda?
 *
 * La ruta se calcula de acuerdo con los siguientes pasos:
 *
 * 1. Se pide a Android la carpeta privada de la app que queda fuera de la copia automática a la
 *    nube. Si alguna vez se hace una copia de la bóveda, la hace la persona sabiéndolo.
 * 2. Se le añade el nombre del archivo de la bóveda.
 * 3. Se devuelve la ruta completa como texto, que es como la recibe el puente.
 *
 * La ruta se calcula cada vez y no se guarda en ningún sitio, porque Android puede mover la carpeta
 * si la app pasa a otro almacenamiento.
 *
 * # Parámetros
 *
 * - [context]: el contexto de la app, que es quien conoce su carpeta privada.
 *
 * # Return
 *
 * La ruta completa del archivo de la bóveda, exista o no todavía.
 */
fun vaultFilePath(context: Context): String {
    // 1. Directorio privado de la app (no hace parte de la copia automática de android)
    val folder: File = context.noBackupFilesDir

    // 2. EL archivo de la bóveda dentro del directorio
    val file: File = File(folder, VAULT_FILE_NAME)

    // 3. Se retorna la ruta completa
    return file.absolutePath
}

/**
 * # Uso
 *
 * ¿Ya hay una bóveda guardada en este móvil?
 *
 * La app lo pregunta al arrancar para elegir el modo de la pantalla de la contraseña maestra: si no
 * hay archivo, la persona crea su bóveda; si lo hay, la abre.
 *
 * # Parámetros
 *
 * - [context]: el contexto de la app, que es quien conoce su carpeta privada.
 *
 * # Return
 *
 * `true` si el archivo de la bóveda ya existe; `false` si todavía no se ha creado.
 */
fun vaultFileExists(context: Context): Boolean {
    // 1. La ruta sale de vaultFilePath, para que esté escrita en un solo sitio.
    val file: File = File(vaultFilePath(context))

    // 2. Preguntar al sistema de archivos si ya está ahí.
    return file.exists()
}