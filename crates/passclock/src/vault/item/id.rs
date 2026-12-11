//! El identificador de un elemento dentro de la bóveda.

use crate::random;
use crate::vault::VaultError;

/// Identificador de un elemento dentro de la bóveda.
///
/// Se crea al azar con [`ItemId::random`] cuando la bóveda crea el elemento. El número de dentro
/// es privado: nadie fuera de este archivo puede fabricar uno.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub struct ItemId(u128);

impl ItemId {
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
