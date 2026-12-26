//! # Uso
//!
//! ¿Cómo se saca una llave de la contraseña maestra?
//!
//! Se deriva con Argon2id, con la sal y los ajustes que guarda su candado. Es lenta a propósito,
//! para que cada intento de adivinar la contraseña maestra salga caro. La llave que sale todavía no
//! abre el candado: antes tiene que pasar por el chip del aparato, en `device_chip`.

use argon2::{Algorithm, Argon2, Block, Params, Version};
use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

use crate::secret::MasterPassword;

use super::encryption_key::EncryptionKey;
use super::error::CryptoError;

//?  ------------------------------------------------
//? | TOPES DE LOS AJUSTES QUE SE LEEN DEL ARCHIVO   |
//?  ------------------------------------------------

/// # Uso
///
/// ¿Cuánta memoria, como mucho, se acepta en los ajustes de un candado?
///
/// 1 GiB, expresado en KiB: dieciséis veces la de un candado nuevo. Deja margen para subir los
/// ajustes en el futuro, y evita que un archivo dañado pida más memoria de la que tiene el
/// aparato.
const MAX_MEMORY_KIB: u32 = 1_048_576;

/// # Uso
///
/// ¿Cuántas pasadas, como mucho, se aceptan?
///
/// Diez, más del triple que en un candado nuevo. Evita que un archivo dañado deje la app
/// calculando durante horas.
const MAX_PASSES: u32 = 10;

/// # Uso
///
/// ¿Cuántos carriles, como mucho, se aceptan?
///
/// Dieciséis, cuatro veces los de un candado nuevo.
const MAX_LANES: u32 = 16;

//?  ------------------------------------------------
//? | CONFIGURACIÓN RECOMENDADA DE ARGON2ID RFC 9106 |
//?  ------------------------------------------------

/// # Uso
///
/// ¿Cuánta memoria recorre Argon2id en un candado nuevo?
///
/// 64 MiB, expresados en KiB, que es como los pide el crate. Es la segunda opción recomendada del
/// RFC 9106, la que cabe en un móvil.
const MEMORY_KIB: u32 = 65_536;

/// # Uso
///
/// ¿Cuántas veces recorre Argon2id esa memoria en un candado nuevo?
///
/// Tres pasadas, como pide la misma opción del RFC 9106.
const PASSES: u32 = 3;

/// # Uso
///
/// ¿En cuántos carriles se reparte la memoria en un candado nuevo?
///
/// En cuatro, como pide la misma opción del RFC 9106. Cambiar el número de carriles cambia la
/// llave que sale.
const LANES: u32 = 4;

/// # Uso
///
/// ¿Cuánto mide la llave que sale?
///
/// 32 bytes, lo que mide la llave de XChaCha20-Poly1305 y lo que guarda una `EncryptionKey`. Si
/// este número cambiara, `derive_argon_key` dejaría de compilar, porque `EncryptionKey::new` solo
/// acepta 32 bytes.
const KEY_LEN: usize = 32;

/// # Uso
///
/// ¿Con qué ajustes se pasa la contraseña maestra por Argon2id?
///
/// Con los que guarda este struct. Cada candado de contraseña maestra guarda los suyos, para que
/// se puedan subir en el futuro sin que dejen de abrir los candados creados con los de antes.
#[derive(Clone, Serialize, Deserialize)]
pub(crate) struct Argon2idSettings {
    /// La memoria que recorre Argon2id, en KiB.
    memory_kib: u32,

    /// Cuántas veces recorre Argon2id esa memoria.
    passes: u32,

    /// En cuántos carriles se reparte la memoria.
    lanes: u32,
}

impl Default for Argon2idSettings {
    /// # Uso
    ///
    /// ¿Con qué ajustes se crea un candado nuevo de contraseña maestra?
    ///
    /// Con los de la decisión 0009: 64 MiB de memoria, 3 pasadas y 4 carriles. Si algún día se
    /// suben, solo cambian los candados que se creen desde entonces.
    ///
    /// # Return
    ///
    /// Los ajustes para un candado nuevo.
    fn default() -> Self {
        Self {
            memory_kib: MEMORY_KIB,
            passes: PASSES,
            lanes: LANES,
        }
    }
}

