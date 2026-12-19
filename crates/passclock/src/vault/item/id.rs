//! El identificador de un elemento dentro de la bóveda.

use serde::{Deserialize, Serialize};

use super::ItemError;
use crate::random;
use crate::vault::VaultError;
use std::fmt;

/// Identificador de un elemento dentro de la bóveda.
///
/// Se crea al azar con [`ItemId::random`] cuando la bóveda crea el elemento. El número de dentro
/// es un entero de 128 bits, que se escribe como 32 caracteres hexadecimales con [`ItemId::to_string`].
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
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

    /// Lee un identificador desde su texto: los 32 caracteres hexadecimales que escribe
    /// `to_string()`.
    ///
    /// Es el camino de vuelta desde las apps, que guardan el identificador como texto.
    ///
    /// # Errors
    ///
    /// - [`ItemError::InvalidItemId`] si el texto no es un número hexadecimal que quepa en 128
    ///   bits.
    pub fn parse(text: &str) -> Result<Self, ItemError> {
        // 1. Leer el texto como un número en base 16.
        let number: u128 = match u128::from_str_radix(text, 16) {
            Ok(number) => number,
            Err(_) => return Err(ItemError::InvalidItemId),
        };

        // 2. Envolver el número en el identificador.
        Ok(Self(number))
    }
}

/// Escribe el identificador como texto: sus 128 bits en hexadecimal, siempre 32 caracteres.
///
/// Es la forma en la que el identificador sale del núcleo hacia las apps.
impl fmt::Display for ItemId {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(f, "{:032x}", self.0)
    }
}
