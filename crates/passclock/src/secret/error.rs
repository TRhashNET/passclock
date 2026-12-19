//! Errores de los secretos.

/// # Uso
///
/// ¿Por qué se rechaza un texto como secreto? Este enum lo dice: cada caso es una regla que el
/// texto no cumplió. No lleva una copia del texto, para que el secreto no viaje dentro del error.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SecretError {
    /// El secreto está vacío o solo tiene espacios en blanco.
    Empty,

    /// El secreto lleva caracteres de control, como el tabulador o el salto de línea.
    ControlCharacter,
}
