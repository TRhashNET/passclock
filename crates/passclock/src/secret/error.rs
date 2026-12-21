//! # Uso
//!
//! ¿Qué errores puede dar un secreto al crearse?
//!
//! Los de `SecretError`, el enum de este módulo.

/// # Uso
///
/// ¿Por qué se rechaza un texto como secreto?
///
/// Cada caso de este enum es una regla que el texto no cumplió. Ninguno lleva una copia del texto,
/// para que el secreto no viaje dentro del error.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SecretError {
    /// El secreto está vacío o solo tiene espacios en blanco.
    Empty,

    /// El secreto lleva caracteres de control, como el tabulador o el salto de línea. Solo se
    /// comprueba en la contraseña maestra.
    ControlCharacter,
}
