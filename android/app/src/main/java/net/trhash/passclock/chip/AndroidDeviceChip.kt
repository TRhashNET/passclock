package net.trhash.passclock.chip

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
 */
class AndroidDeviceChip: MobileDeviceChip {
    /**
     * # Uso
     *
     * ¿Cómo se calcula la llave de un candado que solo se abre en este móvil?
     *
     * Se calcula de acuerdo con los siguientes pasos:
     *
     * 1. Se elige el nombre de la llave de Android que pide el núcleo.
     * 2. Se busca la llave por ese nombre. Lo que se obtiene la representa, pero no trae sus bytes. Si
     *    no está, se avisa: reintentar no sirve.
     * 3. Se le pide a Android el HMAC-SHA256 de los bytes recibidos, calculado con esa llave.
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
     *   vez. Se puede volver a intentar.
     *
     * # Return
     *
     * Los 32 bytes del resultado, siempre los mismos para los mismos [bytes]. También son un secreto:
     * con ellos y el archivo de la bóveda se abre el candado.
     */
    override fun deriveKey(bytes: ByteArray, deviceChipKey: DeviceChipKeyDto): ByteArray {

        // 1. Elegir el nombre de la llave que pide el núcleo.
        val keyName: String = when (deviceChipKey) {
            DeviceChipKeyDto.MASTER_PASSWORD -> MASTER_PASSWORD_KEY_NAME
            DeviceChipKeyDto.BIOMETRIC -> TODO(" Se escribe con la biometría")
        }

        // 2. Buscar la llave en el almacén de Android.
        val key: Key = findKey(keyName) ?: throw DeviceChipException.KeyLost()

        // 3. Pedir el cálculo que hace Android con la llave fuera de la app.
        try {
            val mac: Mac = Mac.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256)
            mac.init(key)
            return mac.doFinal(bytes)
        } catch (exception: InvalidKeyException) {
            throw DeviceChipException.DeviceFailed()
        } catch (exception: ProviderException) {
            throw DeviceChipException.DeviceFailed()
        }
    }
}