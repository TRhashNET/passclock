//! # Uso
//!
//! ¿Cómo empieza un archivo de bóveda?
//!
//! Empieza por la cabecera: 6 bytes escritos a mano, sin pasar por CBOR, con la marca de
//! passclock y la versión del formato. Van a mano para que su sitio y su tamaño no cambien nunca,
//! pase lo que pase con la librería que convierte el cuerpo.

use crate::vault::StorageError;

/// # Uso
///
/// ¿Cómo sabe passclock que un archivo es una bóveda suya?
///
/// Porque empieza por estos 4 bytes, las letras `TRHN`. Son iguales en todas las bóvedas y no
/// cambian nunca.
const MAGIC: &[u8; 4] = b"TRHN";

/// # Uso
///
/// ¿Con qué reglas se escribió el cuerpo del archivo?
///
/// Lo dice este número, que va justo después de la marca. Sube en 1 cada vez que cambia lo que
/// se guarda.
const FORMAT_VERSION: u16 = 1;

/// # Uso
///
/// ¿Cuántos bytes ocupa la cabecera?
///
/// Seis: los 4 de la marca y los 2 de la versión. Es lo primero que se lee de un archivo, antes
/// de saber cómo leer el resto.
pub(super) const HEADER_LEN: usize = 6;

/// # Uso
///
/// ¿Qué dice la cabecera de un archivo de bóveda?
///
/// Dice con qué versión del formato se escribió el cuerpo. La marca no se guarda en este struct
/// porque es la misma en todas las bóvedas.
pub(super) struct FileHeader {
    /// La versión del formato con la que se escribió el cuerpo.
    format_version: u16,
}

impl FileHeader {
    /// # Uso
    ///
    /// ¿Qué cabecera lleva una bóveda que se guarda ahora?
    ///
    /// La de la versión actual del formato, porque al guardar passclock escribe siempre con las
    /// reglas de su propia versión.
    ///
    /// # Return
    ///
    /// La cabecera con la versión actual del formato.
    pub(super) fn new() -> Self {
        Self {
            format_version: FORMAT_VERSION,
        }
    }

    /// # Uso
    ///
    /// ¿Cómo se escribe la cabecera en el archivo?
    ///
    /// Se escribe a mano, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se escribe la marca, `TRHN`.
    /// 2. Se escribe la versión del formato en 2 bytes, con el byte menos significativo primero
    ///    (little-endian).
    ///
    /// # Return
    ///
    /// Los 6 bytes de la cabecera.
    pub(super) fn to_bytes(&self) -> Vec<u8> {
        // 1. La marca.
        let mut bytes: Vec<u8> = Vec::new();
        bytes.extend_from_slice(MAGIC);

        // 2. La versión del formato.
        bytes.extend_from_slice(&self.format_version.to_le_bytes());

        bytes
    }

    /// # Uso
    ///
    /// ¿Cómo se lee la cabecera de un archivo, y cómo se sabe si esta app puede abrirlo?
    ///
    /// Se lee a mano, al revés que en `to_bytes`, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se comprueba que los 4 primeros bytes son la marca, `TRHN`.
    /// 2. Se lee la versión del formato en los 2 bytes siguientes, con el byte menos
    ///    significativo primero (little-endian).
    /// 3. Se rechaza la versión 0, que passclock no escribe nunca porque empieza a contar en 1.
    /// 4. Se rechaza una versión más nueva que la de esta app, porque no sabría leer su cuerpo.
    ///
    /// Así, un `FileHeader` solo existe si su versión es una que esta app sabe leer.
    ///
    /// # Parámetros
    ///
    /// - `bytes`: los 6 primeros bytes del archivo.
    ///
    /// # Errores
    ///
    /// - [`StorageError::InvalidFile`] si la marca no es `TRHN` o la versión es 0.
    /// - [`StorageError::IncompatibleVersion`] si la versión es más nueva que la de esta app.
    ///
    /// # Return
    ///
    /// La cabecera leída, con una versión que esta app sabe leer.
    pub(super) fn from_bytes(bytes: &[u8; HEADER_LEN]) -> Result<Self, StorageError> {
        // 1. La marca: los 4 primeros bytes.
        let magic: &[u8] = &bytes[0..4];
        if magic != MAGIC {
            return Err(StorageError::InvalidFile);
        }

        // 2. La versión: los 2 bytes siguientes.
        let version_bytes: [u8; 2] = [bytes[4], bytes[5]];
        let format_version: u16 = u16::from_le_bytes(version_bytes);

        // 3. La versión 0 no existe.
        if format_version == 0 {
            return Err(StorageError::InvalidFile);
        }

        // 4. Una versión más nueva que la de esta app no se sabe leer.
        if format_version > FORMAT_VERSION {
            return Err(StorageError::IncompatibleVersion);
        }

        Ok(Self { format_version })
    }
}
