//! # Uso
//!
//! ¿Cómo se cifran unos datos?
//!
//! Con XChaCha20-Poly1305, en la función de este módulo, que devuelve por separado todo lo que
//! hace falta para descifrarlos. Solo la llama `EncryptionKey`, para que nadie cifre con unos
//! bytes sueltos.

use chacha20poly1305::aead::Generate;
use chacha20poly1305::{AeadInOut, KeyInit, Tag, XChaCha20Poly1305, XNonce};

use super::encrypted_data::EncryptedData;
use super::error::CryptoError;

/// # Uso
///
/// ¿Cómo se cifran unos datos para guardarlos?
///
/// Se cifran con la llave y con un nonce nuevo, elegido al azar en cada llamada, y se devuelve un
/// bloque con todo lo necesario para descifrarlos después: el nonce, los datos cifrados y la
/// etiqueta. El nonce se genera aquí dentro, y no lo pasa quien llama, para que nunca se repita
/// con la misma llave por un descuido.
///
/// El bloque tiene esta forma:
///
/// ```text
/// [ nonce: 24 bytes ][ datos cifrados: mismo tamaño que los datos ][ etiqueta: 16 bytes ]
/// ```
///
/// # Parámetros
///
/// - `data`: los datos que se van a cifrar, de cualquier tamaño.
/// - `key`: la llave de 32 bytes. Se presta para no dejar copias del secreto en la memoria;
///   borrarla al terminar es trabajo de su dueño.
///
/// # Errores
///
/// - [`CryptoError::OsError`] si el sistema operativo no pudo entregar bytes al azar para el
///   nonce.
/// - [`CryptoError::DataTooLong`] si los datos pasan de 256 GiB, el máximo que se puede cifrar con
///   un solo nonce.
///
/// # Return
///
/// El bloque cifrado: el nonce, los datos cifrados y la etiqueta que delata cualquier cambio.
pub(super) fn encrypt(data: &[u8], key: &[u8; 32]) -> Result<EncryptedData, CryptoError> {
    // 1. Crear el cifrador. Guarda su propia copia de la llave y la borra al terminar.
    let cipher: XChaCha20Poly1305 = XChaCha20Poly1305::new(key.into());

    // 2. Generar un nonce nuevo al azar.
    let nonce: XNonce = XNonce::try_generate()?;

    // 3. Copiar los datos a la salida. El cifrado los reemplaza ahí mismo, byte a byte, por los
    //    cifrados.
    let mut ciphertext: Vec<u8> = data.to_vec();

    // 4. Cifrar encima de la copia. La etiqueta sale aparte. El crate solo falla aquí si los datos
    //    pasan de 256 GiB, el máximo que se puede cifrar con un solo nonce.
    let tag: Tag =
        match cipher.encrypt_inout_detached(&nonce, &[], ciphertext.as_mut_slice().into()) {
            Ok(tag) => tag,
            Err(_) => return Err(CryptoError::DataTooLong),
        };

    // 5. Pasar el nonce y la etiqueta a arreglos normales, sin los tipos del crate.
    let nonce_bytes: [u8; 24] = nonce.into();
    let tag_bytes: [u8; 16] = tag.into();

    // 6. Devolver el bloque cifrado, con sus tres partes. Envolverlas en un tipo propio impide
    //    confundirlas con bytes en claro.
    Ok(EncryptedData::new(nonce_bytes, ciphertext, tag_bytes))
}
