//! # Uso
//!
//! ¿Cómo se genera una contraseña?
//!
//! Con `generate_password`. Aquí viven también las reglas de una contraseña generada: con qué
//! caracteres se forma y qué longitudes se permiten.

use super::GeneratorError;
use super::random_text::random_text;

/// # Uso
///
/// ¿Con qué caracteres se forma una contraseña?
///
/// Con estos 76: las letras sin tilde, en mayúsculas y minúsculas, las cifras y 14 símbolos.
pub(super) const CHARSET: &[u8] =
    b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()-_=+";

/// La longitud mínima de una contraseña generada.
pub const MIN_PASSWORD_LENGTH: usize = 8;

/// La longitud máxima de una contraseña generada.
pub const MAX_PASSWORD_LENGTH: usize = 33;

/// La longitud que se usa cuando la persona no elige ninguna.
pub const DEFAULT_PASSWORD_LENGTH: usize = 16;

/// # Uso
///
/// ¿Cómo se genera una contraseña?
///
/// Se comprueba que la longitud pedida está permitida y se eligen los caracteres al azar, sin que
/// ninguno salga más que otro.
///
/// # Parámetros
///
/// - `length`: cuántos caracteres tendrá la contraseña, entre [`MIN_PASSWORD_LENGTH`] y
///   [`MAX_PASSWORD_LENGTH`].
///
/// # Errores
///
/// - [`GeneratorError::InvalidLength`] si `length` no está entre [`MIN_PASSWORD_LENGTH`] y
///   [`MAX_PASSWORD_LENGTH`].
/// - [`GeneratorError::OsError`] si el sistema operativo no pudo entregar bytes al azar.
/// - [`GeneratorError::TooManyRejections`] si el azar del sistema operativo parece roto.
///
/// # Return
///
/// La contraseña, con `length` caracteres.
pub fn generate_password(length: usize) -> Result<String, GeneratorError> {
    // 1. Comprobar que la longitud está permitida.
    if !(MIN_PASSWORD_LENGTH..=MAX_PASSWORD_LENGTH).contains(&length) {
        return Err(GeneratorError::InvalidLength(length));
    }

    // 2. Elegir los caracteres al azar.
    random_text(CHARSET, length)
}
