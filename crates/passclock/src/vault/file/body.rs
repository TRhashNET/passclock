//! # Uso
//!
//! ¿Qué va en el archivo después de la cabecera?
//!
//! El cuerpo: los candados de la bóveda y su contenido cifrado, juntos en CBOR. Este módulo
//! describe su forma, para que serde pueda convertirlo en bytes.

use serde::{Deserialize, Serialize};

use crate::crypto::EncryptedData;
use crate::vault::VaultLock;

/// # Uso
///
/// ¿Qué es el cuerpo del archivo de una bóveda?
///
/// Es la bóveda cerrada, tal como queda escrita en el disco después de la cabecera: sus candados,
/// en claro, y su contenido, cifrado. Es la forma que toma el `Vault` en el disco, pero no es lo
/// mismo: el `Vault` es la bóveda abierta en la RAM, con la llave y el contenido en claro, y el
/// cuerpo no tiene ninguna de las dos cosas. Tenerlos separados deja que cada uno cambie por su
/// lado: el `Vault` puede ganar algo que solo vive en la RAM sin tocar el archivo, y el formato
/// puede subir de versión sin que el `Vault` se entere.
#[derive(Serialize, Deserialize)]
pub(super) struct FileBody {
    /// Los candados de la bóveda: cada uno guarda una copia cifrada de la llave.
    pub(super) vault_locks: Vec<VaultLock>,

    /// El contenido de la bóveda, cifrado entero con su llave.
    pub(super) data: EncryptedData,
}
