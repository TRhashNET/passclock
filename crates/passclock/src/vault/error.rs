//! Errores de la bóveda.

use super::{ItemError, ItemId};

/// Errores que pueden ocurrir al trabajar con la bóveda.
#[derive(Debug, PartialEq, Eq)]
pub enum VaultError {
    /// El sistema operativo no pudo entregar los bytes para el identificador del item.
    OsError(getrandom::Error),

    /// No hay ningún item con ese identificador en la bóveda. Guarda el identificador recibido.
    ItemNotFound(ItemId),

    /// Los datos del item no cumplen sus reglas. Guarda el motivo.
    InvalidItem(ItemError),
}

/// Convierte el error de `getrandom` en [`VaultError::OsError`], para que `?` haga la conversión
/// solo.
impl From<getrandom::Error> for VaultError {
    fn from(error: getrandom::Error) -> Self {
        Self::OsError(error)
    }
}

/// Convierte el error del item en [`VaultError::InvalidItem`], para que `?` haga la conversión
/// solo.
impl From<ItemError> for VaultError {
    fn from(error: ItemError) -> Self {
        Self::InvalidItem(error)
    }
}
