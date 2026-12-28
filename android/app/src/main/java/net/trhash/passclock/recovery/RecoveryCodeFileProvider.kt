package net.trhash.passclock.recovery

import androidx.core.content.FileProvider

/**
 * # Uso
 *
 * ¿Cómo lee otra app la copia temporal de `passclock.txt`, si está en la carpeta privada de
 * PassClock?
 *
 * Se la entrega esta clase, de acuerdo con los siguientes pasos:
 *
 * 1. La otra app recibe una dirección que empieza por `content://`, y pide leerla.
 * 2. Android comprueba que tiene permiso para esa dirección, que es temporal y solo de lectura.
 * 3. La clase busca el archivo dentro de la única carpeta que se puede compartir, la que dice
 *    `res/xml/recovery_code_paths.xml`, y se lo deja leer.
 *
 * No lleva código propio porque todo el trabajo lo hace [FileProvider]. Existe porque su
 * documentación desaconseja declararlo directamente en el manifiesto: en algunos móviles hace que
 * la app se cierre.
 */
class RecoveryCodeFileProvider : FileProvider()
