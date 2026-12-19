//! # Uso
//!
//! ¿Qué es una bóveda?
//!
//! La bóveda es el lugar donde vivirán los diferentes tipos de elementos de los usuarios (`Item`).
//! Toda bóveda debe tener una llave (`VaultKey`) y al menos una cerradura (`VaultLock`), con el
//! objetivo de no perder el acceso a ella ni dejarla desprotegida.

mod account;
mod content;
mod error;
mod item;
mod site;
mod storage;

use content::VaultContent;
use std::path::PathBuf;

use crate::crypto::{VaultKey, VaultLock};
use crate::secret::MasterPassword;

pub use crate::crypto::{CryptoError, VaultLockCredential};
pub use account::{Account, CreateAccountDto, UpdateAccountDto};
pub use error::VaultError;
pub use item::{
    CreateItemDto, CreateItemTypeDto, Item, ItemError, ItemField, ItemId, ItemType, UpdateItemDto,
    UpdateItemTypeDto,
};
pub use site::{Platform, Site, SiteError};
pub use storage::StorageError;

/// # Uso
///
/// ¿Qué tiene una bóveda abierta?
///
/// Tiene su contenido, con los elementos, la llave que lo cifra y las cerraduras que guardan esa
/// llave. Las tres cosas viven en la RAM mientras la bóveda está abierta.
pub struct Vault {
    /// Es el contenido de la bóveda: hoy, sus elementos. Es lo que se cifra al guardar.
    content: VaultContent,

    /// Es la llave que cifra el contenido de la bóveda.
    vault_key: VaultKey,

    /// Son las cerraduras que protegen la bóveda: cada una guarda una copia cifrada de la llave.
    vault_locks: Vec<VaultLock>,

    /// Es la ruta completa del archivo `.trhn` donde se guarda la bóveda. La elige la app de
    /// cada plataforma, porque el núcleo no sabe dónde guarda los archivos cada sistema.
    path: PathBuf,
}

impl Vault {
    /// # Uso
    ///
    /// ¿Cómo nace una bóveda?
    ///
    /// Una bóveda nace una sola vez, en el primer arranque, cuando la persona elige su contraseña
    /// maestra. Se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se comprueba que en `path` no hay ya ningún archivo, para no sustituir una bóveda que
    ///    ya existe por una vacía.
    /// 2. Se genera la llave de la bóveda al azar.
    /// 3. Se prepara la contraseña maestra como credencial de la cerradura.
    /// 4. Se crea la cerradura de la maestra, que guarda una copia cifrada de la llave.
    /// 5. Se arma la bóveda, todavía sin elementos.
    /// 6. Se guarda en el archivo de `path`, para que exista en el disco desde el primer momento.
    ///
    /// La bóveda queda guardada en el disco y, además, abierta en la RAM, lista para recibir sus
    /// otras cerraduras y sus elementos.
    ///
    /// # Parámetros
    ///
    /// - `master_password`: la contraseña maestra que eligió la persona, ya preparada. Se entrega
    ///   por valor, y se borra de la memoria en cuanto se crea su cerradura.
    /// - `path`: la ruta completa del archivo `.trhn` donde se guardará la bóveda. No puede haber
    ///   ya ningún archivo en ella.
    ///
    /// # Errores
    ///
    /// - [`VaultError::StorageFailed`] con [`StorageError::FileAlreadyExists`] si ya hay un
    ///   archivo en `path`.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::OsError`] si el sistema operativo no pudo
    ///   entregar bytes al azar para la llave, la sal o el nonce.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo
    ///   sacar la llave de la cerradura. Con los ajustes fijos de passclock no debería ocurrir
    ///   nunca.
    /// - [`VaultError::StorageFailed`] con otro [`StorageError`] si no se pudo comprobar la ruta,
    ///   convertir la bóveda a CBOR o escribirla en el disco.
    ///
    /// # Return
    ///
    /// La bóveda nueva, guardada en el disco, abierta y sin elementos.
    pub fn new(master_password: MasterPassword, path: PathBuf) -> Result<Self, VaultError> {
        // 1. Comprobar que no hay ya un archivo en la ruta, para no sustituir una bóveda existente.
        storage::ensure_file_does_not_exist(&path)?;

        // 2. Generar la llave de la bóveda.
        let vault_key: VaultKey = VaultKey::generate()?;

        // 3. Crear la contraseña maestra como credencial de la cerradura.
        let credential: VaultLockCredential = VaultLockCredential::MasterPassword(master_password);

        // 4. Crear la cerradura de la bóveda con la llave y la credencial.
        let vault_lock: VaultLock = VaultLock::create_vault_lock(&vault_key, credential)?;

        // 5. Armar la bóveda, todavía sin elementos.
        let vault: Vault = Self {
            content: VaultContent::default(),
            vault_key,
            vault_locks: vec![vault_lock],
            path,
        };

        // 6. Guardarla en el disco.
        vault.save()?;

        // 7. Devolverla abierta.
        Ok(vault)
    }
    /// # Uso
    ///
    /// ¿Cómo se guarda un elemento nuevo en la bóveda?
    ///
    /// Se guarda de acuerdo con los siguientes pasos:
    ///
    /// 1. Se crea el elemento con sus datos, después de comprobar que cumplen sus reglas.
    /// 2. Se le da un identificador al azar, que no cambia nunca.
    /// 3. Se mete en la bóveda abierta.
    /// 4. Se guarda la bóveda en el disco.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos del elemento nuevo, ver [`CreateItemDto`].
    ///
    /// # Errores
    ///
    /// - [`VaultError::InvalidItem`] si el nombre tiene menos de 3 caracteres. La bóveda no
    ///   cambia.
    /// - [`VaultError::OsError`] si el sistema operativo no pudo entregar los bytes al azar del
    ///   identificador. La bóveda no cambia.
    /// - [`VaultError::StorageFailed`] o [`VaultError::CryptoFailed`] si no se pudo guardar la
    ///   bóveda en el disco. El elemento sí queda en la bóveda abierta, y llegará al disco con el
    ///   siguiente guardado que salga bien.
    ///
    /// # Return
    ///
    /// El identificador del elemento nuevo.
    pub fn create_item(&mut self, input: CreateItemDto) -> Result<ItemId, VaultError> {
        // 1. Crear el elemento, comprobando sus reglas.
        let item: Item = Item::new(input)?;

        // 2. Darle un identificador al azar.
        let id: ItemId = ItemId::random()?;

        // 3. Meterlo en la bóveda abierta.
        self.content.items.insert(id, item);

        // 4. Guardar la bóveda en el disco.
        self.save()?;

        // 5. Devolver su identificador.
        Ok(id)
    }

