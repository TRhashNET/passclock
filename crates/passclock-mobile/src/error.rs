//! Errores que el puente devuelve a las apps.

use std::fmt;

use passclock::generator::{GeneratePasswordError, MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH};

/// Errores que el puente devuelve a las apps. En Kotlin llegan como `MobileException`.
#[derive(Debug, uniffi::Error)]
pub enum MobileError {
    // Error de longitud de contraseña
    InvalidPasswordLengthError,

    // Error de generacion (sistema) de contraseña
    PasswordGenerationError,
}

/// Implementación de `Display` para `MobileError`, para que se pueda mostrar un mensaje de error legible.
impl fmt::Display for MobileError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            MobileError::InvalidPasswordLengthError => write!(
                f,
                "La longitud de la contraseña debe estar entre {} y {} caracteres.",
                MIN_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH
            ),
            MobileError::PasswordGenerationError => write!(
                f,
                "Error del sistema al generar la contraseña. Intenta de nuevo."
            ),
        }
    }
}

/// Implementación de `From<GeneratePasswordError>` para `MobileError`, para traducir los errores
/// del generador de contraseñas a errores que el puente pueda devolver a las apps.
impl From<GeneratePasswordError> for MobileError {
    fn from(error: GeneratePasswordError) -> Self {
        match error {
            GeneratePasswordError::InvalidLength(_) => MobileError::InvalidPasswordLengthError,
            GeneratePasswordError::OsError(_) => MobileError::PasswordGenerationError,
            GeneratePasswordError::TooManyRejections => MobileError::PasswordGenerationError,
        }
    }
}
