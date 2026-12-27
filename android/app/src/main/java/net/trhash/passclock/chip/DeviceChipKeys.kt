package net.trhash.passclock.chip

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import uniffi.passclock_mobile.DeviceChipException
import java.security.Key
import java.security.KeyStore
import java.security.ProviderException
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory

/**
 * # Uso
 *
 * ¿Con qué nombre se le pide a Android la llave de la contraseña maestra? Con `master_password`.
 *
 * La app nunca ve la llave: solo conoce este nombre, y con él la crea y la busca después.
 *
 * El nombre no cambia nunca. Si cambiara, la app buscaría una llave que no existe y la contraseña
 * maestra dejaría de abrir las bóvedas ya guardadas.
 */
const val MASTER_PASSWORD_KEY_NAME = "master_password"

/**
 * # Uso
 *
 * ¿Cómo se crea la llave que hace que la contraseña maestra solo abra la bóveda en este móvil?
 *
 * La llave son 32 bytes al azar. Los crea y los guarda Android, y la app no los ve nunca: solo puede
 * pedir por su nombre que se calcule con ellos.
 *
 * Se crea de acuerdo con los siguientes pasos:
 *
 * 1. Si la llave ya existe, se termina aquí y se usa la que hay. Crear otra con el mismo nombre
 *    podría sustituirla, y la contraseña maestra dejaría de abrir la bóveda que dependa de ella.
 * 2. Se pide un creador de llaves HMAC-SHA256 que las guarde en el almacén de Android.
 * 3. Se describe la llave con su nombre y su único uso permitido, que es calcular un HMAC. No exige
 *    la huella.
 * 4. Se crea.
 *
 * Se llama antes de crear el candado de la contraseña maestra, y nunca para abrir una bóveda que ya
 * existe: una llave nueva no abre un candado hecho con la anterior.
 *
 * No comprueba si la llave quedó en la zona segura del móvil. Eso lo contesta [isSecureHardware], con
 * la llave ya creada.
 *
 * El ejemplo oficial está en
 * [KeyGenParameterSpec](https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec),
 * en el apartado «Example: HMAC key for generating a MAC using SHA-256».
 *
 * # Errores
 *
 * - [DeviceChipException.DeviceFailed] si Android no consigue comprobar si la llave existe, o no
 *   consigue crearla. Se puede volver a intentar.
 */
fun createMasterPasswordKey() {
    // 1. Si la llave ya existe, no se vuelve a crear.
    if (findKey(MASTER_PASSWORD_KEY_NAME) != null) {
        return
    }

    // 2. Pedir un creador de llaves HMAC-SHA256 que las guarde en el almacén de Android.
    val keyGenerator: KeyGenerator = KeyGenerator.getInstance(
        KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
        "AndroidKeyStore",
    )

    // 3. Describir la llave. Indicamos su uso y su nombre
    val keyDescription: KeyGenParameterSpec = KeyGenParameterSpec.Builder(
        MASTER_PASSWORD_KEY_NAME,
        KeyProperties.PURPOSE_SIGN,
    ).build()

    // 4. Crear la llave. Android la guarda y la app no ve sus bytes
    keyGenerator.init(keyDescription)

    try {
        keyGenerator.generateKey()
    } catch (exception: ProviderException) {
        // Android no pudo crear la llave.
        throw DeviceChipException.DeviceFailed()
    }
}

/**
 * # Uso
 *
 * ¿Está guardada en Android la llave que se llama así?
 *
 * Se busca de acuerdo con los siguientes pasos:
 *
 * 1. Se abre el almacén de llaves de Android.
 * 2. Se busca la llave por su nombre.
 *
 * Que la llave no exista y que Android falle al buscarla son respuestas distintas. Por eso no se usa
 * `containsAlias`, que en los dos casos contesta que no existe.
 *
 * # Parámetros
 *
 * - [keyName]: el nombre con el que se creó la llave.
 *
 * # Errores
 *
 * - [DeviceChipException.DeviceFailed] si Android no pudo leer la llave esta vez. Se puede volver a
 *   intentar.
 *
 * # Return
 *
 * Un objeto que representa la llave, sin sus bytes, o `null` si no existe.
 */
fun findKey(keyName: String): Key? {
    // 1. Abrir el almacén de llaves de Android.
    val keyStore: KeyStore = KeyStore.getInstance("AndroidKeyStore")
    keyStore.load(null)

    // 2. Buscar la llave por su nombre. Si no existe, se devuelve null.
    try {
        return keyStore.getKey(keyName, null)
    } catch (exception: UnrecoverableKeyException) {
        // La llave puede seguir ahí, pero Android no pudo leerla esta vez.
        throw DeviceChipException.DeviceFailed()
    }
}

/**
 * # Uso
 *
 * ¿La llave está protegida por el hardware seguro del móvil, o solo por Android?
 *
 * PassClock no funciona en un móvil sin zona segura, porque quien consiguiera ser administrador
 * podría sacar la llave. Android no lo impide al instalar la app, así que se le pregunta por una
 * llave ya creada, de acuerdo con los siguientes pasos:
 *
 * 1. Se busca la llave por su nombre.
 * 2. Se le pide a Android su ficha, que dice cómo está guardada, pero no trae sus bytes.
 * 3. Se mira el nivel de seguridad. Solo valen dos: la zona segura del procesador y el chip de
 *    seguridad aparte. Con ellos, la llave solo está descifrada dentro del hardware seguro. Cualquier
 *    otra respuesta cuenta como un no.
 *
 * La garantía de esos dos niveles y el ejemplo oficial están en
 * [KeyInfo](https://developer.android.com/reference/android/security/keystore/KeyInfo).
 *
 * # Parámetros
 *
 * - [keyName]: el nombre con el que se creó la llave.
 *
 * # Errores
 *
 * - [DeviceChipException.KeyLost] si no hay ninguna llave con ese nombre.
 * - [DeviceChipException.DeviceFailed] si Android no pudo leer la llave esta vez. Se puede volver a
 *   intentar.
 *
 * # Return
 *
 * `true` si la protege el hardware seguro; `false` si no, o si Android no lo sabe con seguridad.
 */
fun isSecureHardware(keyName: String): Boolean {
    // 1. Buscar la llave
    val key: Key = findKey(keyName) ?: throw DeviceChipException.KeyLost()

    // 2. Pedirle a Android la ficha de la llave que indica como esta guardada sin dar los bytes.
    val factory: SecretKeyFactory = SecretKeyFactory.getInstance(
        key.algorithm, "AndroidKeyStore"
    )
    val keyInfo: KeyInfo = factory.getKeySpec(key as SecretKey, KeyInfo::class.java) as KeyInfo

    // 3. Resolver si es seguro el hardware según lo que respondan las propiedades de la llave
    return when (keyInfo.securityLevel) {
        KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> true
        KeyProperties.SECURITY_LEVEL_STRONGBOX -> true
        else -> false
    }
}