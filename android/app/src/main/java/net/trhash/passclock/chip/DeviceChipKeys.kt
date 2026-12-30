package net.trhash.passclock.chip

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import uniffi.passclock_mobile.DeviceChipException
import uniffi.passclock_mobile.DeviceChipKeyDto
import java.security.InvalidAlgorithmParameterException
import java.security.Key
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.ProviderException
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory



/*
*  --------------------
* | CONTRASEÑA MAESTRA |
*  --------------------
*/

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
 * 2. Se describe la llave con su nombre y su único uso permitido, que es calcular un HMAC. No exige
 *    la biometría.
 * 3. Se crea con [createKey].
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
    if (findKey(DeviceChipKeyDto.MASTER_PASSWORD) != null) {
        return
    }

    // 2. Describir la llave. Indicamos su nombre y su uso.
    val keyDescription: KeyGenParameterSpec = KeyGenParameterSpec.Builder(
        keyName(DeviceChipKeyDto.MASTER_PASSWORD),
        KeyProperties.PURPOSE_SIGN,
    ).build()

    // 3. Crear la llave.
    createKey(keyDescription)
}


/*
 *  ------------
 * | BIOMETRÍA |
 *  ------------
 */

/**
 * # Uso
 *
 * ¿Cómo se crea la llave que solo se puede usar después de poner la huella o la cara?
 *
 * Se crea de acuerdo con los siguientes pasos:
 *
 * 1. Se borra la llave anterior, si la hay. No se conserva, porque pudo quedar inutilizada, y el
 *    candado que dependía de ella ya no existe.
 * 2. Se describe la llave con su nombre, su único uso permitido, que es calcular un HMAC, y dos reglas:
 *    exige la biometría fuerte en cada uso, sin que valga el PIN del móvil, y deja de servir para
 *    siempre si se registra otra huella u otra cara, o si se borran todas.
 * 3. Se crea con [createKey].
 *
 * Se llama al activar la biometría, cuando la bóveda todavía no tiene ese candado. Llamarla con la
 * biometría ya activada dejaría el candado sin su llave, y habría que activarla otra vez.
 *
 * Crear la llave no pide la huella. La pide Android después, cuando se va a usar.
 *
 * Las dos reglas están en
 * [KeyGenParameterSpec.Builder](https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder),
 * en los apartados «setUserAuthenticationParameters» y «setInvalidatedByBiometricEnrollment».
 *
 * # Errores
 *
 * - [DeviceChipException.DeviceFailed] si Android no pudo borrar la llave anterior o crear la nueva, o
 *   si ya no hay ninguna huella ni cara registrada en el móvil.
 */
fun createBiometricKey() {
    // 1. Borrar la llave anterior, si la hay.
    deleteBiometricKey()

    // 2. Describir la llave. Exige la biometría en cada uso y deja de servir si se registra otra.
    val keyDescription: KeyGenParameterSpec = KeyGenParameterSpec.Builder(
        keyName(DeviceChipKeyDto.BIOMETRIC),
        KeyProperties.PURPOSE_SIGN,
    )
        .setUserAuthenticationRequired(true)
        .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        .setInvalidatedByBiometricEnrollment(true)
        .build()

    // 3. Crear la llave
    createKey(keyDescription)
}

/**
 * # Uso
 *
 * ¿Cómo se borra de Android la llave de la biometría?
 *
 * Se borra de acuerdo con los siguientes pasos:
 *
 * 1. Se abre el almacén de llaves de Android.
 * 2. Se borra la llave por su nombre. Si no existe, no pasa nada.
 *
 * Se usa en dos momentos: antes de crear una llave nueva, porque la anterior pudo quedar inutilizada,
 * y cuando la biometría se quita de la bóveda o no se terminó de activar.
 *
 * No recibe qué llave borrar, para que nadie borre por error la de la contraseña maestra, que dejaría
 * de abrir la bóveda.
 *
 * # Errores
 *
 * - [DeviceChipException.DeviceFailed] si Android no pudo borrar la llave esta vez. Se puede volver a
 *   intentar.
 */
fun deleteBiometricKey() {
    // 1. Abrir el almacén de llaves de Android.
    val keyStore: KeyStore = KeyStore.getInstance("AndroidKeyStore")
    keyStore.load(null)

    // 2. Borrar la llave. Si no existe, Android no hace nada.
    try {
        keyStore.deleteEntry(keyName(DeviceChipKeyDto.BIOMETRIC))
    } catch (exception: KeyStoreException) {
        // Android no pudo borrar la llave esta vez.
        throw DeviceChipException.DeviceFailed()
    }
}


