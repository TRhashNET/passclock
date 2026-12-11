//! La bóveda es el lugar donde se almacenan los items, con su identificador.
//!
//! ver [`Item`] y [`ItemId`] para más información sobre los items y sus identificadores.

mod account;
mod error;
mod item;
mod site;

use std::collections::HashMap;

pub use account::{Account, CreateAccountDto, UpdateAccountDto};
pub use error::VaultError;
pub use item::{
    CreateItemDto, CreateItemTypeDto, Item, ItemError, ItemField, ItemId, ItemType, UpdateItemDto,
    UpdateItemTypeDto,
};

pub use site::{Platform, Site, SiteError};

/// La bóveda: el lugar donde se guardan los elementos, cada uno con su identificador.
#[derive(Default)]
pub struct Vault {
    items: HashMap<ItemId, Item>,
}

impl Vault {
    /// Crea una bóveda vacía.
    pub fn new() -> Self {
        Self {
            items: HashMap::new(),
        }
    }

    /// Crea un elemento con sus datos, lo guarda en la bóveda y devuelve su identificador.
    ///
    /// # Parameters
    ///
    /// - `input`: los datos del elemento, ver [`CreateItemDto`].
    ///
    /// # Errors
    ///
    /// - [`VaultError::OsError`] si el sistema operativo no pudo entregar los bytes aleatorios
    ///   del identificador.
    /// - [`VaultError::InvalidItem`] si el nombre tiene menos de 3 caracteres.
    pub fn create_item(&mut self, input: CreateItemDto) -> Result<ItemId, VaultError> {
        let item: Item = Item::new(input)?;
        let id: ItemId = ItemId::random()?;

        self.items.insert(id, item);

        Ok(id)
    }

    /// Devuelve todos los elementos de la bóveda, cada uno con su identificador.
    ///
    /// Los elementos salen sin un orden fijo: quien los muestre los ordena como necesite.
    pub fn list_items(&self) -> Vec<(ItemId, &Item)> {
        let mut items: Vec<(ItemId, &Item)> = Vec::new();

        for (id, item) in &self.items {
            items.push((*id, item));
        }

        items
    }

    /// Devuelve el elemento con el identificador `id`, si existe. Si no, devuelve `None`.
    ///
    /// # Parameters
    ///
    /// `id`: [`ItemId`] del elemento que se quiere buscar.
    ///
    /// # Returns
    ///
    /// `Some(&Item)` si el elemento existe, o `None` si no existe.
    pub fn get_item(&self, id: ItemId) -> Option<&Item> {
        self.items.get(&id)
    }

    /// Reemplaza los datos del elemento con el identificador `id` por los recibidos.
    ///
    /// # Parameters
    ///
    /// - `id`: [`ItemId`] del elemento que se quiere editar.
    /// - `input`: los datos nuevos del elemento, ver [`UpdateItemDto`].
    ///
    /// # Errors
    ///
    /// - [`VaultError::ItemNotFound`] si la bóveda no tiene ningún elemento con ese
    ///   identificador.
    /// - [`VaultError::InvalidItem`] si el nombre tiene menos de 3 caracteres.
    pub fn update_item(&mut self, id: ItemId, input: UpdateItemDto) -> Result<(), VaultError> {
        let item: &mut Item = match self.items.get_mut(&id) {
            Some(item) => item,
            None => return Err(VaultError::ItemNotFound(id)),
        };

        item.update(input)?;

        Ok(())
    }

    /// Borra de la bóveda el elemento con el identificador `id`.
    ///
    /// # Parameters
    ///
    /// - `id`: [`ItemId`] del elemento que se quiere borrar.
    ///
    /// # Errors
    ///
    /// - [`VaultError::ItemNotFound`] si la bóveda no tiene ningún elemento con ese
    ///   identificador.
    pub fn delete_item(&mut self, id: ItemId) -> Result<(), VaultError> {
        match self.items.remove(&id) {
            Some(_) => Ok(()),
            None => Err(VaultError::ItemNotFound(id)),
        }
    }
}
