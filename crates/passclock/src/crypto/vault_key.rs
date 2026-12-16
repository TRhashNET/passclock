//! # Uso
//!
//! ¿Qué llave cifra los elementos de la bóveda? La de este módulo: 32 bytes al azar, que se
//! generan una sola vez al crear la bóveda. Nunca se guarda en claro: cada cerradura guarda una
//! copia cifrada.
use zeroize::Zeroizing;

use super::error::CryptoError;

/// # Uso
///
/// ¿Dónde vive la llave de la bóveda mientras está abierta? En este tipo, que la guarda en la RAM
/// y la borra al soltarse. No implementa `Debug`, para que no se pueda imprimir ni por descuido.
pub(super) struct VaultKey {
    /// Los 32 bytes de la llave.
    bytes: Zeroizing<[u8; 32]>,
}

impl VaultKey {
    /// # Uso
    ///
    /// ¿Cómo nace la llave de una bóveda nueva? Con esta función, que pide 32 bytes al azar al
    /// sistema operativo. Se llama una sola vez, al crear la bóveda.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar.
    ///
    /// # Return
    ///
    /// La llave nueva.
    pub(super) fn generate() -> Result<Self, CryptoError> {
        // 1. Reservar 32 ceros que se borran al soltarse.
        let mut bytes: Zeroizing<[u8; 32]> = Zeroizing::new([0u8; 32]);

        // 2. Llenarlos al azar, escribiendo directamente dentro del Zeroizing, sin copias fuera.
        getrandom::fill(bytes.as_mut_slice())?;

        // 3. Devolver la llave.
        Ok(Self { bytes })
    }

    /// # Uso
    ///
    /// ¿Cómo se recupera la llave de la bóveda al abrir una cerradura?
    ///
    /// Al abrir una cerradura, lo que sale de descifrarla son bytes sueltos. Esta función comprueba
    /// que miden 32 bytes y los copia directamente dentro de una llave nueva, sin dejar copias
    /// fuera de ella.
    ///
    /// # Parámetros
    ///
    /// - `bytes`: los bytes descifrados de la cerradura. Se prestan, y borrarlos es trabajo de su
    ///   dueño.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::InvalidVaultKey`] si los bytes no miden 32.
    ///
    /// # Return
    ///
    /// La llave de la bóveda.
    pub(super) fn from_bytes(bytes: &[u8]) -> Result<Self, CryptoError> {
        // 1. Comprobar que miden 32 bytes, lo que mide una llave de la bóveda.
        if bytes.len() != 32 {
            return Err(CryptoError::InvalidVaultKey);
        }

        // 2. Reservar 32 ceros que se borran al soltarse.
        let mut key: Zeroizing<[u8; 32]> = Zeroizing::new([0u8; 32]);

        // 3. Copiar los bytes dentro del Zeroizing.
        key.copy_from_slice(bytes);

        // 4. Devolver la llave.
        Ok(Self { bytes: key })
    }

    /// # Uso
    ///
    /// ¿Cómo se usa la llave sin sacarla de su sitio? Con esta función, que la presta: para
    /// cifrarla dentro de una cerradura, o para cifrar y descifrar los elementos.
    ///
    /// # Return
    ///
    /// Los 32 bytes de la llave, prestados.
    pub(super) fn expose(&self) -> &[u8; 32] {
        &self.bytes
    }
}
