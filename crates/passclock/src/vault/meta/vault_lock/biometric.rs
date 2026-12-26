//! # Uso
//!
//! ¿Qué hace falta para crear y abrir un candado de biometría?
//!
//! Hace falta la llave del candado, que sale de pasar una semilla por el chip del aparato. La
//! semilla son 32 bytes al azar que se guardan a la vista en el candado: la huella o la cara no le
//! dan ningún dato a passclock, así que el cálculo parte de ella. Este módulo tiene las dos
//! funciones que consiguen la llave:
//!
//! - `create_lock_key` la crea por primera vez, con una semilla nueva.
//! - `calculate_lock_key` la vuelve a calcular para abrir un candado que ya existe, con la semilla
//!   guardada en él.
//!
//! La semilla no protege nada por sí sola. Lo que impide abrir el candado sin la persona es que la
//! llave del chip exija la huella o la cara en cada uso, y este módulo no puede comprobarlo: solo
//! recibe 32 bytes. Lo garantiza cada app al crear esa llave ([`DeviceChipKey::Biometric`]), y se
//! prueba en un aparato real pidiendo el cálculo sin poner el dedo: el chip tiene que negarse.

use zeroize::Zeroizing;

use crate::crypto::{CryptoError, DeviceChip, DeviceChipKey, EncryptionKey};

use super::VaultLockType;

/// # Uso
///
/// ¿Cómo se consigue la llave de un candado nuevo de biometría?
///
/// La llave se consigue de acuerdo con los siguientes pasos:
///
/// 1. Se elige una semilla nueva al azar. Así cada candado tiene su propia llave, aunque se quite y
///    se vuelva a crear en el mismo aparato.
/// 2. Se calcula con ella la llave del candado, con la misma función que se usará para abrirlo.
/// 3. Se arma el tipo del candado con la semilla, que hará falta para abrirlo.
///
/// # Parámetros
///
/// - `device_chip`: el chip del aparato, que entrega la app.
///
/// # Errores
///
/// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para la
///   semilla.
/// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
/// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse, junto con su tipo.
pub(super) fn create_lock_key(
    device_chip: &dyn DeviceChip,
) -> Result<(EncryptionKey, VaultLockType), CryptoError> {
    // 1. Elegir la semilla al azar.
    let mut lock_seed: [u8; 32] = [0u8; 32];
    getrandom::fill(&mut lock_seed)?;

    // 2. Calcular con ella la llave del candado.
    let lock_key: EncryptionKey = calculate_lock_key(&lock_seed, device_chip)?;

    // 3. Devolverla junto con el tipo, que guarda la semilla para poder abrirlo.
    Ok((lock_key, VaultLockType::Biometric { lock_seed }))
}

/// # Uso
///
/// ¿Cómo se calcula la llave de un candado de biometría a partir de su semilla?
///
/// La llave se calcula de acuerdo con los siguientes pasos:
///
/// 1. Se entrega la semilla al chip, que la mezcla con su llave de biometría.
/// 2. Se guarda lo que devuelve en una `EncryptionKey`, que es la llave del candado.
///
/// Si la semilla y el chip son los mismos con los que se creó el candado, sale la misma llave, y
/// este se podrá abrir. Si no, sale una llave distinta, y el candado no se abrirá.
///
/// # Parámetros
///
/// - `lock_seed`: la semilla del candado. No es secreta.
/// - `device_chip`: el chip del aparato, que entrega la app. Tiene que ser el mismo con el que se
///   creó el candado.
///
/// # Errores
///
/// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada. Pasa, por
///   ejemplo, cuando se añade una huella nueva al móvil.
/// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
///
/// # Return
///
/// La llave del candado, que se borra de la memoria al soltarse.
pub(super) fn calculate_lock_key(
    lock_seed: &[u8; 32],
    device_chip: &dyn DeviceChip,
) -> Result<EncryptionKey, CryptoError> {
    // 1. Entregar la semilla al chip.
    let chip_bytes: Zeroizing<[u8; 32]> =
        device_chip.derive_key(lock_seed, DeviceChipKey::Biometric)?;

    // 2. Guardar lo que devuelve en una EncryptionKey: es la llave del candado.
    Ok(EncryptionKey::new(chip_bytes))
}
