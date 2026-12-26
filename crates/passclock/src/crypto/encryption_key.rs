//! # Uso
//!
//! ¿Con qué llave se cifra y se descifra en passclock?
//!
//! Con la de este módulo: 32 bytes que se borran de la memoria al soltarse. passclock la usa en
//! dos papeles:
//!
//! - La llave de la bóveda (`vault_key`) cifra su contenido. Son 32 bytes al azar que se generan
//!   una sola vez, al crear la bóveda, y nunca se guardan en claro.
//! - La llave de cada candado (`lock_key`) cifra una copia de la llave de la bóveda. Sale de la
//!   credencial del candado, como la contraseña maestra, y no se guarda nunca: se calcula cada
//!   vez que se abre el candado.
use zeroize::Zeroizing;

use super::decrypt::decrypt;
use super::encrypt::encrypt;
use super::encrypted_data::EncryptedData;

use super::error::CryptoError;

/// # Uso
///
/// ¿Dónde vive una llave mientras se usa?
///
/// En este tipo, que la guarda en la RAM y la borra al soltarse. No implementa `Debug`, para que
/// no se pueda imprimir ni por descuido.
pub(crate) struct EncryptionKey {
    /// Los 32 bytes de la llave. Solo se pueden leer dentro de `crypto`: `derive_chip_key` los
    /// necesita para entregárselos al chip.
    pub(super) bytes: Zeroizing<[u8; 32]>,
}

impl EncryptionKey {
    /// # Uso
    ///
    /// ¿Cómo se convierte en llave un bloque de 32 bytes que ya está protegido?
    ///
    /// Se guarda tal cual, sin copiarlo: los bytes ya vienen dentro de un `Zeroizing`, así que
    /// siguen borrándose de la memoria al soltarse. La usan `derive_argon_key`, `derive_chip_key` y
    /// los candados que consiguen sus 32 bytes por otro camino.
    ///
    /// # Parámetros
    ///
    /// - `bytes`: los 32 bytes de la llave, dentro de un `Zeroizing`. Se entregan por valor.
    ///
    /// # Return
    ///
    /// La llave.
    pub(crate) fn new(bytes: Zeroizing<[u8; 32]>) -> Self {
        Self { bytes }
    }

    /// # Uso
    ///
    /// ¿Cómo nace la llave de una bóveda nueva?
    ///
    /// Se piden 32 bytes al azar al sistema operativo. Se llama una sola vez, al crear la bóveda.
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
    /// ¿Cómo se cifran unos datos con esta llave?
    ///
    /// Se cifran por dentro, con XChaCha20-Poly1305, y quien llama recibe el bloque cifrado sin
    /// ver nunca los 32 bytes de la llave. Así cifra la bóveda su contenido. Para cifrar otra
    /// llave está `encrypt_key`.
    ///
    /// # Parámetros
    ///
    /// - `data`: los datos en claro que se van a cifrar. Se prestan, y borrarlos es trabajo de su
    ///   dueño.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para el
    ///   nonce.
    /// - [`CryptoError::DataTooLong`] si los datos pasan de 256 GiB.
    ///
    /// # Return
    ///
    /// El bloque cifrado, listo para guardarse.
    pub(crate) fn encrypt_data(&self, data: &[u8]) -> Result<EncryptedData, CryptoError> {
        encrypt(data, &self.bytes)
    }

    /// # Uso
    ///
    /// ¿Cómo se descifran unos datos que se cifraron con esta llave?
    ///
    /// Se descifran por dentro, igual que `encrypt_data` los cifró, y quien llama recibe los datos
    /// en claro sin ver nunca los 32 bytes de la llave.
    ///
    /// # Parámetros
    ///
    /// - `encrypted_data`: el bloque que devolvió `encrypt_data` con esta misma llave.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::DecryptionFailed`] si el bloque no se cifró con esta llave, o si alguien
    ///   lo modificó.
    ///
    /// # Return
    ///
    /// Los datos en claro, dentro de un [`Zeroizing`], que los borra de la memoria al soltarse.
    pub(crate) fn decrypt_data(
        &self,
        encrypted_data: &EncryptedData,
    ) -> Result<Zeroizing<Vec<u8>>, CryptoError> {
        decrypt(encrypted_data, &self.bytes)
    }

    /// # Uso
    ///
    /// ¿Cómo se cifra una llave con otra?
    ///
    /// Los 32 bytes de la llave que se cifra se leen por dentro, sin que salgan de `crypto`. Así
    /// guarda cada candado su copia de la llave de la bóveda: la cifra con la llave del candado.
    ///
    /// # Parámetros
    ///
    /// - `key`: la llave que se va a cifrar. Se presta, y sigue siendo de quien llama.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para el
    ///   nonce.
    ///
    /// # Return
    ///
    /// La llave cifrada, lista para guardarse.
    pub(crate) fn encrypt_key(&self, key: &EncryptionKey) -> Result<EncryptedData, CryptoError> {
        encrypt(key.bytes.as_slice(), &self.bytes)
    }

    /// # Uso
    ///
    /// ¿Cómo se recupera una llave que se cifró con `encrypt_key`?
    ///
    /// Se descifra con esta llave y los bytes que salen se convierten directamente en otra llave,
    /// sin que salgan de `crypto`.
    ///
    /// # Parámetros
    ///
    /// - `encrypted_key`: el bloque que devolvió `encrypt_key` con esta misma llave.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::DecryptionFailed`] si el bloque no se cifró con esta llave, o si alguien
    ///   lo modificó.
    /// - [`CryptoError::InvalidKey`] si lo descifrado no mide 32 bytes. No debería ocurrir nunca:
    ///   es un fallo del programa.
    ///
    /// # Return
    ///
    /// La llave descifrada.
    pub(crate) fn decrypt_key(
        &self,
        encrypted_key: &EncryptedData,
    ) -> Result<EncryptionKey, CryptoError> {
        // 1. Descifrar los bytes de la llave. Quedan dentro de un Zeroizing, que los borra al
        //    soltarse.
        let key_bytes: Zeroizing<Vec<u8>> = decrypt(encrypted_key, &self.bytes)?;

        // 2. Convertirlos en llave y devolverla.
        EncryptionKey::from_bytes(&key_bytes)
    }

    /// # Uso
    ///
    /// ¿Cómo se convierten en llave los bytes que salen de descifrar una llave?
    ///
    /// El descifrado devuelve bytes sueltos. Primero se comprueba que miden 32 y luego se copian
    /// directamente dentro de una llave nueva, sin dejar copias fuera de ella. Solo la usa
    /// `decrypt_key`.
    ///
    /// # Parámetros
    ///
    /// - `bytes`: los bytes descifrados. Se prestan, y borrarlos es trabajo de su dueño.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::InvalidKey`] si los bytes no miden 32.
    ///
    /// # Return
    ///
    /// La llave.
    fn from_bytes(bytes: &[u8]) -> Result<Self, CryptoError> {
        // 1. Comprobar que miden 32 bytes, lo que mide una llave.
        if bytes.len() != 32 {
            return Err(CryptoError::InvalidKey);
        }

        // 2. Reservar 32 ceros que se borran al soltarse.
        let mut key: Zeroizing<[u8; 32]> = Zeroizing::new([0u8; 32]);

        // 3. Copiar los bytes dentro del Zeroizing.
        key.copy_from_slice(bytes);

        // 4. Devolver la llave.
        Ok(Self { bytes: key })
    }
}
