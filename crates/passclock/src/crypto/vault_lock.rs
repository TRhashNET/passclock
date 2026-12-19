//! # Uso
//!
//! ¿Cómo se guarda la llave de la bóveda sin dejarla a la vista? Con cerraduras: cada forma de
//! abrir la bóveda tiene la suya, con una copia cifrada de la llave.

mod master_password_lock;

use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

use crate::secret::MasterPassword;

use super::decrypt::decrypt;
use super::derive::Argon2idSettings;
use super::encrypt::encrypt;
use super::encrypted_data::EncryptedData;
use super::error::CryptoError;
use super::vault_key::VaultKey;

/// # Uso
///
/// ¿Qué es una cerradura? Una copia de la llave de la bóveda, cifrada con la llave de una forma
/// de abrirla, junto con la etiqueta que dice cómo sacar esa llave. Todas las cerraduras guardan
/// la misma llave de la bóveda; lo que cambia de una a otra es cómo se abren.
#[derive(Clone, Serialize, Deserialize)]
pub(crate) struct VaultLock {
    /// La llave de la bóveda, cifrada con la llave de esta cerradura.
    encrypted_vault_key: EncryptedData,

    /// La clase de cerradura y lo que hace falta para abrirla.
    vault_lock_type: VaultLockType,
}

/// # Uso
///
/// ¿Cómo se abre una cerradura? Lo dice esta etiqueta: cada variante es una forma de abrir la
/// bóveda y guarda, en claro, lo que hace falta para rehacer su llave. Nada de lo que guarda es
/// secreto.
#[derive(Clone, Serialize, Deserialize)]
enum VaultLockType {
    /// Cerradura de la contraseña maestra: su llave sale de la maestra con Argon2id.
    MasterPasswordLock {
        /// La sal de Argon2id: 16 bytes al azar, elegidos al crear la cerradura.
        #[serde(with = "serde_bytes")]
        salt: [u8; 16],

        /// Los ajustes de Argon2id con los que se creó la cerradura.
        settings: Argon2idSettings,
    },
}

/// # Uso
///
/// ¿Qué presenta la persona para crear o abrir una cerradura?
///
/// Presenta lo que pide cada clase de cerradura. Para la de la contraseña maestra, presenta la
/// maestra. Cada variante corresponde a una clase de [`VaultLockType`].
///
/// Se entrega por valor, no prestada, para que lo que presenta la persona se borre de la memoria
/// en cuanto termine la función que lo usa.
pub enum VaultLockCredential {
    /// La contraseña maestra que escribió la persona, ya preparada.
    MasterPassword(MasterPassword),
}

impl VaultLock {
    /// # Uso
    ///
    /// ¿Cómo se crea una cerradura?
    ///
    /// Una cerradura se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se consigue la llave de la cerradura y su etiqueta. Este paso es propio de cada clase de
    ///    cerradura, y la clase la decide la credencial que se recibe.
    /// 2. Se cifra la llave de la bóveda con la llave de la cerradura.
    /// 3. Se guardan juntas en la cerradura la llave de la bóveda cifrada y la etiqueta.
    ///
    /// La llave de la cerradura no se guarda: se borra de la memoria al terminar.
    ///
    /// # Parámetros
    ///
    /// - `vault_key`: la llave de la bóveda que se va a guardar cifrada. Se presta, y sigue siendo
    ///   de quien llama.
    /// - `credential`: lo que presenta la persona para la clase de cerradura que se crea, como la
    ///   contraseña maestra.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar.
    /// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo sacar la llave de una cerradura
    ///   de la maestra.
    ///
    /// # Return
    ///
    /// La cerradura nueva, lista para guardarse.
    pub(crate) fn create_vault_lock(
        vault_key: &VaultKey,
        credential: VaultLockCredential,
    ) -> Result<Self, CryptoError> {
        // 1. Conseguir la llave de la cerradura y su etiqueta, según la clase de cerradura.
        let (lock_key, vault_lock_type): (Zeroizing<[u8; 32]>, VaultLockType) = match credential {
            VaultLockCredential::MasterPassword(master_password) => {
                master_password_lock::create_lock_key(&master_password)?
            }
        };

        // 2. Cifrar la llave de la bóveda con la llave de la cerradura (key wrapping).
        let encrypted_vault_key: EncryptedData = encrypt(&lock_key, vault_key.expose())?;

        // 3. Armar la cerradura y devolverla.
        Ok(Self {
            encrypted_vault_key,
            vault_lock_type,
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se abre una cerradura?
    ///
    /// Una cerradura se abre de acuerdo con los siguientes pasos:
    ///
    /// 1. Se calcula otra vez la llave de la cerradura, con lo que guarda su etiqueta y lo que
    ///    presenta la persona. Este paso es propio de cada clase de cerradura.
    /// 2. Se descifra con esa llave la llave de la bóveda. Si la credencial no es la correcta, la
    ///    llave de la cerradura sale distinta y el descifrado falla.
    /// 3. Se convierten los bytes descifrados en la llave de la bóveda.
    ///
    /// La llave de la cerradura y los bytes descifrados se borran de la memoria al terminar. La
    /// cerradura no cambia, y puede volver a abrirse.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir esta cerradura, como la contraseña
    ///   maestra.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo calcular la llave de una
    ///   cerradura de la maestra.
    /// - [`CryptoError::DecryptionFailed`] si la credencial no es la correcta, o si alguien modificó
    ///   la cerradura.
    /// - [`CryptoError::InvalidVaultKey`] si lo descifrado no mide 32 bytes. No debería ocurrir
    ///   nunca: es un fallo del programa.
    ///
    /// # Return
    ///
    /// La llave de la bóveda, lista para abrir los elementos.
    pub(crate) fn open_vault_lock(
        &self,
        credential: VaultLockCredential,
    ) -> Result<VaultKey, CryptoError> {
        // 1. Calcular otra vez la llave de la cerradura, según su clase.
        let lock_key: Zeroizing<[u8; 32]> = match (&self.vault_lock_type, credential) {
            (
                VaultLockType::MasterPasswordLock { salt, settings },
                VaultLockCredential::MasterPassword(master_password),
            ) => master_password_lock::calculate_lock_key(&master_password, salt, settings)?,
        };

        // 2. Descifrar la llave de la bóveda con la llave de la cerradura.
        let vault_key_bytes: Zeroizing<Vec<u8>> = decrypt(&lock_key, &self.encrypted_vault_key)?;

        // 3. Convertir los bytes descifrados en la llave de la bóveda.
        let vault_key: VaultKey = VaultKey::from_bytes(&vault_key_bytes)?;

        // 4. Devolverla.
        Ok(vault_key)
    }

    /// # Uso
    ///
    /// ¿Esta cerradura se abre con esta clase de credencial?
    ///
    /// Cada clase de cerradura dice con qué clase de credencial se abre: una cerradura de la
    /// maestra se abre con la maestra. El `match` recorre todas las clases de cerradura sin
    /// comodines, así que al añadir una clase nueva el compilador obliga a escribir su rama.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona. Solo se mira su clase; no se usa para nada más.
    ///
    /// # Return
    ///
    /// `true` si la credencial es de la clase que abre esta cerradura.
    pub(crate) fn matches_credential(&self, credential: &VaultLockCredential) -> bool {
        match &self.vault_lock_type {
            VaultLockType::MasterPasswordLock { .. } => {
                matches!(credential, VaultLockCredential::MasterPassword(_))
            }
        }
    }
}
