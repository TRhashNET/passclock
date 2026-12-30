//! # Uso
//!
//! ¿Cómo se guarda la llave de la bóveda sin dejarla a la vista?
//!
//! Con candados: cada forma de abrir la bóveda tiene el suyo, con una copia cifrada de la llave.
//! Aquí viven el candado, sus tipos y la credencial que presenta la persona para abrirlo.

mod biometric;
mod master_password;
mod recovery_code;

use serde::{Deserialize, Serialize};

use crate::crypto::{Argon2idSettings, CryptoError, DeviceChip, EncryptedData, EncryptionKey};
use crate::secret::{MasterPassword, RecoveryCode};

/// # Uso
///
/// ¿Qué es un candado?
///
/// Es un mecanismo de protección de la bóveda. Guarda una copia de la llave de la bóveda, cifrada
/// con la llave del candado, junto con su tipo, que dice cómo se calcula esa llave. Todos los
/// candados guardan la misma llave de la bóveda; lo que cambia de uno a otro es cómo se abren.
#[derive(Clone, Serialize, Deserialize)]
pub(crate) struct VaultLock {
    /// La llave de la bóveda, cifrada con la llave de este candado.
    encrypted_vault_key: EncryptedData,

    /// El tipo de candado, con lo que hace falta para abrirlo.
    pub(crate) vault_lock_type: VaultLockType,
}

/// # Uso
///
/// ¿De qué tipo es un candado?
///
/// Lo dice la variante, que además guarda, en claro, lo que hace falta para volver a calcular la
/// llave del candado. Nada de lo que guarda es secreto. Cada tipo forma pareja, con el mismo
/// nombre, con la [`VaultCredential`] que lo abre.
#[derive(Clone, Serialize, Deserialize)]
pub enum VaultLockType {
    /// Candado de contraseña maestra: su llave sale de pasar la contraseña maestra por Argon2id y
    /// después por el chip del aparato.
    MasterPassword {
        /// La sal de Argon2id: 16 bytes al azar, elegidos al crear el candado.
        #[serde(with = "serde_bytes")]
        salt: [u8; 16],

        /// Los ajustes de Argon2id con los que se creó el candado.
        settings: Argon2idSettings,
    },

    /// Candado de código de recuperación: su llave sale al leer el código de recuperación.
    RecoveryCode,

    /// Candado de biometría: su llave sale de pasar la semilla por el chip del aparato, que exige
    /// la huella o la cara de la persona.
    Biometric {
        /// La semilla: 32 bytes al azar, elegidos al crear el candado, de los que el chip saca la
        /// llave. No es secreta.
        #[serde(with = "serde_bytes")]
        lock_seed: [u8; 32],
    },
}

/// # Uso
///
/// ¿Qué presenta la persona para crear o abrir un candado?
///
/// Su credencial de la bóveda: lo que pide cada tipo de candado. Para el de contraseña maestra,
/// presenta la contraseña maestra. Cada variante forma pareja con un tipo de `VaultLockType`.
///
/// Se entrega por valor, no prestada, para que lo que presenta la persona se borre de la memoria
/// en cuanto termine la función que la usa.
pub enum VaultCredential {
    /// La contraseña maestra que escribió la persona, ya preparada.
    MasterPassword(MasterPassword),
    /// El código de recuperación que escribió la persona, ya preparado.
    RecoveryCode(RecoveryCode),
    /// La huella o la cara de la persona. No lleva ningún dato: el sistema la comprueba y solo
    /// entonces el chip acepta calcular.
    Biometric,
}

