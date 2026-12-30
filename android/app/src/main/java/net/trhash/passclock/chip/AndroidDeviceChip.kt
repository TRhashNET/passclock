package net.trhash.passclock.chip

import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import uniffi.passclock_mobile.DeviceChipException
import uniffi.passclock_mobile.DeviceChipKeyDto
import uniffi.passclock_mobile.MobileDeviceChip
import java.security.InvalidKeyException
import java.security.Key
import java.security.ProviderException
import javax.crypto.Mac

/**
 * # Uso
 *
 * ¿Cómo usa el núcleo las llaves que guarda Android?
 *
 * El núcleo está escrito en Rust y no sabe hablar con Android, así que pide el cálculo a través de la
 * interfaz [MobileDeviceChip]. Esta clase la cumple: la app crea un objeto y se lo entrega al puente
 * al crear la bóveda, al abrirla y al recuperar el acceso.
 *
 * Con la contraseña maestra basta con crear el objeto. Con la biometría hay que mostrar antes la
 * ventana que pide la huella o la cara, y entregarle aquí el cálculo que quedó desbloqueado. Ese
 * cálculo sirve una sola vez, así que cada uso de la biometría necesita un objeto nuevo.
 *
 * # Parámetros
 *
 * - [biometricMac]: el cálculo que la persona desbloqueó con su huella o su cara, o `null` si no se va
 *   a usar la biometría.
 */
class AndroidDeviceChip(private val biometricMac: Mac? = null): MobileDeviceChip {
    /**
     * # Uso
     *
     * ¿Cómo se calcula la llave de un candado que solo se abre en este móvil?
     *
     * Se calcula de acuerdo con los siguientes pasos:
     *
     * 1. Se prepara el cálculo con la llave que pide el núcleo. La de la contraseña maestra se prepara
     *    en ese momento, con [prepareMac]. La de la biometría ya llega preparada y desbloqueada, porque
     *    la persona puso antes la huella o la cara.
     * 2. Se le pide a Android que lo termine: el HMAC-SHA256 de los bytes recibidos, calculado con esa
     *    llave.
     *
     * La llama el puente, nunca la app por su cuenta. Mientras calcula no puede llamar a
     * `VaultBridge`, porque la bóveda está esperando este resultado y la app se quedaría bloqueada.
     *
     * # Parámetros
     *
     * - [bytes]: los 32 bytes que entrega el núcleo. Son un secreto: no se guardan ni se muestran.
     * - [deviceChipKey]: con cuál de las llaves guardadas en Android se calcula.
     *
     * # Errores
     *
     * - [DeviceChipException.KeyLost] si la llave ya no existe, por ejemplo al reinstalar la app.
     * - [DeviceChipException.DeviceFailed] si Android no pudo leer la llave o hacer el cálculo esta
     *   vez, o si se pide la biometría sin haber entregado [biometricMac]. Se puede volver a
     *   intentar.
     *
     * # Return
     *
     * Los 32 bytes del resultado, siempre los mismos para los mismos [bytes]. También son un secreto:
     * con ellos y el archivo de la bóveda se abre el candado.
     */
    override fun deriveKey(bytes: ByteArray, deviceChipKey: DeviceChipKeyDto): ByteArray {
        // 1. Preparar el cálculo con la llave que pide el núcleo.
        val mac: Mac = when (deviceChipKey) {
            DeviceChipKeyDto.MASTER_PASSWORD -> prepareMac(deviceChipKey)
            DeviceChipKeyDto.BIOMETRIC -> biometricMac ?: throw DeviceChipException.DeviceFailed()
        }

        // 2. Terminar el cálculo. Lo hace Android, con la llave fuera de la app.
        try {
            return mac.doFinal(bytes)
        } catch (exception: ProviderException) {
            // El almacén de Android falló esta vez.
            throw DeviceChipException.DeviceFailed()
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se deja listo un cálculo con una llave del móvil, sin terminarlo?
 *
 * Se prepara de acuerdo con los siguientes pasos:
 *
 * 1. Se busca la llave con [findKey]. Lo que se obtiene la representa, pero no trae sus bytes. Si no
 *    está, se avisa: reintentar no sirve.
 * 2. Se le entrega la llave a un cálculo HMAC-SHA256 nuevo. Aquí Android revisa si la llave todavía
 *    sirve, antes de pedirle nada a la persona.
 *
 * El cálculo se prepara aparte porque la llave de la biometría está bloqueada: entre prepararlo y
 * terminarlo, la persona tiene que poner la huella o la cara.
 *
 * Los casos en que Android inutiliza una llave están en
 * [KeyPermanentlyInvalidatedException](https://developer.android.com/reference/android/security/keystore/KeyPermanentlyInvalidatedException).
 *
 * # Parámetros
 *
 * - [deviceChipKey]: con cuál de las llaves del móvil se va a calcular.
 *
 * # Errores
 *
 * - [DeviceChipException.KeyLost] si la llave no existe, o si Android la inutilizó porque se registró
 *   otra huella u otra cara o porque se borraron todas. La biometría hay que activarla otra vez.
 * - [DeviceChipException.DeviceFailed] si Android no pudo leer o usar la llave esta vez. Se puede
 *   volver a intentar.
 *
 * # Return
 *
 * El cálculo preparado, que todavía no ha recibido ningún dato. Lo termina quien lo pide, con
 * `doFinal`.
 */
fun prepareMac(deviceChipKey: DeviceChipKeyDto): Mac {
    // 1. Buscar la llave en el almacén de Android.
    val key: Key = findKey(deviceChipKey) ?: throw DeviceChipException.KeyLost()

    // 2. Preparar el cálculo con esa llave, sin terminarlo
    try {
        val mac: Mac = Mac.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256)
        mac.init(key)
        return mac
    } catch (exception: KeyPermanentlyInvalidatedException) {
        // La llave quedó inutilizada: se registró otra huella u otra cara.
        throw DeviceChipException.KeyLost()
    } catch (exception: InvalidKeyException) {
        // Android no pudo usar la llave esta vez.
        throw DeviceChipException.DeviceFailed()
    } catch (exception: ProviderException){
        // El almacén de Android falló esta vez.
        throw DeviceChipException.DeviceFailed()
    }
}