//! # Uso
//!
//! ¿Cómo se distinguen los bytes cifrados de los que están en claro?
//!
//! Con el tipo de este módulo, que es lo que devuelve `encrypt` y lo único que acepta `decrypt`.
//! Así, pasar datos en claro donde se esperan cifrados, o al revés, no compila.

use serde::{Deserialize, Serialize};

/// # Uso
///
/// ¿Qué es un bloque de datos cifrados?
///
/// Lo que devuelve `encrypt`: el nonce, los datos cifrados y la etiqueta, cada uno en su campo. Envolverlos en un tipo propio impide confundirlos con
/// bytes en claro. Puede imprimirse con `Debug`: lo cifrado no es secreto.
#[derive(Clone, Debug, Serialize, Deserialize)]
pub(crate) struct EncryptedData {
    /// El nonce con el que se cifraron los datos, de 24 bytes.
    #[serde(with = "serde_bytes")]
    nonce: [u8; 24],

    /// Los datos cifrados, del mismo tamaño que los datos en claro.
    #[serde(with = "serde_bytes")]
    ciphertext: Vec<u8>,

    /// La etiqueta de 16 bytes que delata cualquier cambio en el bloque.
    #[serde(with = "serde_bytes")]
    tag: [u8; 16],
}

impl EncryptedData {
    /// # Uso
    ///
    /// ¿Cómo se arma un bloque cifrado?
    ///
    /// Se juntan sus tres partes. Solo la llama `encrypt`, con las que acaba de calcular; el
    /// bloque que se lee del archivo de la bóveda lo arma serde.
    ///
    /// # Parámetros
    ///
    /// - `nonce`: el nonce con el que se cifraron los datos.
    /// - `ciphertext`: los datos cifrados.
    /// - `tag`: la etiqueta que calculó el cifrado.
    ///
    /// # Return
    ///
    /// El bloque cifrado, con sus tres partes.
    pub(super) fn new(nonce: [u8; 24], ciphertext: Vec<u8>, tag: [u8; 16]) -> Self {
        Self {
            nonce,
            ciphertext,
            tag,
        }
    }

    /// # Uso
    ///
    /// ¿Con qué nonce se cifraron los datos?
    ///
    /// Esta función lo presta, para descifrarlos.
    ///
    /// # Return
    ///
    /// El nonce, prestado.
    pub(super) fn nonce(&self) -> &[u8; 24] {
        &self.nonce
    }

    /// # Uso
    ///
    /// ¿Cuáles son los datos cifrados?
    ///
    /// Esta función los presta sin copiarlos.
    ///
    /// # Return
    ///
    /// Los datos cifrados, prestados.
    pub(super) fn ciphertext(&self) -> &[u8] {
        &self.ciphertext
    }

    /// # Uso
    ///
    /// ¿Con qué etiqueta se comprueba que nadie tocó los datos?
    ///
    /// Esta función la presta, para descifrarlos.
    ///
    /// # Return
    ///
    /// La etiqueta, prestada.
    pub(super) fn tag(&self) -> &[u8; 16] {
        &self.tag
    }
}
