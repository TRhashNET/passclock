//! # Uso
//!
//! ¿Cómo se distingue una entrada de las demás?
//!
//! Por su identificador, que vive en este módulo: un número al azar que se le da al crearla y que
//! no cambia nunca.

use serde::{Deserialize, Serialize};

use super::VaultEntryError;
use crate::random;
use crate::vault::VaultError;
use std::fmt;

/// # Uso
///
/// ¿Qué identifica a una entrada dentro de la bóveda?
///
/// Un entero de 128 bits al azar, que se le da al crearla con [`VaultEntryId::random`] y que no
/// cambia nunca. Fuera del núcleo viaja como texto: 32 caracteres hexadecimales.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
pub struct VaultEntryId(u128);

impl VaultEntryId {
    /// # Uso
    ///
    /// ¿Cómo se crea el identificador de una entrada nueva?
    ///
    /// Con 128 bits al azar que entrega el sistema operativo. Con tantos bits, que salgan dos
    /// identificadores iguales es prácticamente imposible.
    ///
    /// # Errores
    ///
    /// - [`VaultError::OsError`] si el sistema operativo no pudo entregar los bytes al azar.
    ///
    /// # Return
    ///
    /// El identificador nuevo.
    pub(in crate::vault) fn random() -> Result<Self, VaultError> {
        let number: u128 = random::u128()?;

        Ok(Self(number))
    }

    /// # Uso
    ///
    /// ¿Cómo se recupera un identificador que llega como texto?
    ///
    /// Es el camino de vuelta desde las apps, que guardan el identificador como el texto que
    /// escribe `to_string()`. Se recupera de acuerdo con los siguientes pasos:
    ///
    /// 1. Se lee el texto como un número en base 16.
    /// 2. Se envuelve el número en el identificador.
    ///
    /// # Parámetros
    ///
    /// - `text`: el identificador escrito en hexadecimal, tal como lo escribe `to_string()`.
    ///
    /// # Errores
    ///
    /// - [`VaultEntryError::InvalidVaultEntryId`] si el texto no es un número hexadecimal que
    ///   quepa en 128 bits.
    ///
    /// # Return
    ///
    /// El identificador que estaba escrito en el texto.
    pub fn parse(text: &str) -> Result<Self, VaultEntryError> {
        // 1. Leer el texto como un número en base 16.
        let number: u128 = match u128::from_str_radix(text, 16) {
            Ok(number) => number,
            Err(_) => return Err(VaultEntryError::InvalidVaultEntryId),
        };

        // 2. Envolver el número en el identificador.
        Ok(Self(number))
    }
}

/// # Uso
///
/// ¿Cómo sale el identificador del núcleo hacia las apps?
///
/// Como texto: sus 128 bits en hexadecimal, siempre 32 caracteres, con ceros a la izquierda si
/// hacen falta. Es lo que escribe `to_string()`.
impl fmt::Display for VaultEntryId {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(f, "{:032x}", self.0)
    }
}
