package net.trhash.passclock.ui.vault

import androidx.lifecycle.ViewModel
import uniffi.passclock_mobile.VaultBridge

/**
 * Guarda la bóveda mientras la app está abierta, para que no se pierda al cambiar de sección ni al
 * girar el móvil.
 */
class VaultViewModel : ViewModel() {
    /** La bóveda de Rust. Por ahora vive solo en la memoria: se pierde al cerrar la app. */
    val bridge = VaultBridge()
}