    /// Devuelve todos los elementos de la bóveda, cada uno con su identificador.
    ///
    /// Los elementos salen sin un orden fijo: quien los muestre los ordena como necesite.
    pub fn list_items(&self) -> Vec<(ItemId, &Item)> {
        let mut items: Vec<(ItemId, &Item)> = Vec::new();

        for (id, item) in &self.content.items {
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
        self.content.items.get(&id)
    }

    /// # Uso
    ///
    /// ¿Cómo se cambian los datos de un elemento?
    ///
    /// Se cambian de acuerdo con los siguientes pasos:
    ///
    /// 1. Se busca el elemento por su identificador.
    /// 2. Se cambian los datos que llegan, después de comprobar que cumplen sus reglas. Los que
    ///    no llegan se quedan como estaban.
    /// 3. Se guarda la bóveda en el disco.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador del elemento que se quiere cambiar.
    /// - `input`: los datos nuevos, ver [`UpdateItemDto`].
    ///
    /// # Errores
    ///
    /// - [`VaultError::ItemNotFound`] si la bóveda no tiene ningún elemento con ese
    ///   identificador. La bóveda no cambia.
    /// - [`VaultError::InvalidItem`] si el nombre nuevo tiene menos de 3 caracteres. La bóveda
    ///   no cambia.
    /// - [`VaultError::StorageFailed`] o [`VaultError::CryptoFailed`] si no se pudo guardar la
    ///   bóveda en el disco. El cambio sí queda en la bóveda abierta, y llegará al disco con el
    ///   siguiente guardado que salga bien.
    pub fn update_item(&mut self, id: ItemId, input: UpdateItemDto) -> Result<(), VaultError> {
        // 1. Buscar el elemento.
        let item: &mut Item = match self.content.items.get_mut(&id) {
            Some(item) => item,
            None => return Err(VaultError::ItemNotFound(id)),
        };

        // 2. Cambiar sus datos, comprobando sus reglas.
        item.update(input)?;

        // 3. Guardar la bóveda en el disco.
        self.save()?;

        Ok(())
    }

    /// # Uso
    ///
    /// ¿Cómo se borra un elemento de la bóveda?
    ///
    /// Se borra de acuerdo con los siguientes pasos:
    ///
    /// 1. Se quita el elemento de la bóveda abierta. Sus datos se borran de la memoria al
    ///    soltarse.
    /// 2. Se guarda la bóveda en el disco.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador del elemento que se quiere borrar.
    ///
    /// # Errores
    ///
    /// - [`VaultError::ItemNotFound`] si la bóveda no tiene ningún elemento con ese
    ///   identificador. La bóveda no cambia.
    /// - [`VaultError::StorageFailed`] o [`VaultError::CryptoFailed`] si no se pudo guardar la
    ///   bóveda en el disco. El elemento sí queda borrado de la bóveda abierta, y desaparecerá del
    ///   disco con el siguiente guardado que salga bien.
    pub fn delete_item(&mut self, id: ItemId) -> Result<(), VaultError> {
        // 1. Quitar el elemento de la bóveda abierta.
        let removed: Option<Item> = self.content.items.remove(&id);
        if removed.is_none() {
            return Err(VaultError::ItemNotFound(id));
        }

        // 2. Guardar la bóveda en el disco.
        self.save()?;

        Ok(())
    }
}
