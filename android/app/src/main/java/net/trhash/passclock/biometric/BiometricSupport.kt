package net.trhash.passclock.biometric

import android.content.Context
import android.hardware.biometrics.BiometricManager

/**
 * # Uso
 *
 * ¿Cómo está la biometría en este móvil?
 *
 * [biometricStatus] contesta con uno de estos casos. Hay dos maneras de decir que no, y se separan
 * porque no significan lo mismo: sin ninguna huella ni cara registrada, el candado de la bóveda ya
 * no se puede abrir y se quita; si el lector no responde en ese momento, el candado se conserva.
 */
enum class BiometricStatus {
    /** Se puede usar ahora mismo. */
    AVAILABLE,

    /** El móvil tiene lector, pero no hay ninguna huella ni cara registrada. */
    NOT_ENROLLED,

    /** No se puede usar por otro motivo: por ejemplo, no hay lector o ahora no responde. */
    UNAVAILABLE,
}

/**
 * # Uso
 *
 * ¿Puede la persona usar ahora mismo su huella o su cara en este móvil? Y si no puede, ¿es porque no
 * tiene ninguna registrada?
 *
 * Se averigua de acuerdo con los siguientes pasos:
 *
 * 1. Se le pide a Android su `BiometricManager`, que conoce el lector y las huellas registradas. Si
 *    Android no lo tiene, la biometría no se puede usar.
 * 2. Se le pregunta por la biometría fuerte. Es la única que Android acepta para desbloquear una
 *    llave, así que una cara que no llegue a ese nivel no cuenta, aunque desbloquee la pantalla.
 * 3. Su respuesta se convierte en un [BiometricStatus]. Solo hay dos que interesan: que se puede
 *    usar y que no hay ninguna registrada. Todas las demás cuentan como que no se puede.
 *
 * Solo pregunta: no abre ninguna ventana ni pide la huella. Tampoco dice si la persona ya activó la
 * biometría en PassClock.
 *
 * Todas las respuestas posibles están en
 * [BiometricManager](https://developer.android.com/reference/android/hardware/biometrics/BiometricManager),
 * en el apartado «canAuthenticate».
 *
 * # Parámetros
 *
 * - [context]: el contexto de la app, con el que se le piden sus servicios a Android.
 *
 * # Return
 *
 * Cómo está la biometría ahora mismo. Los casos están en [BiometricStatus].
 */
fun biometricStatus(context: Context): BiometricStatus {
    // 1. Pedirle a Android el BiometricManager, que conoce el lector y las huellas registradas.
    val biometricManager: BiometricManager =
        context.getSystemService(BiometricManager::class.java)
            ?: return BiometricStatus.UNAVAILABLE

    // 2. Preguntar cómo está la biometría fuerte.
    val answer: Int = biometricManager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG
    )

    // 3. Quedarse con una de las tres respuestas.
    return when (answer) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
        else -> BiometricStatus.UNAVAILABLE
    }
}