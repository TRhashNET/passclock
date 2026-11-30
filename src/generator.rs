//! Generador de contraseñas aleatorias.
//!
//! Las decisiones de diseño estan en `docs/decisiones/0001-fuente-de-aleatoriedad.md`.

mod error;
mod random;

pub use error::GeneratePasswordError;

/// Caracteres entre los que se eligen los de la contraseña
const CHARSET: &[u8] =
    b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()-_=+";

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

    // Limite para evitar sesgo al convertir bytes en posiciones de `CHARSET`.
    let limit: usize = 256 - (256 % CHARSET.len());

    // Contador de descartes seguidos, para detectar si el generador del sistema operativo parece roto.
    let mut rejections: usize = 0;

    let mut password: String = String::new();

    while password.len() < length {
        // la forma primitiva de escribir esta sintaxis seria:
        // let byte: u8 = match random::get_random_byte() {
        //     Ok(b) => b,
        //     Err(e) => return Err(e),
        // };
        let byte: u8 = random::get_random_byte()?;

        let value: usize = usize::from(byte);

        if value >= limit {
            rejections += 1;
            if rejections >= MAX_REJECTIONS {
                return Err(GeneratePasswordError::TooManyRejections);
            }
            continue;
        }

        rejections = 0;
        password.push(char::from(CHARSET[value % CHARSET.len()]));
    }

    Ok(password)
}
