//! # Uso
//!
//! ¿Cómo se genera un texto al azar?
//!
//! Con `random_text`, que elige cada carácter de una lista sin que ninguno salga más que otro. La
//! usan todos los secretos que genera passclock: lo que cambia de uno a otro es la lista de
//! caracteres y cuántos se piden.

use crate::random;

use super::GeneratorError;

/// # Uso
///
/// ¿Cuántos bytes seguidos se pueden descartar antes de dar por roto el azar del sistema operativo?
///
/// Se toleran 100. Sea cual sea la lista de caracteres, se descarta menos de la mitad de los bytes,
/// así que un sistema sano nunca llega a 100 descartes seguidos.
const MAX_REJECTIONS: usize = 100;

/// # Uso
///
/// ¿Cómo se genera un texto al azar con los caracteres de una lista?
///
/// El texto se genera de acuerdo con los siguientes pasos:
///
/// 1. Se reserva el sitio de todo el texto, para que no deje copias en la memoria al crecer.
/// 2. Se pide un byte al azar al sistema operativo.
/// 3. Si el byte sirve, se convierte en un carácter de la lista y se añade al texto. Si no sirve,
///    se descarta.
/// 4. Se repiten los pasos 2 y 3 hasta tener todos los caracteres.
///
/// # Parámetros
///
/// - `charset`: la lista de caracteres entre los que se elige, sin repetidos. Tienen que ser ASCII:
///   letras sin tilde, cifras y símbolos.
/// - `length`: cuántos caracteres tendrá el texto.
///
/// # Errores
///
/// - [`GeneratorError::OsError`] si el sistema operativo no pudo entregar bytes al azar.
/// - [`GeneratorError::TooManyRejections`] si se descartan demasiados bytes seguidos.
///
/// # Return
///
/// El texto, con `length` caracteres.
///
/// # Panics
///
/// Si `charset` está vacío y `length` no es cero, porque no hay caracteres entre los que elegir.
pub(super) fn random_text(charset: &[u8], length: usize) -> Result<String, GeneratorError> {
    // 1. Reservar el sitio de todo el texto.
    let mut text: String = String::with_capacity(length);
    let mut rejections: usize = 0;

    while text.len() < length {
        // 2. Pedir un byte al azar.
        let byte: u8 = random::byte()?;

        // 3. Añadir su carácter, o descartar el byte si no sirve.
        match char_from_byte(charset, byte) {
            Some(character) => {
                rejections = 0;
                text.push(character);
            }
            None => {
                rejections += 1;
                if rejections >= MAX_REJECTIONS {
                    return Err(GeneratorError::TooManyRejections);
                }
            }
        }
    }

    // 4. Ya están todos los caracteres: devolver el texto.
    Ok(text)
}

/// # Uso
///
/// ¿Qué carácter de la lista le toca a un byte?
///
/// Los 256 bytes posibles se reparten entre los caracteres en vueltas completas a la lista. Los que
/// sobran al final no llegan a dar otra vuelta, y usarlos haría que los primeros caracteres
/// salieran más que los demás. Por eso esos bytes no sirven. Con 76 caracteres caben 3 vueltas, que
/// son 228 bytes, y sobran 28; con 16 caben 16 vueltas justas y no sobra ninguno.
///
/// # Parámetros
///
/// - `charset`: la lista de caracteres.
/// - `byte`: el byte al azar.
///
/// # Return
///
/// El carácter, o `None` si el byte es de los que sobran.
///
/// # Panics
///
/// Si `charset` está vacío.
fn char_from_byte(charset: &[u8], byte: u8) -> Option<char> {
    let value: usize = usize::from(byte);

    // Los bytes desde este valor son los que sobran.
    let byte_limit: usize = 256 - (256 % charset.len());

    if value >= byte_limit {
        return None;
    }

    Some(char::from(charset[value % charset.len()]))
}

#[cfg(test)]
mod tests {
    use std::collections::HashMap;

    use super::*;
    use crate::generator::password::CHARSET;

    /// Comprueba que todos los caracteres de una lista tienen la misma probabilidad de salir, con
    /// una lista en la que sobran bytes (la de las contraseñas) y otra en la que no sobra ninguno
    /// (la hexadecimal).
    #[test]
    fn every_character_has_the_same_chance() {
        let charsets: [&[u8]; 2] = [CHARSET, b"0123456789ABCDEF"];

        for charset in charsets {
            let mut counts: HashMap<char, usize> = HashMap::new();
            let mut rejected: usize = 0;

            for byte in 0..=u8::MAX {
                match char_from_byte(charset, byte) {
                    Some(character) => {
                        let count: &mut usize = counts.entry(character).or_insert(0);
                        *count += 1;
                    }
                    None => {
                        rejected += 1;
                    }
                }
            }

            // Salen todos los caracteres de la lista: ninguno se queda fuera.
            assert_eq!(counts.len(), charset.len());

            // Cada carácter sale una vez por cada vuelta completa a la lista.
            let expected_count: usize = 256 / charset.len();
            for (character, count) in &counts {
                assert_eq!(*count, expected_count, "«{character}» sale {count} veces");
            }

            // Solo se descartan los bytes que sobran.
            assert_eq!(rejected, 256 % charset.len());
        }
    }
}
