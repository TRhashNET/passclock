//! Generador de contraseñas aleatorias.
//!
//! Las decisiones de diseño estan en `docs/decisiones/0001-fuente-de-aleatoriedad.md`.

mod error;

use crate::random;

pub use error::GeneratePasswordError;

/// Caracteres entre los que se eligen los de la contraseña
const CHARSET: &[u8] =
    b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()-_=+";

/// Los bytes desde este valor se descartan, para que ningún carácter salga más que otro. Es el
/// mayor múltiplo de `CHARSET.len()` que cabe en un byte: 228 con 76 caracteres.
const BYTE_LIMIT: usize = 256 - (256 % CHARSET.len());

/// Descartes seguidos que se toleran antes de dar por roto el generador del sistema operativo.
/// Con 76 caracteres se descarta 1 de cada 9 bytes, y un generador sano nunca llega a 100
/// descartes seguidos.
const MAX_REJECTIONS: usize = 100;

/// Longitud minima de una contraseña generada.
pub const MIN_PASSWORD_LENGTH: usize = 8;

/// Longitud maxima de una contraseña generada.
pub const MAX_PASSWORD_LENGTH: usize = 33;

/// Longitud que se usa cuando el usuario no elige ninguna.
pub const DEFAULT_PASSWORD_LENGTH: usize = 16;

/// Genera una contraseña de `length` caracteres, elegidos al azar de [`CHARSET`].
///
/// # Parameters
///
/// - `length`: Longitud de la contraseña a generar. Debe estar entre [`MIN_PASSWORD_LENGTH`] y [`MAX_PASSWORD_LENGTH`].
///
/// # Errors
///
/// - [`GeneratePasswordError::InvalidLength`] si `length` no está entre [`MIN_PASSWORD_LENGTH`] y [`MAX_PASSWORD_LENGTH`].
/// - [`GeneratePasswordError::OsError`] si el sistema operativo no puede entregar bytes aleatorios.
pub fn generate_password(length: usize) -> Result<String, GeneratePasswordError> {
    // Verificacion de longitud
    if !(MIN_PASSWORD_LENGTH..=MAX_PASSWORD_LENGTH).contains(&length) {
        return Err(GeneratePasswordError::InvalidLength(length));
    }

    // Contador de descartes seguidos, para detectar si el generador del sistema operativo parece roto.
    let mut rejections: usize = 0;

    // Se reserva la memoria de la contraseña, para que no se tenga que redimensionar mientras se va llenando.
    let mut password: String = String::with_capacity(length);

    while password.len() < length {
        // la forma primitiva de escribir esta sintaxis seria:
        // let byte: u8 = match random::byte() {
        //     Ok(b) => b,
        //     Err(e) => return Err(GeneratePasswordError::from(e)),
        // };
        let byte: u8 = random::byte()?;

        match char_from_byte(byte) {
            Some(character) => {
                rejections = 0;
                password.push(character);
            }
            None => {
                rejections += 1;
                if rejections >= MAX_REJECTIONS {
                    return Err(GeneratePasswordError::TooManyRejections);
                }
            }
        }
    }

    Ok(password)
}

/// Convierte un byte en un caracter de [`CHARSET`], o devuelve `None` si el byte no se puede usar.
fn char_from_byte(byte: u8) -> Option<char> {
    let value: usize = usize::from(byte);

    if value >= BYTE_LIMIT {
        return None;
    }
    Some(char::from(CHARSET[value % CHARSET.len()]))
}

#[cfg(test)]
mod tests {
    use std::collections::HashMap;

    use super::*;

    ///Verifica que todos los caracteres de [`CHARSET`] tengan la misma probabilidad de ser elegidos.
    /// y que el generador no tiene sesgo.
    #[test]
    fn every_character_has_the_same_chance() {
        let mut counts: HashMap<char, usize> = HashMap::new();

        let mut rejected: usize = 0;

        for byte in 0..=u8::MAX {
            match char_from_byte(byte) {
                Some(character) => {
                    let count: &mut usize = counts.entry(character).or_insert(0);
                    *count += 1;
                }
                None => {
                    rejected += 1;
                }
            }
        }

        // Salen todos los caracteres de CHARSET: ninguno quedo por fuera.
        assert_eq!(counts.len(), CHARSET.len());

        // Vueltas completas a CHARSET que caben en un byte: 256 / 76 = 3. La división entre
        // enteros descarta los decimales; los 28 bytes de la vuelta incompleta se descartan aparte.
        let expected_count: usize = 256 / CHARSET.len();

        for (character, count) in &counts {
            assert_eq!(*count, expected_count, "«{character}» sale {count} veces");
        }

        // Se descartan los bytes que sobra: 256 % 76 = 28. Se descartan 28 bytes,
        // que no se pueden usar para generar caracteres.
        assert_eq!(rejected, 256 % CHARSET.len());
    }
}
