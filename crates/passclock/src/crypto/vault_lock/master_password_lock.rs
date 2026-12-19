//! # Uso
//!
//! ¿Qué hace falta para crear y abrir una cerradura de la contraseña maestra?
//!
//! Hace falta la llave de la cerradura, que sale de pasar la maestra por Argon2id con una sal y
//! unos ajustes. Este módulo tiene las dos funciones que la consiguen:
//!
//! - `create_lock_key` la crea por primera vez, con una sal nueva y los ajustes de una cerradura
//!   nueva.
//! - `calculate_lock_key` la vuelve a calcular para abrir una cerradura que ya existe, con la
//!   maestra y con la sal y los ajustes guardados en ella.

use zeroize::Zeroizing;

use crate::crypto::derive::{Argon2idSettings, derive_master_key};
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
/// 2. Se toman los ajustes de Argon2id de una cerradura nueva.
/// 3. Se pasan la maestra, esa sal y esos ajustes por Argon2id, y sale la llave de la cerradura.
/// 4. Se arma la etiqueta de la cerradura con la sal y los ajustes, que harán falta para abrirla.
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

    // 2. Tomar los ajustes de Argon2id de la cerradura nueva.
    let settings: Argon2idSettings = Argon2idSettings::default();

    // 3. Derivar la llave de la cerradura con Argon2id.
    let lock_key: Zeroizing<[u8; 32]> = derive_master_key(master_password, &salt, &settings)?;

    // 4. Armar la etiqueta con la sal y los ajustes, y devolverla junto con la llave.
    Ok((
        lock_key,
        VaultLockType::MasterPasswordLock { salt, settings },
    ))
}

/// # Uso
///
/// ¿Cómo se consigue la llave de una cerradura de la contraseña maestra que ya existe?
///
/// La llave de la cerradura no se guarda en ningún sitio, así que para abrirla hay que volver a
/// calcularla. Se calcula igual que al crearla, pasando la maestra por Argon2id con una sal y unos
/// ajustes. La única diferencia es que la sal y los ajustes no son nuevos: son los que quedaron
/// guardados en la cerradura.
///
/// Si la maestra es la correcta, sale la misma llave que al crear la cerradura, y esta se podrá
/// abrir. Si no lo es, sale una llave distinta, y la cerradura no se abrirá.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra que escribió la persona, ya preparada.
/// - `salt`: la sal guardada en la etiqueta de la cerradura.
/// - `settings`: los ajustes de Argon2id guardados en la etiqueta de la cerradura.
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
    settings: &Argon2idSettings,
) -> Result<Zeroizing<[u8; 32]>, CryptoError> {
    // 1. Calcular otra vez la llave con Argon2id, con la sal y los ajustes guardados.
    let lock_key: Zeroizing<[u8; 32]> = derive_master_key(master_password, salt, settings)?;

    // 2. Devolverla.
    Ok(lock_key)
}
