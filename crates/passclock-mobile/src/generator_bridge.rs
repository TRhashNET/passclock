//! Puente entre el nucleo de passclock y las aplicaciones de Android y IOS.
//!
//! # GENERADOR DE CONTRASEÑAS

use passclock::generator;

use crate::MobileError;

/// Genera una contraseña de `length` caracteres con el generador del nucleo.
///
/// `length` llega como `u8` porque UniFFI no admite `usize` ya que su tamaño depende
/// de la arquitectura del sistema y Kotlin y Swift no tienen un tipo equivalente
///
/// # Errors
///
/// - [`MobileError::InvalidPasswordLengthError`] si `length` no está entre
///   [`generator::MIN_PASSWORD_LENGTH`] y [`generator::MAX_PASSWORD_LENGTH`].
/// - [`MobileError::PasswordGenerationError`] si el sistema operativo no puede entregar bytes
///   aleatorios.
#[uniffi::export]
pub fn generate_password(length: u8) -> Result<String, MobileError> {
    let length: usize = usize::from(length);
    let password: String = generator::generate_password(length)?;
    Ok(password)
}
