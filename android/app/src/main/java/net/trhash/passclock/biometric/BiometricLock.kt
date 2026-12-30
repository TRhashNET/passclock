package net.trhash.passclock.biometric

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.chip.createBiometricKey
import net.trhash.passclock.chip.deleteBiometricKey
import net.trhash.passclock.chip.prepareMac
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import uniffi.passclock_mobile.DeviceChipException
import uniffi.passclock_mobile.DeviceChipKeyDto
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto
import javax.crypto.Mac

/**
 * # Uso
 *
 * ¿Se pudo abrir la bóveda con la biometría?
 *
 * [openWithBiometrics] contesta con uno de estos casos. No es un enum porque dos de ellos llevan un
 * dato distinto cada vez: la bóveda abierta o el motivo por el que no se abrió.
 */
sealed interface BiometricOpening {
    /** Sí. [vault] es la bóveda abierta. */
    class Opened(val vault: VaultBridge) : BiometricOpening

    /** No, y no volverá a abrirse con la biometría hasta que la persona la active otra vez. */
    object KeyLost : BiometricOpening

    /** Esta vez no, pero la biometría sigue sirviendo. [answer] dice por qué. */
    class NotOpened(val answer: BiometricAnswer) : BiometricOpening

    /** No, porque ya no queda ninguna huella ni cara registrada en el móvil. */
    object NotEnrolled : BiometricOpening
}

/**
 * # Uso
 *
 * ¿Cómo se activa la biometría en una bóveda que ya está abierta?
 *
 * Se activa de acuerdo con los siguientes pasos:
 *
 * 1. Se crea la llave, se pide la huella o la cara y se crea el candado, con [addBiometricLock].
 * 2. Si algo no salió bien, se borra la llave, porque ningún candado la usa. La bóveda queda como
 *    estaba y se sigue abriendo con la contraseña maestra.
 *
 * Se llama solo cuando la bóveda no tiene el candado de la biometría. Con la biometría ya activada, la
 * llave nueva sustituiría a la que usa ese candado, y dejaría de abrirse.
 *
 * # Parámetros
 *
 * - [vault]: la bóveda abierta a la que se le añade el candado.
 * - [context]: la pantalla sobre la que se muestra la ventana de Android.
 *
 * # Return
 *
 * [BiometricAnswer.CONFIRMED] si la biometría quedó activada; si no, por qué no se activó.
 */
suspend fun activateBiometrics(vault: VaultBridge, context: Context): BiometricAnswer {
    // 1. Crear la llave, pedir la biometría y crear el candado.
    val answer: BiometricAnswer = addBiometricLock(vault, context)

    // 2. Si no se activó, borrar la llave, porque ningún candado la usa.
    if (answer != BiometricAnswer.CONFIRMED) {
        discardBiometricKey()
    }

    return answer
}

/**
 * # Uso
 *
 * ¿Cómo se abre la bóveda con la huella o la cara?
 *
 * Se abre de acuerdo con los siguientes pasos:
 *
 * 1. Se mira si queda alguna huella o cara registrada en el móvil. Si no queda ninguna, se termina
 *    aquí, porque no hay nada que pedir.
 * 2. Se prepara el cálculo con la llave de la biometría, todavía bloqueado. Aquí se sabe si la llave
 *    quedó inutilizada, antes de pedirle nada a la persona.
 * 3. Se muestra la ventana de Android. Si la persona no pone la huella o la cara, se termina aquí.
 * 4. El núcleo abre el candado con el cálculo ya desbloqueado, y con él la bóveda.
 *
 * Android inutiliza la llave para siempre cuando se registra otra huella y también cuando se borran
 * todas. Son dos casos distintos porque a la persona hay que decirle algo distinto: en el primero
 * puede activar la biometría otra vez enseguida; en el segundo, antes tiene que registrar una.
 *
 * Un candado que no se abre aunque la huella o la cara coincidan está roto, y reintentar no lo
 * arregla. Por eso se contesta lo mismo que con la llave inutilizada: hay que activar la biometría
 * otra vez.
 *
 * Lo que protege la bóveda es la llave del chip, no esta función: sin la huella o la cara, el chip se
 * niega a hacer el cálculo.
 *
 * # Parámetros
 *
 * - [path]: la ruta completa del archivo de la bóveda.
 * - [context]: la pantalla sobre la que se muestra la ventana de Android.
 *
 * # Return
 *
 * La bóveda abierta, o por qué no se abrió. Los casos están en [BiometricOpening].
 */
