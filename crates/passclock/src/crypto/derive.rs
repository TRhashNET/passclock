//! # Uso
//!
//! ¿Cómo se saca una llave de la contraseña maestra? Con la función de este módulo, que la deriva
//! con Argon2id y la sal de su caja. Es lenta a propósito, para que cada intento de adivinar la
//! maestra salga caro. Su resultado todavía no abre la caja: después pasa por el chip del aparato.

use argon2::{Algorithm, Argon2, Block, Params, Version};
use zeroize::Zeroizing;

use crate::secret::MasterPassword;

use super::error::CryptoError;

/// # Uso
///
/// ¿Cuánta memoria recorre Argon2id? 64 MiB, expresados en KiB, que es como los pide el crate.
/// Es la segunda opción recomendada del RFC 9106, la que cabe en un móvil.
const MEMORY_KIB: u32 = 65_536;

/// # Uso
///
/// ¿Cuántas veces recorre Argon2id esa memoria? Tres pasadas, como pide la misma opción del
/// RFC 9106.
const PASSES: u32 = 3;

/// # Uso
///
/// ¿En cuántos carriles se reparte la memoria? En cuatro, como pide la misma opción del RFC 9106.
/// Cambiar el número de carriles cambia la llave que sale.
const LANES: u32 = 4;

/// # Uso
///
/// ¿Cuánto mide la llave que sale? 32 bytes, lo que mide la llave de XChaCha20-Poly1305.
const KEY_LEN: usize = 32;

/// # Uso
///
/// ¿Cómo se convierte la contraseña maestra en una llave? Con esta función: la deriva con
/// Argon2id, con la sal de su caja y los ajustes fijos de la decisión 0009 (64 MiB de memoria,
/// 3 pasadas y 4 carriles). Es lenta a propósito, con el objetivo de tardar alrededor de un
/// segundo, para que cada intento de adivinar la maestra salga caro.
///
/// La memoria de trabajo la reserva esta función, y no el crate, para poder borrarla al terminar:
/// en ella queda lo necesario para recalcular la llave sin conocer la maestra.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra, ya preparada.
/// - `salt`: los 16 bytes al azar de la caja de la maestra. No son secretos, pero tienen que ser
///   los mismos con los que se creó la caja, o la llave saldrá distinta.
///
/// # Errores
///
/// - [`CryptoError::KeyDerivationFailed`] si un ajuste está fuera de rango o si la maestra pasa de
///   4 GiB. Con los ajustes fijos de passclock no debería ocurrir nunca.
///
/// # Return
///
/// - [`Key`] : Zeroizing<[u8; 32]>  Los 32 bytes que calcula Argon2id.
pub(super) fn derive_master_key(
    master_password: &MasterPassword,
    salt: &[u8; 16],
) -> Result<Zeroizing<[u8; KEY_LEN]>, CryptoError> {
    // 1. Fijar los ajustes de Argon2id, que son fijos en passclock y no se pueden cambiar. Si alguno está fuera de
    // rango, es un fallo del programa, no de la persona.
    // Devuelve un Result y con el `?` lo convierte en CryptoError::KeyDerivationFailed
    let params: Params = Params::new(MEMORY_KIB, PASSES, LANES, Some(KEY_LEN))?;

    // 2. Reservar la pizarra: los 64 MiB, a cero y dentro de Zeroizing, para que se borren al
    //    salir de la función. Se reserva de una vez y no crece, así que no deja copias al crecer.
    // Conteo de bloques: 64 MiB / 1024 bytes = 65536 bloques de 1024 bytes cada uno.
    let block_count: usize = params.block_count();
    let mut memory: Zeroizing<Vec<Block>> = Zeroizing::new(vec![Block::default(); block_count]);

    // 3. Crear el objeto Argon2id con los ajustes fijos.
    // Se usa la version 1.3, que es la que recomienda el RFC 9106.
    let argon2: Argon2 = Argon2::new(Algorithm::Argon2id, Version::V0x13, params);

    // 4. Reservar el espacio para la llave de 32 bytes, dentro de un Zeroizing: si algo falla,
    //    se borra al salir de la función; si no, se borra cuando quien la recibe termine de usarla.
    let mut key: Zeroizing<[u8; KEY_LEN]> = Zeroizing::new([0u8; KEY_LEN]);

    // 5. Calcular: Argon2id llena la pizarra a partir de la maestra y la sal, y escribe la llave
    //    en `key`. Es el paso lento a propósito.
    let password_bytes: &[u8] = master_password.expose().as_bytes();
    let output: &mut [u8] = key.as_mut_slice();
    let blocks: &mut [Block] = memory.as_mut_slice();
    argon2.hash_password_into_with_memory(password_bytes, salt, output, blocks)?;

    // 6. Devolver la llave derivada, dentro de un Zeroizing.
    Ok(key)
}
