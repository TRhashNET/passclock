//! # Uso
//!
//! ¿Dónde vive todo lo criptográfico de passclock? En este módulo: hoy, cifrar y descifrar datos
//! con una llave; más adelante, convertir la contraseña maestra en llave y crear la llave al azar
//! de la bóveda. Es privado del núcleo, porque la llave nunca sale hacia las apps.
mod decrypt;
mod derive;
mod encrypt;
mod encrypted_data;
mod error;
mod vault_key;
mod vault_lock;

pub(crate) use encrypted_data::EncryptedData;
pub use error::CryptoError;
pub(crate) use vault_key::VaultKey;
pub(crate) use vault_lock::VaultLock;
pub use vault_lock::VaultLockCredential;
