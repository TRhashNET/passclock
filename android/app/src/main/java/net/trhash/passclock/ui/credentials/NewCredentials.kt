package net.trhash.passclock.ui.credentials

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.trhash.passclock.recovery.deleteRecoveryCodeCopy
import net.trhash.passclock.ui.vault.CredentialError
import net.trhash.passclock.ui.vault.masterPasswordError
import uniffi.passclock_mobile.MobileException
import uniffi.passclock_mobile.checkMasterPassword
import uniffi.passclock_mobile.confirmRecoveryCodeSaved
import uniffi.passclock_mobile.generateRecoveryCode

/**
 * # Uso
 *
 * ¿Quién lleva a la persona desde que elige su contraseña maestra hasta que confirma que guardó su
 * código de recuperación?
 *
 * Esta clase. Lo hace igual al crear la bóveda y al recuperar el acceso, así que la usan los dos
 * ViewModel, el del primer arranque y el de la recuperación. Cada uno decide qué hacer con las
 * credenciales cuando [confirmRecoveryCode] las entrega.
 *
 * Mientras tanto, las credenciales esperan dentro de [state]. No se escriben en el disco: si la app
 * se cierra a mitad, se empieza de nuevo. Son `String` de Kotlin, que no se pueden borrar; el
 * recolector de basura los libera cuando quiere (la decisión 0006 lo cuenta).
 *
 * Todo va en el hilo principal, como el generador: nada de esto usa la bóveda, y responde al
 * instante.
 *
 * # Parámetros
 *
 * - [application]: la app, que conoce la carpeta donde queda la copia temporal del código.
 */
class NewCredentials(private val application: Application) {

    /**
     * Si la persona ya vio algún código de recuperación. Los siguientes le dicen que sustituyen al
     * anterior, para que no se quede con un papel que ya no sirve.
     */
    private var wasRecoveryCodeShown: Boolean = false

    /** En qué punto está la persona. De él depende cuál de las tres pantallas se ve. */
    var state: NewCredentialsState by mutableStateOf<NewCredentialsState>(
        NewCredentialsState.ChoosingPassword(),
    )
        private set

    /**
     * # Uso
     *
     * ¿Cómo se vuelve al principio? Con esta función, que suelta las credenciales que hubiera y
     * pide otra vez la contraseña maestra.
     *
     * Se llama al empezar y cuando las credenciales ya no hacen falta.
     *
     * # Parámetros
     *
     * - [error]: por qué hay que elegirla otra vez, o `null` si no hubo ningún error.
     */
    fun restart(error: CredentialError? = null) {
        state = NewCredentialsState.ChoosingPassword(error)
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Continuar» cuando la persona ya escribió su contraseña maestra?
     *
     * La lleva a su código de recuperación, de acuerdo con los siguientes pasos:
     *
     * 1. Le pregunta al núcleo si la contraseña maestra vale. Se hace ahora y no al final, para que
     *    la persona no guarde antes un código que no le serviría.
     * 2. Genera un código de recuperación y lo enseña.
     * 3. Si algo falla, vuelve a pedir la contraseña maestra con el error.
     *
     * Si esta pantalla ya no es la que toca, no hace nada: así, un segundo toque mientras se
     * desvanece no tiene efecto. Las demás funciones de esta clase hacen lo mismo.
     *
     * # Parámetros
     *
     * - [masterPassword]: la contraseña maestra que eligió la persona.
     */
    fun chooseMasterPassword(masterPassword: String) {
        if (state !is NewCredentialsState.ChoosingPassword) {
            return
        }

        try {
            // 1. Preguntar si vale.
            checkMasterPassword(masterPassword)

            // 2. El código.
            showNewRecoveryCode(masterPassword)
        } catch (error: MobileException) {
            // 3. El error, en la misma pantalla.
            restart(masterPasswordError(error))
        }
    }

    /**
     * # Uso
     *
     * ¿Qué hacen la flecha y el botón «atrás» del móvil mientras se ve el código? Los dos vuelven a
     * elegir la contraseña maestra. La que había y su código se descartan.
     */
    fun returnToMasterPassword() {
        if (state !is NewCredentialsState.ShowingRecoveryCode) {
            return
        }

        restart()
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Ya lo guardé»? Oculta el código y le pide a la persona sus 8 últimos caracteres.
     */
    fun askConfirmation() {
        val currentState: NewCredentialsState = state
        if (currentState !is NewCredentialsState.ShowingRecoveryCode) {
            return
        }

        state = NewCredentialsState.ConfirmingRecoveryCode(currentState.credentials)
    }

    /**
     * # Uso
     *
     * ¿Qué pasa si la persona no guardó el código, o vuelve atrás desde la confirmación? Se genera
     * otro y el anterior deja de valer.
     *
     * El mismo no se enseña dos veces (decisión 0013): se podría pasar la confirmación mirándolo un
     * momento, sin haberlo guardado.
     */
    fun regenerateRecoveryCode() {
        val currentState: NewCredentialsState = state
        if (currentState !is NewCredentialsState.ConfirmingRecoveryCode) {
            return
        }

        try {
            showNewRecoveryCode(currentState.credentials.masterPassword)
        } catch (error: MobileException) {
            restart(masterPasswordError(error))
        }
    }

    /**
     * # Uso
     *
     * ¿La persona guardó de verdad su código?
     *
     * Se comprueba de acuerdo con los siguientes pasos:
     *
     * 1. Le pide al núcleo que compare lo escrito con el final del código.
     * 2. Si no coincide, no cambia nada: la pantalla lo avisa y la persona lo vuelve a intentar.
     * 3. Si coincide, borra la copia temporal del archivo que se compartió, si la hay.
     * 4. Entrega las credenciales, ya listas para usarse.
     *
     * # Parámetros
     *
     * - [typed]: los 8 caracteres que escribió la persona, sin espacios.
     *
     * # Return
     *
     * Las credenciales nuevas, o `null` si lo escrito no coincide con el final del código.
     */
    fun confirmRecoveryCode(typed: String): VaultCredentials? {
        val currentState: NewCredentialsState = state
        if (currentState !is NewCredentialsState.ConfirmingRecoveryCode) {
            return null
        }

        // 1. y 2. Comparar. Solo daría error con un código mal escrito, y este lo generó el núcleo.
        if (!confirmRecoveryCodeSaved(currentState.credentials.recoveryCode, typed)) {
            return null
        }

        // 3. El código ya está a salvo fuera del móvil: aquí no debe quedar ninguna copia.
        deleteRecoveryCodeCopy(application)

        // 4. Entregar las credenciales.
        return currentState.credentials
    }

    /**
     * # Uso
     *
     * ¿Cómo se enseña un código de recuperación nuevo? Lo genera el núcleo, y aquí se anota que la
     * persona ya vio uno, para que el siguiente diga que lo sustituye.
     *
     * # Parámetros
     *
     * - [masterPassword]: la contraseña maestra elegida, que sigue esperando junto al código.
     *
     * # Errores
     *
     * `MobileException.PasswordGenerationException` si el móvil no pudo dar los datos al azar.
     */
    private fun showNewRecoveryCode(masterPassword: String) {
        val recoveryCode: String = generateRecoveryCode()

        state = NewCredentialsState.ShowingRecoveryCode(
            credentials = VaultCredentials(masterPassword, recoveryCode),
            isReplacement = wasRecoveryCodeShown,
        )
        wasRecoveryCodeShown = true
    }
}
