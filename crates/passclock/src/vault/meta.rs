//! # Uso
//!
//! ¿Qué es la metadata de una bóveda?
//!
//! Es la información que sirve para identificar y gestionar la bóveda; no es lo que la persona
//! guarda en ella.

mod vault_lock;

use std::path::PathBuf;

use crate::crypto::EncryptionKey;

pub(crate) use vault_lock::VaultLock;

pub use vault_lock::{VaultCredential, VaultLockType};

/// # Uso
///
/// ¿Qué hace falta para encontrar, abrir y guardar una bóveda?
///
/// Su metadata: la ruta del archivo donde vive, la llave que cifra el contenido y los candados
/// que guardan esa llave.
pub(super) struct VaultMeta {
    /// La ruta completa del archivo `.trhn`. La elige la app de cada plataforma, porque el
    /// núcleo no sabe dónde guarda los archivos cada sistema.
    pub(super) path: PathBuf,

    /// La llave que cifra y descifra el contenido.
    pub(super) vault_key: EncryptionKey,

    /// Los candados que protegen la bóveda.
    pub(super) vault_locks: Vec<VaultLock>,
}
