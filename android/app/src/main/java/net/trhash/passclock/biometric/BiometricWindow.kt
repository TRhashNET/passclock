package net.trhash.passclock.biometric

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.crypto.Mac
import kotlin.coroutines.resume

/**
 * # Uso
 *
 * ¿Qué pasó en la ventana que pide la huella o la cara?
 *
 * La ventana es de Android y la app no ve lo que ocurre dentro. Cuando se cierra, [askForBiometrics]
 * contesta con uno de estos casos, para que la app le diga a cada persona lo que le toca.
 */
enum class BiometricAnswer {
    /** La persona puso bien la huella o la cara. */
    CONFIRMED,

    /** La ventana se cerró sin ningún fallo: la cerró la persona o la cerró Android. */
    CANCELLED,

    /** Hubo cinco fallos seguidos. La biometría vuelve a funcionar a los 30 segundos. */
    LOCKED_FOR_A_MOMENT,

    /** Hubo demasiados bloqueos. No vuelve a funcionar hasta desbloquear el móvil con su PIN. */
    LOCKED_UNTIL_UNLOCK,

    /** Cualquier otro fallo de Android. */
    FAILED,
}

/**
 * # Uso
 *
 * ¿Cómo se le pide a la persona su huella o su cara?
 *
 * Se le pide de acuerdo con los siguientes pasos:
 *
 * 1. Se describe la ventana: sus textos, que solo acepta la biometría fuerte y qué pasa al tocar su
 *    botón.
 * 2. Se prepara lo que se hace con cada aviso de Android. El acierto y los fallos se convierten en un
 *    [BiometricAnswer].
 * 3. Se muestra la ventana y se espera. Si quien llama deja de esperar, la ventana se cierra.
 *
 * Una huella equivocada no termina la espera: la ventana sigue abierta para volver a intentarlo. Los
 * intentos los cuenta Android, no la app.
 *
 * La app nunca recibe la huella ni la cara. Solo sabe si coincidió.
 *
 * Los avisos y los códigos de error están en
 * [BiometricPrompt](https://developer.android.com/reference/android/hardware/biometrics/BiometricPrompt).
 *
 * # Parámetros
 *
 * - [mac]: el cálculo preparado con la llave de la biometría. Si la respuesta es
 *   [BiometricAnswer.CONFIRMED], este mismo objeto queda desbloqueado y se puede terminar.
 * - [title]: el título de la ventana.
 * - [subtitle]: la frase que va debajo del título.
 * - [cancelText]: el texto del botón que cierra la ventana.
 * - [context]: la pantalla sobre la que se muestra.
 *
 * # Return
 *
 * Qué pasó en la ventana.
 */
suspend fun askForBiometrics(
    mac: Mac,
    title: String,
    subtitle: String,
    cancelText: String,
    context: Context,
): BiometricAnswer  {
    return suspendCancellableCoroutine { continuation ->
        // 1. Describir la ventana con sus textos, tipo de biometría que acepta y los eventos
        val window: BiometricPrompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButton(cancelText, context.mainExecutor) {
                _, _ -> continuation.resume(BiometricAnswer.CANCELLED)
            }
            .build()

        // 2. Preparar lo que se hace cuando Android avisa de que la huella o la cara coincidió
        val callBack : BiometricPrompt.AuthenticationCallback =
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult?
                ) {
                    continuation.resume(BiometricAnswer.CONFIRMED)
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    val answer: BiometricAnswer = when (errorCode) {
                        BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED -> BiometricAnswer.CANCELLED
                        BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> BiometricAnswer.CANCELLED
                        BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT -> BiometricAnswer.LOCKED_FOR_A_MOMENT
                        BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT_PERMANENT -> BiometricAnswer.LOCKED_UNTIL_UNLOCK
                        else -> BiometricAnswer.FAILED
                    }
                    continuation.resume(answer)
                }
            }
        // 3. Mostrar la ventana. Si la app deja de esperar, la ventana también se cierra
        val cancellationSignal: CancellationSignal = CancellationSignal()
        continuation.invokeOnCancellation { cancellationSignal.cancel() }
        window.authenticate(
            BiometricPrompt.CryptoObject(mac),
            cancellationSignal,
            context.mainExecutor,
            callBack
        )
    }
}