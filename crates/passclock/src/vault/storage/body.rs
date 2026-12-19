//! # Uso
//!
//! ¿Qué va en el archivo después de la cabecera?
//!
//! El cuerpo: las cerraduras de la bóveda y su contenido cifrado, juntos en CBOR. Este módulo
//! describe su forma, para que serde pueda convertirlo en bytes.

use serde::{Deserialize, Serialize};

use crate::crypto::{EncryptedData, VaultLock};

/// # Uso
///
/// ¿Qué es el cuerpo del archivo de una bóveda?
///
/// Es la bóveda tal como queda escrita en el disco después de la cabecera: sus cerraduras, en
/// claro, y su contenido, cifrado. No es lo mismo que el `Vault`, que es la bóveda abierta en la
/// RAM, con la llave y el contenido en claro; el cuerpo no tiene ninguna de las dos cosas.
/// Tenerlos separados deja que cada uno cambie por su lado: el `Vault` puede ganar algo que solo
/// vive en la RAM sin tocar el archivo, y el formato puede subir de versión sin que el `Vault`
/// se entere.
#[derive(Serialize, Deserialize)]
pub(super) struct FileBody {
    /// Las cerraduras de la bóveda: cada una guarda una copia cifrada de la llave.
    pub(super) vault_locks: Vec<VaultLock>,

    /// El contenido de la bóveda, cifrado con su llave.
    pub(super) data: EncryptedData,
}
