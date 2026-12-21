//! # Uso
//!
//! ¿Qué puede salir mal con una entrada?
//!
//! Aquí viven los errores al crear o editar una entrada, o al leer su identificador.

/// # Uso
///
/// ¿Qué errores puede dar una entrada?
///
/// Los que ocurren al crearla o editarla, si sus datos no cumplen las reglas, y al leer su
/// identificador desde un texto.
#[derive(Debug, PartialEq, Eq)]
pub enum VaultEntryError {
    /// Un campo de la entrada tiene menos caracteres de los necesarios, sin contar los espacios
    /// de los extremos. Guarda qué campo es.
    FieldTooShort(VaultEntryField),

    /// El texto recibido no es un identificador de entrada válido.
    InvalidVaultEntryId,
}

/// # Uso
///
/// ¿Qué campo de la entrada tiene el problema?
///
/// Lo dice la variante, para que el error pueda señalarlo.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum VaultEntryField {
    /// El nombre de la entrada.
    Name,
}
