//! # Uso
//!
//! ¿Qué hace falta para crear y abrir un candado de contraseña maestra?
//!
//! Hace falta la llave del candado, que sale de pasar la contraseña maestra por Argon2id con una
//! sal y unos ajustes. Este módulo tiene las dos funciones que la consiguen:
//!
//! - `create_lock_key` la crea por primera vez, con una sal nueva y los ajustes de un candado
//!   nuevo.
//! - `calculate_lock_key` la vuelve a calcular para abrir un candado que ya existe, con la
//!   contraseña maestra y con la sal y los ajustes guardados en él.

use crate::crypto::{Argon2idSettings, CryptoError, EncryptionKey, derive_key};
use crate::secret::MasterPassword;

use super::VaultLockType;

/// # Uso
///
/// ¿Cómo se consigue la llave de un candado nuevo de contraseña maestra?
///
/// La llave se consigue de acuerdo con los siguientes pasos:
///
/// 1. Se elige una sal nueva al azar.
/// 2. Se toman los ajustes de Argon2id de un candado nuevo.
/// 3. Se pasan la contraseña maestra, esa sal y esos ajustes por Argon2id, y sale la llave del
///    candado.
/// 4. Se arma el tipo del candado con la sal y los ajustes, que harán falta para abrirlo.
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
/// La llave del candado, que se borra de la memoria al soltarse, junto con su tipo.
pub(super) fn create_lock_key(
    master_password: &MasterPassword,
) -> Result<(EncryptionKey, VaultLockType), CryptoError> {
    // 1. Elegir la sal al azar. No es secreta: se guarda en claro en el tipo del candado.
    let mut salt: [u8; 16] = [0u8; 16];
    getrandom::fill(&mut salt)?;

    // 2. Tomar los ajustes de Argon2id de un candado nuevo.
    let settings: Argon2idSettings = Argon2idSettings::default();

    // 3. Derivar la llave del candado con Argon2id.
    let lock_key: EncryptionKey = derive_key(master_password, &salt, &settings)?;

    // 4. Armar el tipo con la sal y los ajustes, y devolverlo junto con la llave.
    Ok((lock_key, VaultLockType::MasterPassword { salt, settings }))
}

/// # Uso
///
/// ¿Cómo se consigue la llave de un candado de contraseña maestra que ya existe?
///
/// La llave del candado no se guarda en ningún sitio, así que para abrirlo hay que volver a
/// calcularla. Se calcula igual que al crearlo, pasando la contraseña maestra por Argon2id con una
/// sal y unos ajustes. La única diferencia es que la sal y los ajustes no son nuevos: son los que
/// quedaron guardados en el candado.
///
/// Si la contraseña maestra es la correcta, sale la misma llave que al crear el candado, y este se
/// podrá abrir. Si no lo es, sale una llave distinta, y el candado no se abrirá.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra que escribió la persona, ya preparada.
/// - `salt`: la sal guardada en el tipo del candado.
/// - `settings`: los ajustes de Argon2id guardados en el tipo del candado.
///
/// # Errores
///
/// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo sacar la llave.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse.
pub(super) fn calculate_lock_key(
    master_password: &MasterPassword,
    salt: &[u8; 16],
    settings: &Argon2idSettings,
) -> Result<EncryptionKey, CryptoError> {
    // 1. Calcular otra vez la llave con Argon2id, con la sal y los ajustes guardados.
    let lock_key: EncryptionKey = derive_key(master_password, salt, settings)?;

    // 2. Devolverla.
    Ok(lock_key)
}
