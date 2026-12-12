//! Errores de un item.

/// Errores que pueden ocurrir al crear o editar un item, o al leer su identificador
#[derive(Debug, PartialEq, Eq)]
pub enum ItemError {
    /// Un campo del item tiene menos caracteres de los necesarios, sin contar los espacios de
    /// los extremos. Guarda qué campo es.
    FieldTooShort(ItemField),

    /// El texto recibido no es un identificador de item valido.
    InvalidItemId,
}

/// Los campos de un item, para que un error diga cuál de ellos tiene el problema.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ItemField {
    /// El nombre del item.
    Name,
}
