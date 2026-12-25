//! # Uso
//!
//! ¿Qué puede salir mal al generar un secreto?
//!
//! Los errores de este módulo, junto con la conversión que permite devolverlos con `?`.

/// # Uso
///
/// ¿Por qué no se pudo generar un secreto?
///
/// Cada caso de este enum es un motivo distinto.
#[derive(Debug, PartialEq, Eq)]
pub enum GeneratorError {
    /// El sistema operativo no pudo entregar bytes al azar.
    OsError(getrandom::Error),

    /// La longitud pedida para una contraseña no está entre `MIN_PASSWORD_LENGTH` y
    /// `MAX_PASSWORD_LENGTH`. Guarda la longitud recibida.
    InvalidLength(usize),

    /// El azar del sistema operativo parece roto: hubo que descartar demasiados bytes seguidos. No
    /// debería ocurrir nunca.
    TooManyRejections,
}

/// # Uso
///
/// ¿Cómo se devuelve con `?` un fallo del azar del sistema operativo?
///
/// Esta conversión lo envuelve en un [`GeneratorError::OsError`], así que `?` lo devuelve
/// directamente, sin un `match` en cada llamada.
impl From<getrandom::Error> for GeneratorError {
    fn from(error: getrandom::Error) -> Self {
        GeneratorError::OsError(error)
    }
}
