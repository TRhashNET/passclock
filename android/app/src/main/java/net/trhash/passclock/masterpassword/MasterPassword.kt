package net.trhash.passclock.masterpassword

import net.trhash.passclock.chip.AndroidDeviceChip
import net.trhash.passclock.ui.BridgeResult
import net.trhash.passclock.ui.callBridge
import uniffi.passclock_mobile.VaultBridge
import uniffi.passclock_mobile.VaultCredentialDto

/**
 * # Uso
 *
 * ¿Cómo se sabe que la contraseña maestra que acaba de escribir la persona es la suya?
 *
 * La app no la guarda en ningún sitio, así que no hay con qué compararla. Se comprueba de acuerdo
 * con los siguientes pasos:
 *
 * 1. Se intenta abrir con ella la bóveda del archivo. Si se abre, es la correcta.
 * 2. Se cierra esa segunda bóveda, para que no quede otra copia descifrada en la memoria.
 *
 * Se usa en Ajustes antes de activar la biometría, con la bóveda ya abierta. La bóveda que está
 * usando la persona no cambia, y el archivo tampoco.
 *
 * No es lo mismo que `checkMasterPassword`, del puente, que solo mira si una contraseña maestra
 * nueva cumple las reglas.
 *
 * # Parámetros
 *
 * - [masterPassword]: la contraseña maestra que escribió la persona.
 * - [path]: la ruta completa del archivo de la bóveda.
 *
 * # Return
 *
 * [BridgeResult.Success] si es la correcta. Si no, el error del puente:
 * `InvalidCredentialException` si no abre la bóveda, u otro si no se pudo
 * comprobar, por ejemplo porque falló el chip o el archivo no se pudo leer.
 */
suspend fun confirmMasterPassword(masterPassword: String, path: String): BridgeResult<Unit> {
    // 1. Abrir la bóveda del archivo con esa contraseña maestra.
    val result: BridgeResult<VaultBridge> = callBridge {
        VaultBridge.open(VaultCredentialDto.MasterPassword(masterPassword), path, AndroidDeviceChip())
    }

    // 2. Solo importa si se abrió. Esa segunda bóveda se cierra enseguida.
    return when (result) {
        is BridgeResult.Success -> {
            result.value.close()
            BridgeResult.Success(Unit)
        }
        is BridgeResult.Failure -> result
    }
}