suspend fun openWithBiometrics(path: String, context: Context): BiometricOpening {
    // 1. Sin ninguna huella ni cara registrada, no hay nada que pedir.
    val status: BiometricStatus = withContext(Dispatchers.IO) { biometricStatus(context) }
    if (status == BiometricStatus.NOT_ENROLLED) {
        return BiometricOpening.NotEnrolled
    }

    // 2. Preparar el cálculo que la persona va a desbloquear.
    val mac: Mac = try {
        withContext(Dispatchers.IO) { prepareMac(DeviceChipKeyDto.BIOMETRIC) }
    } catch (exception: DeviceChipException.KeyLost) {
        // La llave no existe o quedó inutilizada: hay que activar la biometría otra vez.
        return BiometricOpening.KeyLost
    } catch (exception: DeviceChipException) {
        // Android no pudo usar la llave esta vez.
        return BiometricOpening.NotOpened(BiometricAnswer.FAILED)
    }

    // 3. Pedir la huella o la cara.
    val answer: BiometricAnswer = askForBiometrics(
        mac = mac,
        title = "Abre tu bóveda",
        subtitle = "Usa tu biometría.",
        cancelText = "Usar contraseña maestra",
        context = context,
    )

    // Si la persona no la confirmó, la bóveda sigue cerrada.
    if (answer != BiometricAnswer.CONFIRMED) {
        return BiometricOpening.NotOpened(answer)
    }

    // 4. Abrir la bóveda con el cálculo ya desbloqueado.
    val result: BridgeResult<VaultBridge> = callBridge {
        VaultBridge.open(
            VaultCredentialDto.Biometric,
            path,
            AndroidDeviceChip(mac)
        )
    }

    return when (result) {
        is BridgeResult.Success -> BiometricOpening.Opened(result.value)
        is BridgeResult.Failure -> {
            if (result.error is MobileException.InvalidCredentialException) {
                // El dedo estaba bien, pero el candado no se abre: hay que activarla otra vez.
                BiometricOpening.KeyLost
            } else {
                // Otro fallo, por ejemplo que no se pudo leer el archivo.
                BiometricOpening.NotOpened(BiometricAnswer.FAILED)
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se quita la biometría de una bóveda que está abierta?
 *
 * Se quita de acuerdo con los siguientes pasos:
 *
 * 1. El núcleo quita el candado de la biometría y guarda la bóveda. Los demás candados y las entradas
 *    siguen igual.
 * 2. Si el candado ya no está, se borra la llave de Android, con [discardBiometricKey].
 *
 * El orden importa. Si se borrara primero la llave y después fallara el candado, la bóveda se quedaría
 * con un candado que ya nadie puede abrir.
 *
 * Se usa cuando la persona quita la biometría en Ajustes, y cuando dejó de servir porque se registró
 * otra huella u otra cara, o porque se borraron todas: el candado viejo ya no lo puede abrir nadie, y
 * tiene que salir antes de crear otro.
 *
 * # Parámetros
 *
 * - [vault]: la bóveda abierta de la que se quita el candado.
 *
 * # Return
 *
 * [BridgeResult.Success] si el candado ya no está; si no, el error del puente, y la bóveda queda como
 * estaba.
 */
suspend fun removeBiometrics(vault: VaultBridge): BridgeResult<Unit> {
    // 1. Quitar el candado. El núcleo guarda la bóveda sin él.
    val result: BridgeResult<Unit> = callBridge {
        vault.removeVaultLock(VaultCredentialDto.Biometric)
    }

    // 2. Borrar la llave, solo si el candado ya no está.
    if (result is BridgeResult.Success) {
        discardBiometricKey()
    }

    return result
}

/**
 * # Uso
 *
 * ¿Cómo se le añade a la bóveda el candado que se abre con la huella o la cara?
 *
 * Se añade de acuerdo con los siguientes pasos:
 *
 * 1. Se crea la llave de la biometría en Android.
 * 2. Se prepara el cálculo con esa llave, todavía bloqueado.
 * 3. Se muestra la ventana de Android. Si la persona no pone la huella o la cara, se termina aquí.
 * 4. El núcleo crea el candado con el cálculo ya desbloqueado, y guarda la bóveda en el archivo.
 *
 * Si falla a medio camino, la llave se queda creada. La borra [activateBiometrics], que es la única
 * que llama a esta función.
 *
 * # Parámetros
 *
 * - [vault]: la bóveda abierta a la que se le añade el candado.
 * - [context]: la pantalla sobre la que se muestra la ventana de Android.
 *
 * # Return
 *
 * [BiometricAnswer.CONFIRMED] si el candado quedó guardado, [BiometricAnswer.FAILED] si falló la llave
 * o la bóveda, o la respuesta de la ventana si la persona no puso la huella o la cara.
 */
private suspend fun addBiometricLock(vault: VaultBridge, context: Context): BiometricAnswer {
    val mac: Mac = try {
        withContext(Dispatchers.IO) {
            // 1. Crear la llave
            createBiometricKey()

            // 2. Preparar el cálculo que la persona va a desbloquear
            prepareMac(DeviceChipKeyDto.BIOMETRIC)
        }
    } catch (exception: DeviceChipException) {
        // Android no pudo crear o usar la llave
        return BiometricAnswer.FAILED
    }


    // 3. Pedir la biometría
    val answer: BiometricAnswer = askForBiometrics(
        mac = mac,
        title = "Activa tu biometría",
        subtitle = "Úsala una vez para confirmar que eres tú.",
        cancelText = "Cancelar",
        context = context,
    )

    // Si la persona no la confirmó, no se crea el candado
    if (answer != BiometricAnswer.CONFIRMED) {
        return answer
    }

    // 4. Crear el candado con el cálculo de la llave listo y se guarda la bóveda.
    val result: BridgeResult<Unit> = callBridge {
        vault.addVaultLock(
            VaultCredentialDto.Biometric,
            AndroidDeviceChip(mac)
        )
    }

    return when (result) {
        is BridgeResult.Success -> BiometricAnswer.CONFIRMED
        is BridgeResult.Failure -> BiometricAnswer.FAILED
    }

}

/**
 * # Uso
 *
 * ¿Cómo se borra la llave de la biometría cuando ya ningún candado la usa?
 *
 * Con [deleteBiometricKey], en un hilo de fondo. Si Android no puede borrarla, no se avisa a nadie:
 * una llave sin candado no abre nada, y lo que pidió la persona ya está hecho.
 */
private suspend fun discardBiometricKey() {
    try {
        withContext(Dispatchers.IO) { deleteBiometricKey() }
    } catch (exception: DeviceChipException) {
        // Si no se pudo borrar, no pasa nada: ningún candado la usa, y la próxima activación la borra.
    }
}