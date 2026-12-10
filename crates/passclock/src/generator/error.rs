//! Errores del generador de contraseñas.

/// Errores que pueden ocurrir al generar una contraseña.
#[derive(Debug, PartialEq, Eq)]
pub enum GeneratePasswordError {
    /// El sistema operativo no puedo entregar bytes aleatorios.
    OsError(getrandom::Error),

    /// La longitud pedida está fuera del rango permitido, entre `MIN_PASSWORD_LENGTH` y
    /// `MAX_PASSWORD_LENGTH`. Guarda la longitud recibida.
    InvalidLength(usize),

    /// El generador de bytes aleatorios del sistema operativo parece roto: ha rechazado demasiados bytes seguidos. Esto no debería ocurrir nunca.
    TooManyRejections,
}

impl From<getrandom::Error> for GeneratePasswordError {
    fn from(error: getrandom::Error) -> Self {
        GeneratePasswordError::OsError(error)
    }
}
