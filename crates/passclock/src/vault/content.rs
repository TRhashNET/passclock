//! # Uso
//!
//! ¿Qué guarda una bóveda?
//!
//! Guarda su contenido, que vive en este módulo, separado de la llave y de los candados que lo
//! protegen. Es lo que se cifra entero al guardar la bóveda en el archivo.

use std::collections::HashMap;

use serde::{Deserialize, Serialize};

use super::{VaultEntry, VaultEntryId};

/// # Uso
///
/// ¿Qué es el contenido de una bóveda?
///
/// Es todo lo que la persona guarda en ella: hoy, sus entradas. Al guardar se cifra entero, en un
/// solo bloque. Lo que se añada más adelante, como los ajustes, irá aquí, al lado de las entradas.
#[derive(Default, Serialize, Deserialize)]
pub(super) struct VaultContent {
    /// Las entradas de la bóveda. Cada una se guarda bajo su identificador, para encontrarla por
    /// él sin recorrer las demás.
    pub(super) entries: HashMap<VaultEntryId, VaultEntry>,
}
