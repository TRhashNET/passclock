//! # Uso
//!
//! ¿Qué llave cifra el contenido de la bóveda? La de este módulo: 32 bytes al azar, que se
//! generan una sola vez al crear la bóveda. Nunca se guarda en claro: cada cerradura guarda una
//! copia cifrada.
use zeroize::Zeroizing;

use super::decrypt::decrypt;
use super::encrypt::encrypt;
use super::encrypted_data::EncryptedData;

use super::error::CryptoError;

/// # Uso
///
/// ¿Dónde vive la llave de la bóveda mientras está abierta? En este tipo, que la guarda en la RAM
/// y la borra al soltarse. No implementa `Debug`, para que no se pueda imprimir ni por descuido.
pub(crate) struct VaultKey {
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
    pub(crate) fn generate() -> Result<Self, CryptoError> {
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
    /// ¿Cómo se guarda la llave dentro de una cerradura? Con esta función, que la presta a las
    /// cerraduras para que la cifren con su propia llave. Solo se usa dentro de `crypto`: el resto
    /// del núcleo cifra con `lock`, sin ver los bytes de la llave.
    ///
    /// # Return
    ///
    /// Los 32 bytes de la llave, prestados.
    pub(super) fn expose(&self) -> &[u8; 32] {
        &self.bytes
    }

    /// # Uso
    ///
    /// ¿Cómo se bloquean datos con la llave de la bóveda sin sacarla de `crypto`?
    ///
    /// Con esta función, que los cifra por dentro con la llave. Quien la llama recibe el bloque
    /// cifrado y nunca ve los 32 bytes de la llave.
    ///
    /// # Parámetros
    ///
    /// - `data`: los datos en claro que se van a bloquear. Se prestan, y borrarlos es trabajo de
    ///   su dueño.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para el
    ///   nonce.
    /// - [`CryptoError::DataTooLong`] si los datos pasan de 256 GiB.
    ///
    /// # Return
    ///
    /// Los datos cifrados, listos para guardarse.
    pub(crate) fn lock(&self, data: &[u8]) -> Result<EncryptedData, CryptoError> {
        encrypt(&self.bytes, data)
    }

    /// # Uso
    ///
    /// ¿Cómo se desbloquean datos que se bloquearon con la llave de la bóveda?
    ///
    /// Se descifran por dentro con la llave, igual que `lock` los cifró. Quien la llama recibe los
    /// datos en claro y nunca ve los 32 bytes de la llave.
    ///
    /// # Parámetros
    ///
    /// - `encrypted_data`: los datos cifrados que devolvió `lock`.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::DecryptionFailed`] si los datos no se cifraron con esta llave, o si alguien
    ///   los modificó.
    ///
    /// # Return
    ///
    /// Los datos en claro, dentro de un [`Zeroizing`], que los borra de la memoria al soltarse.
    pub(crate) fn unlock(
        &self,
        encrypted_data: &EncryptedData,
    ) -> Result<Zeroizing<Vec<u8>>, CryptoError> {
        decrypt(&self.bytes, encrypted_data)
    }
}