/// # Uso
///
/// ¿Cómo se convierte la contraseña maestra en una llave?
///
/// Se deriva con Argon2id, con la sal y los ajustes que guarda su candado. Es lenta a propósito,
/// con el objetivo de tardar alrededor de un segundo, para que cada intento de adivinar la
/// contraseña maestra salga caro.
///
/// La memoria de trabajo la reserva esta función, y no el crate, para poder borrarla al terminar:
/// en ella queda lo necesario para recalcular la llave sin conocer la contraseña maestra.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra, ya preparada.
/// - `salt`: los 16 bytes al azar del candado de contraseña maestra. No son secretos, pero tienen
///   que ser los mismos con los que se creó el candado, o la llave saldrá distinta.
/// - `settings`: los ajustes de Argon2id del candado. Igual que la sal, tienen que ser los mismos
///   con los que se creó.
///
/// # Errores
///
/// - [`CryptoError::KeyDerivationFailed`] si un ajuste está por debajo del mínimo de Argon2id o si
///   la contraseña maestra pasa de 4 GiB.
/// - [`CryptoError::SettingsTooHigh`] si algún ajuste pasa del tope que acepta passclock.
///
/// # Return
///
/// La llave derivada, que se borra de la memoria al soltarse. No es la del candado: esa sale de
/// pasar esta por el chip, con `derive_chip_key`.
pub(crate) fn derive_argon_key(
    master_password: &MasterPassword,
    salt: &[u8; 16],
    settings: &Argon2idSettings,
) -> Result<EncryptionKey, CryptoError> {
    // 1. Comprobar que los ajustes no pasan de los topes, antes de reservar memoria o calcular
    //    nada: un archivo dañado podría pedir más memoria de la que tiene el aparato.
    if settings.memory_kib > MAX_MEMORY_KIB
        || settings.passes > MAX_PASSES
        || settings.lanes > MAX_LANES
    {
        return Err(CryptoError::SettingsTooHigh);
    }

    // 2. Preparar los ajustes de Argon2id de este candado. Si alguno está por debajo del mínimo
    //    de Argon2id, devuelve un error, y el `?` lo convierte en CryptoError::KeyDerivationFailed.
    let params: Params = Params::new(
        settings.memory_kib,
        settings.passes,
        settings.lanes,
        Some(KEY_LEN),
    )?;

    // 3. Reservar la pizarra: la memoria que piden los ajustes, a cero y dentro de Zeroizing, para
    //    que se borre al salir de la función. Se reserva de una vez y no crece, así que no deja
    //    copias al crecer. Se cuenta en bloques de 1024 bytes: con los ajustes de un candado
    //    nuevo, 64 MiB / 1024 bytes = 65536 bloques.
    let block_count: usize = params.block_count();
    let mut memory: Zeroizing<Vec<Block>> = Zeroizing::new(vec![Block::default(); block_count]);

    // 4. Crear el objeto Argon2id con los ajustes del candado. Se usa la versión 1.3, que es la
    //    que recomienda el RFC 9106.
    let argon2: Argon2 = Argon2::new(Algorithm::Argon2id, Version::V0x13, params);

    // 5. Reservar el espacio para la llave de 32 bytes, dentro de un Zeroizing: si algo falla,
    //    se borra al salir de la función; si no, se borra cuando quien la recibe termine de usarla.
    let mut key: Zeroizing<[u8; KEY_LEN]> = Zeroizing::new([0u8; KEY_LEN]);

    // 6. Calcular: Argon2id llena la pizarra a partir de la contraseña maestra y la sal, y
    //    escribe la llave en `key`. Es el paso lento a propósito.
    let password_bytes: &[u8] = master_password.expose().as_bytes();
    let output: &mut [u8] = key.as_mut_slice();
    let blocks: &mut [Block] = memory.as_mut_slice();
    argon2.hash_password_into_with_memory(password_bytes, salt, output, blocks)?;

    // 7. Devolver la llave derivada.
    Ok(EncryptionKey::new(key))
}
