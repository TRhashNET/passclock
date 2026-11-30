//! Se encarga pedirle al sistema operativo bytes al azar.

use crate::generator::GeneratePasswordError;

/// Pide un byte al azar al sistema operativo.
///
/// # Errors
///
/// - [`GeneratePasswordError::OsError`] si el sistema operativo no pudo entregarlo.
pub(super) fn get_random_byte() -> Result<u8, GeneratePasswordError> {
    let mut byte: [u8; 1] = [0u8; 1];

    match getrandom::fill(&mut byte) {
        Ok(()) => Ok(byte[0]),
        Err(error) => Err(GeneratePasswordError::OsError(error)),
    }
}
