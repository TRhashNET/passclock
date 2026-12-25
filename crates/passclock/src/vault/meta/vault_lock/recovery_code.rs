//! # Uso
//!
//! ¿Qué hace falta para crear un candado de recuperación?
//!
//! Hace falta la llave del candado, que sale de leer el código de recuperación.

use zeroize::Zeroizing;

use crate::crypto::EncryptionKey;
use crate::secret::RecoveryCode;

use super::VaultLockType;

/// # Uso
///
/// ¿Cómo se consigue la llave de un candado nuevo de recuperación?
///
/// La llave se consigue de acuerdo con los siguientes pasos:
///
/// 1. Se lee el código de recuperación, y sale la llave del candado.
/// 2. Se devuelve junto con el tipo del candado, que no guarda nada más.
///
/// # Parámetros
///
/// - `recovery_code`: el código de recuperación, ya comprobado.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse, junto con su tipo.
pub(super) fn create_lock_key(recovery_code: &RecoveryCode) -> (EncryptionKey, VaultLockType) {
    // 1. Leer la llave que está escrita en el código.
    let lock_key: EncryptionKey = calculate_lock_key(recovery_code);

    // 2. Devolverla junto con el tipo del candado.
    (lock_key, VaultLockType::RecoveryCode)
}

/// # Uso
///
/// ¿Cómo se lee la llave que está escrita en un código de recuperación?
///
/// La llave se lee de acuerdo con los siguientes pasos:
///
/// 1. Se recorren los 64 caracteres del código de dos en dos.
/// 2. Cada pareja se convierte en el byte que representa: `0A` es 10 y `FF` es 255.
/// 3. Los 32 bytes que salen son la llave del candado.
///
/// Sirve igual para crear el candado que para abrirlo.
///
/// # Parámetros
///
/// - `recovery_code`: el código de recuperación, ya comprobado.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse.
pub(super) fn calculate_lock_key(recovery_code: &RecoveryCode) -> EncryptionKey {
    // 1. Reservar 32 ceros que se borran al soltarse.
    let mut bytes: Zeroizing<[u8; 32]> = Zeroizing::new([0u8; 32]);

    // 2. Convertir cada pareja de caracteres en su byte. No puede fallar: `RecoveryCode` solo
    //    guarda 64 caracteres hexadecimales.
    let text: &str = recovery_code.expose();
    for (index, byte) in bytes.iter_mut().enumerate() {
        let start: usize = index * 2;
        let pair: &str = &text[start..start + 2];
        *byte = u8::from_str_radix(pair, 16)
            .expect("el código de recuperación solo guarda caracteres hexadecimales");
    }

    // 3. Convertir los bytes en la llave.
    EncryptionKey::new(bytes)
}
