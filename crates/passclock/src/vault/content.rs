//! # Uso
//!
//! ¿Qué guarda una bóveda?
//!
//! Guarda su contenido, que vive en este módulo, separado de la llave y de las cerraduras que lo
//! protegen. Es lo que se cifra entero al guardar la bóveda en el archivo.

use std::collections::HashMap;

use serde::{Deserialize, Serialize};

use super::{Item, ItemId};

/// # Uso
///
/// ¿Qué es el contenido de una bóveda?
///
/// Es todo lo que la persona guarda en ella: hoy, sus elementos. Al guardar se cifra entero, en un
/// solo bloque. Lo que se añada más adelante, como los ajustes, irá aquí, al lado de los elementos.
#[derive(Default, Serialize, Deserialize)]
pub(super) struct VaultContent {
    /// Los elementos de la bóveda, cada uno con su identificador.
    pub(super) items: HashMap<ItemId, Item>,
}
