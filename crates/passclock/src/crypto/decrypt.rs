//! # Uso
//!
//! ¿Cómo se descifra un bloque que salió de `encrypt`? Con la función de este módulo, que separa
//! el nonce, comprueba el sello y devuelve los datos en claro.

use chacha20poly1305::{AeadInOut, KeyInit, Tag, XChaCha20Poly1305, XNonce};
use zeroize::Zeroizing;

use super::encrypted_data::EncryptedData;
use super::error::CryptoError;

/// # Uso
///
/// ¿Cómo se recuperan unos datos cifrados con `encrypt`? Con esta función: separa el nonce que va
/// delante del bloque, comprueba con la etiqueta que nada se haya tocado y, solo si cuadra,
/// devuelve los datos en claro. Si algo no cuadra, falla sin decir qué, para no dar pistas a quien
/// prueba llaves o modifica el archivo.
///
/// # Parámetros
///
/// - `key`: la llave de 32 bytes con la que se cifró el bloque. Se presta, como en `encrypt`.
/// - `encrypted_data`: el bloque que devolvió `encrypt`: el nonce, los datos cifrados y la etiqueta.
///
/// # Errores
///
/// - [`CryptoError::DecryptionFailed`] si la llave no es la correcta, o si el bloque está
///   incompleto o alguien lo modificó.
///
/// # Return
///
/// Los datos en claro, dentro de un [`Zeroizing`], que los borra de la memoria al soltarse.
pub(super) fn decrypt(
    key: &[u8; 32],
    encrypted_data: &EncryptedData,
) -> Result<Zeroizing<Vec<u8>>, CryptoError> {
    // 1. Crear el cifrador con la llave, igual que al cifrar. También borra su copia al soltarse.
    let cipher: XChaCha20Poly1305 = XChaCha20Poly1305::new(key.into());

    // 2. Ver el nonce y la etiqueta con los tipos del crate, sin copiarlos.
    let nonce: &XNonce = encrypted_data.nonce().into();
    let tag: &Tag = encrypted_data.tag().into();

    // 3. Copiar los datos cifrados a la salida, ya dentro de un Zeroizing. El descifrado los
    //    reemplaza ahí mismo por los datos en claro, que se borran de la memoria al soltarse.
    let mut plaintext: Zeroizing<Vec<u8>> = Zeroizing::new(encrypted_data.ciphertext().to_vec());

    // 4. Comprobar la etiqueta y, solo si cuadra, descifrar encima de la copia. El crate compara
    //    la etiqueta en tiempo constante, y si no cuadra no descifra nada.
    match cipher.decrypt_inout_detached(nonce, &[], plaintext.as_mut_slice().into(), tag) {
        Ok(()) => {}
        Err(_) => return Err(CryptoError::DecryptionFailed),
    }

    // 5. Devolver los datos en claro.
    Ok(plaintext)
}
