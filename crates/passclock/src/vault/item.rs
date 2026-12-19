//! Un item es un elemento dentro de la boveda, que por el momento puede ser:
//! - una cuenta, que es un conjunto de datos para iniciar sesión en un sitio o una app.

mod dto;
mod error;
mod id;

use super::Account;
use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

pub use dto::{CreateItemDto, CreateItemTypeDto, UpdateItemDto, UpdateItemTypeDto};
pub use error::{ItemError, ItemField};
pub use id::ItemId;

/// Item hace referencia a un elemento dentro de la bóveda.
///
/// # Estructura de un item
///
/// - name: el nombre con el que el usuario reconoce el item.
/// - notes: notas que el usuario quiera guardar para el item.
/// - item_type: el tipo de item, que por el momento puede ser una cuenta.
#[derive(Serialize, Deserialize)]
pub struct Item {
    name: Zeroizing<String>,
    notes: Zeroizing<String>,
    item_type: ItemType,
}

/// La clase de un item, con los datos propios de esa clase.
#[derive(Serialize, Deserialize)]
pub enum ItemType {
    /// Una cuenta, que es un conjunto de datos para iniciar sesión en un sitio o una app.
    Account(Account),
}

impl Item {
    /// Crea un item con los datos recibidos, después de comprobar que cumplen las reglas.
    ///
    /// # Errors
    ///
    /// - [`ItemError::FieldTooShort`] si el nombre tiene menos de 3 caracteres, sin contar los
    ///   espacios de los extremos.
    pub(super) fn new(input: CreateItemDto) -> Result<Self, ItemError> {
        // 1. Comprobar reglas comunes a todos los items.
        input.validate()?;

        // 2. Crear la clase del item a partir de su DTO. (cuenta, tarjeta, etc.)
        let item_type: ItemType = ItemType::new(input.item_type);

        // 3. Armar el item con los datos recibidos.
        Ok(Self {
            name: input.name,
            notes: input.notes,
            item_type,
        })
    }

    /// Cambia los datos del item que llegan en `input`; los que llegan en `None` se quedan como
    /// están. Los valores viejos se borran de la memoria al soltarse.
    ///
    /// # Errors
    ///
    /// - [`ItemError::FieldTooShort`] si llega un nombre con menos de 3 caracteres, sin contar
    ///   los espacios de los extremos.
    pub(super) fn update(&mut self, input: UpdateItemDto) -> Result<(), ItemError> {
        // 1. Comprobar las reglas de los datos que llegan.
        input.validate()?;

        // 2. Cambiar el nombre, si llegó uno nuevo.
        if let Some(name) = input.name {
            self.name = name;
        }

        // 3. Cambiar las notas, si llegaron nuevas.
        if let Some(notes) = input.notes {
            self.notes = notes;
        }

        // 4. Cambiar los datos de la clase, si llegaron cambios.
        if let Some(item_type) = input.item_type {
            self.item_type.update(item_type);
        }

        Ok(())
    }
    // |------------------------------|
    // |           GETTERS            |
    // |------------------------------|

    /// Devuelve el nombre con el que el usuario reconoce el item.
    pub fn name(&self) -> &str {
        &self.name
    }

    /// Devuelve las notas del item.
    pub fn notes(&self) -> &str {
        &self.notes
    }

    /// Devuelve la clase del item, con sus datos propios.
    pub fn item_type(&self) -> &ItemType {
        &self.item_type
    }
}

impl ItemType {
    /// Crea la clase del item a partir de su DTO: una cuenta a partir del DTO de la cuenta.
    fn new(input: CreateItemTypeDto) -> Self {
        match input {
            CreateItemTypeDto::Account(account_input) => {
                let account: Account = Account::new(account_input);
                Self::Account(account)
            }
        }
    }

    /// Actualiza los datos de la clase del item a partir de su DTO: una cuenta a partir del DTO de la
    /// cuenta. Los valores viejos se borran de la memoria al soltarse.
    fn update(&mut self, input: UpdateItemTypeDto) {
        match (self, input) {
            (Self::Account(account), UpdateItemTypeDto::Account(account_input)) => {
                account.update(account_input);
            }
        }
    }
}
