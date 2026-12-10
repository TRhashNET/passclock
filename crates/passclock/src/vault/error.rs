//! Errores de la bóveda.

use super::{AccountId, AccountInputField};

/// Errores que pueden ocurrir al trabajar con la bóveda.
#[derive(Debug, PartialEq, Eq)]
pub enum VaultError {
    /// El sistema operativo no pudo entregar los bytes para el identificador de la cuenta.
    OsError(getrandom::Error),

    /// No hay ninguna cuenta con ese identificador en la bóveda. Guarda el identificador
    /// recibido.
    AccountNotFound(AccountId),

    /// Un campo de la cuenta tiene menos caracteres de los necesarios, sin contar los espacios
    /// de los extremos. Guarda qué campo es.
    FieldTooShort(AccountInputField),
}

/// Convierte el error de `getrandom` en [`VaultError::OsError`], para que `?` haga la conversión
/// solo.
impl From<getrandom::Error> for VaultError {
    fn from(error: getrandom::Error) -> Self {
        Self::OsError(error)
    }
}
