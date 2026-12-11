//! El identificador de una cuenta dentro de la bóveda.

use super::VaultError;
use crate::random;

/// Identificador de una cuenta dentro de la bóveda.
///
/// Se crea al azar con [`AccountId::random`] cuando la bóveda crea la cuenta. El número de dentro
/// es privado: nadie fuera de este archivo puede fabricar uno.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub struct AccountId(u128);

impl AccountId {
    /// Crea un identificador nuevo con 128 bits al azar del sistema operativo.
    ///
    /// Con 128 bits al azar, que salgan dos identificadores iguales es prácticamente imposible.
    ///
    /// # Errors
    ///
    /// - [`VaultError::OsError`] si el sistema operativo no pudo entregar los bytes aleatorios.
    pub(in crate::vault) fn random() -> Result<Self, VaultError> {
        let number: u128 = random::u128()?;

        Ok(Self(number))
    }
}
