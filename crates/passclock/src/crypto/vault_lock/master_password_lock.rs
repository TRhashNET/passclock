//! # Uso
//!
//! ¿Qué hace falta para crear y abrir una cerradura de la contraseña maestra?
//!
//! Hace falta la llave de la cerradura, que sale de pasar la maestra y una sal por Argon2id. Este
//! módulo tiene las dos funciones que la consiguen:
//!
//! - `create_lock_key` la crea por primera vez, con una sal nueva.
//! - `calculate_lock_key` la vuelve a calcular para abrir una cerradura que ya existe, con la
//!   maestra y la sal guardada en ella.

use zeroize::Zeroizing;

use crate::crypto::derive::derive_master_key;
use crate::crypto::error::CryptoError;
use crate::secret::MasterPassword;

use super::VaultLockType;

/// # Uso
///
/// ¿Cómo se consigue la llave de una cerradura nueva de la contraseña maestra?
///
/// La llave se consigue de acuerdo con los siguientes pasos:
///
/// 1. Se elige una sal nueva al azar.
/// 2. Se pasan la maestra y esa sal por Argon2id, y sale la llave de la cerradura.
/// 3. Se arma la etiqueta de la cerradura con la sal, que hará falta para abrirla.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra, ya preparada.
///
/// # Errores
///
/// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para la sal.
/// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo sacar la llave.
///
/// # Return
///
/// La llave de la cerradura, que se borra de la memoria al soltarse, junto con la etiqueta.
pub(super) fn create_lock_key(
    master_password: &MasterPassword,
) -> Result<(Zeroizing<[u8; 32]>, VaultLockType), CryptoError> {
    // 1. Elegir la sal al azar. No es secreta: se guarda en claro en la etiqueta.
    let mut salt: [u8; 16] = [0u8; 16];
    getrandom::fill(&mut salt)?;

    // 2. Derivar la llave de la cerradura con Argon2id.
    let lock_key: Zeroizing<[u8; 32]> = derive_master_key(master_password, &salt)?;

    // 3. Armar la etiqueta con la sal y devolverla junto con la llave.
    Ok((lock_key, VaultLockType::MasterPasswordLock { salt }))
}

/// # Uso
///
/// ¿Cómo se consigue la llave de una cerradura de la contraseña maestra que ya existe?
///
/// La llave de la cerradura no se guarda en ningún sitio, así que para abrirla hay que volver a
/// calcularla. Se calcula igual que al crearla, pasando la maestra y la sal por Argon2id. La única
/// diferencia es que la sal no es nueva: es la que quedó guardada en la cerradura.
///
/// Si la maestra es la correcta, sale la misma llave que al crear la cerradura, y esta se podrá
/// abrir. Si no lo es, sale una llave distinta, y la cerradura no se abrirá.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra que escribió la persona, ya preparada.
/// - `salt`: la sal guardada en la etiqueta de la cerradura.
///
/// # Errores
///
/// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo sacar la llave.
///
/// # Return
///
/// La llave de la cerradura, que se borra de la memoria al soltarse.
pub(super) fn calculate_lock_key(
    master_password: &MasterPassword,
    salt: &[u8; 16],
) -> Result<Zeroizing<[u8; 32]>, CryptoError> {
    // 1. Calcular otra vez la llave con Argon2id y la sal guardada.
    let lock_key: Zeroizing<[u8; 32]> = derive_master_key(master_password, salt)?;

    // 2. Devolverla.
    Ok(lock_key)
}
