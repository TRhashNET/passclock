//! # Uso
//!
//! ¿Qué hace falta para crear y abrir un candado de contraseña maestra?
//!
//! Hace falta la llave del candado, que sale de pasar la contraseña maestra por Argon2id, con una
//! sal y unos ajustes, y después por el chip del aparato. Por eso el candado solo se abre en el
//! aparato donde se creó. Este módulo tiene las dos funciones que la consiguen:
//!
//! - `create_lock_key` la crea por primera vez, con una sal nueva y los ajustes de un candado
//!   nuevo.
//! - `calculate_lock_key` la vuelve a calcular para abrir un candado que ya existe, con la
//!   contraseña maestra y con la sal y los ajustes guardados en él.
//!
//! Las dos siguen el mismo camino en el mismo orden. Si una cambiara y la otra no, compilarían
//! igual, pero los candados nuevos no se abrirían nunca.

use crate::crypto::{
    Argon2idSettings, CryptoError, DeviceChip, DeviceChipKey, EncryptionKey, derive_argon_key,
    derive_chip_key,
};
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
/// 3. Se deriva la contraseña maestra con Argon2id, con esa sal y esos ajustes.
/// 4. Se pasa el resultado por el chip, y lo que devuelve es la llave del candado.
/// 5. Se arma el tipo del candado con la sal y los ajustes, que harán falta para abrirlo.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra, ya preparada.
/// - `device_chip`: el chip del aparato, que entrega la app.
///
/// # Errores
///
/// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para la sal.
/// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo derivar la contraseña maestra.
/// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
/// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse, junto con su tipo.
pub(super) fn create_lock_key(
    master_password: &MasterPassword,
    device_chip: &dyn DeviceChip,
) -> Result<(EncryptionKey, VaultLockType), CryptoError> {
    // 1. Elegir la sal al azar. No es secreta: se guarda en claro en el tipo del candado.
    let mut salt: [u8; 16] = [0u8; 16];
    getrandom::fill(&mut salt)?;

    // 2. Tomar los ajustes de Argon2id de un candado nuevo.
    let settings: Argon2idSettings = Argon2idSettings::default();

    // 3. Derivar la contraseña maestra con Argon2id.
    let argon_key: EncryptionKey = derive_argon_key(master_password, &salt, &settings)?;

    // 4. Entregar la argon_key al chip, y guardar lo que devuelve en una EncryptionKey (la llave
    //    del candado).
    let lock_key: EncryptionKey =
        derive_chip_key(&argon_key, device_chip, DeviceChipKey::MasterPassword)?;

    // 5. Armar el tipo con la sal y los ajustes, y devolverlo junto con la llave.
    Ok((lock_key, VaultLockType::MasterPassword { salt, settings }))
}

/// # Uso
///
/// ¿Cómo se consigue la llave de un candado de contraseña maestra que ya existe?
///
/// La llave del candado no se guarda en ningún sitio, así que para abrirlo hay que volver a
/// calcularla. Se repite el mismo camino que al crearlo, y en el mismo orden:
///
/// 1. Se deriva la contraseña maestra con Argon2id. La sal y los ajustes no son nuevos: son los que
///    quedaron guardados en el candado.
/// 2. Se pasa el resultado por el chip, y lo que devuelve es la llave del candado.
///
/// Si la contraseña maestra es la correcta y el chip es el mismo, sale la misma llave que al crear
/// el candado, y este se podrá abrir. Si no, sale una llave distinta, y el candado no se abrirá.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra que escribió la persona, ya preparada.
/// - `salt`: la sal guardada en el tipo del candado.
/// - `settings`: los ajustes de Argon2id guardados en el tipo del candado.
/// - `device_chip`: el chip del aparato, que entrega la app. Tiene que ser el mismo con el que se
///   creó el candado.
///
/// # Errores
///
/// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo derivar la contraseña maestra.
/// - [`CryptoError::SettingsTooHigh`] si los ajustes guardados pasan del tope que acepta passclock.
/// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
/// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse.
pub(super) fn calculate_lock_key(
    master_password: &MasterPassword,
    salt: &[u8; 16],
    settings: &Argon2idSettings,
    device_chip: &dyn DeviceChip,
) -> Result<EncryptionKey, CryptoError> {
    // 1. Derivar otra vez la contraseña maestra, con la sal y los ajustes guardados.
    let argon_key: EncryptionKey = derive_argon_key(master_password, salt, settings)?;

    // 2. Entregar la argon_key al chip y devolver la llave del candado.
    derive_chip_key(&argon_key, device_chip, DeviceChipKey::MasterPassword)
}