impl VaultLock {
    /// # Uso
    ///
    /// ¿Cómo se crea un candado?
    ///
    /// Un candado se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se consigue la llave del candado y su tipo. Este paso es propio de cada tipo de candado,
    ///    y el tipo lo decide la credencial que se recibe.
    /// 2. Se cifra la llave de la bóveda con la llave del candado.
    /// 3. Se guardan juntos en el candado la llave de la bóveda cifrada y su tipo.
    ///
    /// La llave del candado no se guarda: se borra de la memoria al terminar.
    ///
    /// # Parámetros
    ///
    /// - `vault_key`: la llave de la bóveda que se va a guardar cifrada. Se presta, y sigue siendo
    ///   de quien llama.
    /// - `credential`: lo que presenta la persona para el tipo de candado que se crea, como la
    ///   contraseña maestra.
    /// - `device_chip`: el chip del aparato, que entrega la app. Solo lo usan los candados que
    ///   dependen de él; el de recuperación no lo toca.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar.
    /// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo derivar la contraseña maestra.
    /// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
    ///
    /// # Return
    ///
    /// El candado nuevo, listo para guardarse.
    pub(crate) fn create_vault_lock(
        vault_key: &EncryptionKey,
        credential: VaultCredential,
        device_chip: &dyn DeviceChip,
    ) -> Result<Self, CryptoError> {
        // 1. Conseguir la llave del candado y su tipo, según el tipo de credencial.
        let (lock_key, vault_lock_type): (EncryptionKey, VaultLockType) = match credential {
            VaultCredential::MasterPassword(master_password) => {
                master_password::create_lock_key(&master_password, device_chip)?
            }
            VaultCredential::RecoveryCode(recovery_code) => {
                recovery_code::create_lock_key(&recovery_code)
            }
            VaultCredential::Biometric => biometric::create_lock_key(device_chip)?,
        };

        // 2. Cifrar la llave de la bóveda con la llave del candado (key wrapping).
        let encrypted_vault_key: EncryptedData = lock_key.encrypt_key(vault_key)?;

        // 3. Armar el candado y devolverlo.
        Ok(Self {
            encrypted_vault_key,
            vault_lock_type,
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se abre un candado?
    ///
    /// Un candado se abre de acuerdo con los siguientes pasos:
    ///
    /// 1. Se calcula otra vez la llave del candado, con lo que guarda su tipo y lo que presenta la
    ///    persona. Este paso es propio de cada tipo de candado.
    /// 2. Se descifra con esa llave la llave de la bóveda. Si la credencial no es la correcta, la
    ///    llave del candado sale distinta y el descifrado falla.
    ///
    /// La llave del candado se borra de la memoria al terminar. El candado no cambia, y puede
    /// volver a abrirse.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir este candado, como la contraseña
    ///   maestra.
    /// - `device_chip`: el chip del aparato, que entrega la app. Solo lo usan los candados que
    ///   dependen de él, y tiene que ser el mismo con el que se crearon.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo derivar la contraseña maestra.
    /// - [`CryptoError::SettingsTooHigh`] si los ajustes de Argon2id del candado pasan del tope que
    ///   acepta passclock.
    /// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
    /// - [`CryptoError::DecryptionFailed`] si la credencial no es la correcta, si el candado se creó
    ///   con el chip de otro aparato, o si alguien lo modificó.
    /// - [`CryptoError::InvalidKey`] si lo descifrado no mide 32 bytes. No debería ocurrir
    ///   nunca: es un fallo del programa.
    /// - [`CryptoError::NoCredentialMatch`] si la credencial no es del tipo que abre este candado.
    ///   Quien llama lo comprueba antes con `matches_credential`, así que no debería ocurrir.
    ///
    /// # Return
    ///
    /// La llave de la bóveda, lista para descifrar el contenido.
    pub(crate) fn open_vault_lock(
        &self,
        credential: VaultCredential,
        device_chip: &dyn DeviceChip,
    ) -> Result<EncryptionKey, CryptoError> {
        // 1. Calcular otra vez la llave del candado, según su tipo. Cada rama pide la credencial
        //    que le corresponde y rechaza cualquier otra.
        let lock_key: EncryptionKey = match &self.vault_lock_type {
            VaultLockType::MasterPassword { salt, settings } => {
                let VaultCredential::MasterPassword(master_password) = credential else {
                    return Err(CryptoError::NoCredentialMatch);
                };
                master_password::calculate_lock_key(&master_password, salt, settings, device_chip)?
            }
            VaultLockType::RecoveryCode => {
                let VaultCredential::RecoveryCode(recovery_code) = credential else {
                    return Err(CryptoError::NoCredentialMatch);
                };
                recovery_code::calculate_lock_key(&recovery_code)
            }
            VaultLockType::Biometric { lock_seed } => {
                let VaultCredential::Biometric = credential else {
                    return Err(CryptoError::NoCredentialMatch);
                };
                biometric::calculate_lock_key(lock_seed, device_chip)?
            }
        };

        // 2. Descifrar la llave de la bóveda con la llave del candado.
        let vault_key: EncryptionKey = lock_key.decrypt_key(&self.encrypted_vault_key)?;

        // 3. Devolverla.
        Ok(vault_key)
    }

    /// # Uso
    ///
    /// ¿Este candado se abre con este tipo de credencial?
    ///
    /// Cada tipo de candado dice con qué tipo de credencial se abre: un candado de contraseña
    /// maestra se abre con la contraseña maestra. El `match` recorre todos los tipos de candado sin
    /// comodines, así que al añadir un tipo nuevo el compilador obliga a escribir su rama.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona. Solo se mira su tipo; no se usa para nada más.
    ///
    /// # Return
    ///
    /// `true` si la credencial es del tipo que abre este candado.
    pub(crate) fn matches_credential(&self, credential: &VaultCredential) -> bool {
        match &self.vault_lock_type {
            VaultLockType::MasterPassword { .. } => {
                matches!(credential, VaultCredential::MasterPassword(_))
            }
            VaultLockType::RecoveryCode => {
                matches!(credential, VaultCredential::RecoveryCode(_))
            }
            VaultLockType::Biometric { .. } => {
                matches!(credential, VaultCredential::Biometric)
            }
        }
    }

    /// # Uso
    ///
    /// ¿Puede la bóveda quedarse sin este candado?
    ///
    /// Depende de su tipo. El de la contraseña maestra y el del código de recuperación son
    /// obligatorios: con el primero se entra cuando la biometría falla o no está activada, y sin el
    /// segundo, olvidar la contraseña maestra podría significar perder la bóveda. El de biometría es
    /// una comodidad, y se puede quitar.
    ///
    /// Como en `matches_credential`, el `match` no tiene comodines: al añadir un tipo de candado
    /// nuevo, el compilador obliga a decidir si es obligatorio.
    ///
    /// # Return
    ///
    /// `true` si el candado es obligatorio.
    pub(crate) fn is_required(&self) -> bool {
        match &self.vault_lock_type {
            VaultLockType::MasterPassword { .. } | VaultLockType::RecoveryCode => true,
            VaultLockType::Biometric { .. } => false,
        }
    }
}