/*
 *  ------------
 * | UTILIDADES |
 *  ------------
 */


/**
 * # Uso
 *
 * ¿Está guardada en Android esta llave?
 *
 * Se busca de acuerdo con los siguientes pasos:
 *
 * 1. Se abre el almacén de llaves de Android.
 * 2. Se busca la llave por su nombre, que lo da [keyName].
 *
 * Que la llave no exista y que Android falle al buscarla son respuestas distintas. Por eso no se usa
 * `containsAlias`, que en los dos casos contesta que no existe.
 *
 * # Parámetros
 *
 * - [deviceChipKey]: cuál de las llaves del móvil se busca.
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
fun findKey(deviceChipKey: DeviceChipKeyDto): Key? {
    // 1. Abrir el almacén de llaves de Android.
    val keyStore: KeyStore = KeyStore.getInstance("AndroidKeyStore")
    keyStore.load(null)

    // 2. Buscar la llave por su nombre. Si no existe, se devuelve null.
    try {
        return keyStore.getKey(keyName(deviceChipKey), null)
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
 * 1. Se busca la llave con [findKey].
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
 * - [deviceChipKey]: por cuál de las llaves del móvil se pregunta.
 *
 * # Errores
 *
 * - [DeviceChipException.KeyLost] si la llave no existe.
 * - [DeviceChipException.DeviceFailed] si Android no pudo leer la llave esta vez. Se puede volver a
 *   intentar.
 *
 * # Return
 *
 * `true` si la protege el hardware seguro; `false` si no, o si Android no lo sabe con seguridad.
 */
fun isSecureHardware(deviceChipKey: DeviceChipKeyDto): Boolean {
    // 1. Buscar la llave
    val key: Key = findKey(deviceChipKey) ?: throw DeviceChipException.KeyLost()

    // 2. Pedirle a Android la ficha de la llave que indica como está guardada sin dar los bytes.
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

/**
 * # Uso
 *
 * ¿Cómo se crea en Android una llave que ya está descrita?
 *
 * Se crea de acuerdo con los siguientes pasos:
 *
 * 1. Se pide un creador de llaves HMAC-SHA256 que las guarde en el almacén de Android.
 * 2. Se le entrega la descripción, que Android revisa en ese momento, y se crea la llave.
 *
 * Es la parte que comparten todas las llaves de la app. Lo que distingue a cada una está en su
 * descripción, que prepara la función que llama a esta.
 *
 * # Parámetros
 *
 * - [keyDescription]: cómo se llama la llave, para qué sirve y qué exige para usarla.
 *
 * # Errores
 *
 * - [DeviceChipException.DeviceFailed] si Android no consigue crearla, o si la descripción pide la
 *   biometría y no hay ninguna registrada. Se puede volver a intentar.
 */
private fun createKey(keyDescription: KeyGenParameterSpec) {
    // 1. Pedir un creador de llaves HMAC-SHA256 que las guarde en el almacén de Android.
    val keyGenerator: KeyGenerator = KeyGenerator.getInstance(
        KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
        "AndroidKeyStore"
    )

    // 2. Crear la llave. Android la guarda y la app no ve sus bytes.
    try {
        keyGenerator.init(keyDescription)
        keyGenerator.generateKey()
    } catch (exception: InvalidAlgorithmParameterException) {
        // Android no acepta la descripción: pide biometría y no hay ninguna registrada.
        throw DeviceChipException.DeviceFailed()
    } catch (exception: ProviderException) {
        // Android no pudo crear la llave.
        throw DeviceChipException.DeviceFailed()
    }
}

/**
 * # Uso
 *
 * ¿Con qué nombre guarda Android cada llave?
 *
 * La app nunca ve las llaves: solo conoce su nombre, y con él las crea, las busca y las borra. Este es
 * el único sitio donde están escritos; el resto de la app pide las llaves con [DeviceChipKeyDto].
 *
 * Los nombres no cambian nunca. Si cambiaran, la app buscaría una llave que no existe y las bóvedas ya
 * guardadas dejarían de abrirse con ella.
 *
 * # Parámetros
 *
 * - [deviceChipKey]: la llave de la que se quiere saber el nombre.
 *
 * # Return
 *
 * El nombre de la llave en el almacén de Android.
 */
private fun keyName(deviceChipKey: DeviceChipKeyDto): String {
    return when (deviceChipKey) {
        DeviceChipKeyDto.MASTER_PASSWORD -> "master_password"
        DeviceChipKeyDto.BIOMETRIC -> "biometric"
    }
}