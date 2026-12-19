//! Puente entre la bóveda del núcleo y las apps de Android e iOS.
//!
//! # BÓVEDA
mod account;
mod credential;
mod item;
mod site;

use std::path::PathBuf;
use std::sync::{Mutex, MutexGuard};

use passclock::secret::MasterPassword;
use passclock::vault::{self, ItemId, Vault, VaultLockCredential};

use crate::MobileError;
use crate::vault_bridge::item::{
    CreateItemDto, ExposeItemTypeDto, GetItemDto, ListItemDto, UpdateItemDto,
};

use credential::VaultLockCredentialDto;

/// La bóveda que usan las apps. En Kotlin es la clase `VaultBridge`.
///
/// Guarda la [`Vault`] del núcleo dentro de un [`Mutex`]: UniFFI solo deja que sus métodos
/// reciban `&self`, porque Kotlin puede llamarlos desde varios hilos a la vez, y el candado hace
/// que solo uno toque la bóveda cada vez.
#[derive(uniffi::Object)]
pub struct VaultBridge {
    vault: Mutex<Vault>,
}

#[uniffi::export]
impl VaultBridge {
    /// # Uso
    ///
    /// ¿Cómo se crea la bóveda la primera vez que alguien usa passclock?
    ///
    /// Se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se prepara la maestra que escribió la persona.
    /// 2. Se crea la bóveda en el archivo de `path`, que queda guardada y abierta.
    ///
    /// # Parámetros
    ///
    /// - `master_password`: la contraseña maestra que eligió la persona.
    /// - `path`: la ruta completa del archivo `.trhn` donde se guardará la bóveda.
    ///
    /// # Errores
    ///
    /// Los de preparar la maestra y los de crear la bóveda, traducidos a [`MobileError`].
    ///
    /// # Return
    ///
    /// La bóveda nueva, abierta y sin elementos.
    #[uniffi::constructor]
    pub fn new(master_password: String, path: String) -> Result<Self, MobileError> {
        // 1. Preparar la maestra.
        let master_password: MasterPassword = MasterPassword::new(master_password)?;

        // 2. Crear la bóveda en el archivo.
        let vault: Vault = Vault::new(master_password, PathBuf::from(path))?;

        Ok(Self {
            vault: Mutex::new(vault),
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se abre la bóveda que ya existe?
    ///
    /// Se abre de acuerdo con los siguientes pasos:
    ///
    /// 1. Se traduce la credencial que manda la app a la del núcleo.
    /// 2. Se abre la bóveda del archivo de `path` con esa credencial.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir la bóveda; hoy, la contraseña
    ///    maestra.
    /// - `path`: la ruta completa del archivo `.trhn` de la bóveda.
    ///
    /// # Errores
    ///
    /// Los de preparar la maestra y los de abrir la bóveda, traducidos a [`MobileError`].
    ///
    /// # Return
    ///
    /// La bóveda abierta.
    #[uniffi::constructor]
    pub fn open(credential: VaultLockCredentialDto, path: String) -> Result<Self, MobileError> {
        // 1. Traducir la credencial que manda la app a la del núcleo.
        let credential: VaultLockCredential = credential.try_into()?;

        // 2. Abrir la bóveda del archivo con esa credencial.
        let vault: Vault = Vault::open(credential, PathBuf::from(path))?;

        Ok(Self {
            vault: Mutex::new(vault),
        })
    }

    /// Crea un elemento con los datos que manda la app y devuelve su identificador como texto.
    ///
    /// # Errors
    ///
    /// - [`MobileError::InvalidSiteNameError`] si el sitio de la cuenta no es un nombre de web ni una IP.
    /// - [`MobileError::InvalidIpAddressError`] si el sitio de la cuenta parece una IP pero está mal escrita.
    /// - [`MobileError::InvalidDomainError`] si el sitio de la cuenta no tiene dominio registrable.
    /// - [`MobileError::InvalidSchemeError`] si el sitio de la cuenta no empieza por `http` ni por `https`.
    /// - [`MobileError::InvalidPlatformIdentifierError`] si el sitio de la cuenta no es válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo anterior.
    /// - [`MobileError::ItemNameTooShortError`] si el nombre tiene menos de 3 caracteres.
    /// - [`MobileError::SystemError`] si el sistema operativo no pudo entregar los bytes del identificador.
    pub fn create_item(&self, input: CreateItemDto) -> Result<String, MobileError> {
        // 1. Traducir lo que llega: el formulario del puente al del núcleo.
        let input: vault::CreateItemDto = input.try_into()?;

        // 2. Pedir el candado de la bóveda para que nadie más la toque mientras se crea el elemento.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Crear el elemento en la boveda.
        let id: ItemId = vault.create_item(input)?;

        // 4. Traducir la respuesta del nucleo, el identificador convertirlo a texto.
        Ok(id.to_string())
    }

    /// Devuelve todos los elementos de la bóveda tal como los muestra la lista: sin contraseñas
    /// ni notas.
    ///
    /// # Errors
    ///
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    pub fn list_items(&self) -> Result<Vec<ListItemDto>, MobileError> {
        // 1. Pedir la llave de la bóveda.
        let vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 2. Pedirle al núcleo la lista de elementos, con su identificador y sin orden fijo.
        let items: Vec<(ItemId, &vault::Item)> = vault.list_items();

        // 3. Traducir la lista del núcleo a la del puente, con una copia de cada identificador y de cada
        // nombre, y sin las contraseñas ni las notas.
        let mut list: Vec<ListItemDto> = Vec::new();

        // 4. Traducir cada elemento del núcleo a lo que ve la lista de la app.
        for entry in items {
            list.push(entry.into());
        }

        Ok(list)
    }

    /// Devuelve un elemento de la bóveda tal como lo muestra la pantalla de detalle: con sus
    /// notas y sin la contraseña.
    ///
    /// # Errors
    ///
    /// - [`MobileError::InvalidItemIdError`] si `id` no es un identificador de elemento válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::ItemNotFoundError`] si la bóveda no tiene ningún elemento con ese
    ///   identificador.
    pub fn get_item(&self, id: String) -> Result<GetItemDto, MobileError> {
        // 1. Traducir lo que llega: el identificador en texto al del núcleo.
        let id: ItemId = ItemId::parse(&id)?;

        // 2. Pedir la llave de la bóveda.
        let vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Pedirle el elemento al núcleo. Si no existe, avisar a la app.
        let item: &vault::Item = match vault.get_item(id) {
            Some(item) => item,
            None => return Err(MobileError::ItemNotFoundError),
        };

        // 4. Traducir el elemento del núcleo a lo que ve el detalle.
        let detail: GetItemDto = (id, item).into();

        Ok(detail)
    }

    /// Cambia los datos del elemento con el identificador `id`, solo los que llegan en `input`.
    /// Los que llegan en `None` se quedan como están.
    ///
    /// # Errors
    ///
    /// - [`MobileError::InvalidItemIdError`] si `id` no es un identificador de elemento válido.
    /// - [`MobileError::InvalidSiteNameError`] si llega un sitio nuevo que no es un nombre de web
    ///   ni una IP.
    /// - [`MobileError::InvalidIpAddressError`] si llega un sitio nuevo que parece una IP pero
    ///   está mal escrita.
    /// - [`MobileError::InvalidDomainError`] si llega un sitio nuevo sin dominio registrable.
    /// - [`MobileError::InvalidSchemeError`] si llega un sitio nuevo que no empieza por `http` ni
    ///   por `https`.
    /// - [`MobileError::InvalidPlatformIdentifierError`] si llega una app nueva con un
    ///   identificador que no es válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::ItemNotFoundError`] si la bóveda no tiene ningún elemento con ese
    ///   identificador.
    /// - [`MobileError::ItemNameTooShortError`] si llega un nombre nuevo con menos de 3
    ///   caracteres.
    pub fn update_item(&self, id: String, input: UpdateItemDto) -> Result<(), MobileError> {
        // 1. Traducir el identificador en texto al del núcleo.
        let id: ItemId = ItemId::parse(&id)?;

        // 2. Traducir los cambios a los del núcleo, antes de tomar el candado.
        let input: vault::UpdateItemDto = input.try_into()?;

        // 3. Pedir la llave de la bóveda, con `mut` porque editar la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 4. Editar el elemento en el núcleo.
        vault.update_item(id, input)?;

        // 5. No hay nada que devolver.
        Ok(())
    }

    /// Borra de la bóveda el elemento con el identificador `id`.
    ///
    /// # Errors
    ///
    /// - [`MobileError::InvalidItemIdError`] si `id` no es un identificador de elemento válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::ItemNotFoundError`] si la bóveda no tiene ningún elemento con ese
    ///   identificador.
    pub fn delete_item(&self, id: String) -> Result<(), MobileError> {
        // 1. Traducir lo que llega: el identificador en texto al del núcleo.
        let id: ItemId = ItemId::parse(&id)?;

        // 2. Pedir la llave de la bóveda, con `mut` porque borrar la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Borrar el elemento en el núcleo.
        vault.delete_item(id)?;

        // 4. No hay nada que devolver.
        Ok(())
    }

    /// Devuelve los secretos del elemento con el identificador `id`, según su clase. La app lo
    /// llama solo cuando el usuario pulsa el ojo o copia un secreto oculto.
    ///
    /// Lo que devuelve es una copia en claro que cruza a la app y que ya no se borra de la
    /// memoria al soltarse (decisión 0006).
    ///
    /// # Errors
    ///
    /// - [`MobileError::InvalidItemIdError`] si `id` no es un identificador de elemento válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::ItemNotFoundError`] si la bóveda no tiene ningún elemento con ese
    ///   identificador.
    pub fn expose_secrets(&self, id: String) -> Result<ExposeItemTypeDto, MobileError> {
        // 1. Traducir el identificador en texto al del núcleo.
        let id: ItemId = ItemId::parse(&id)?;

        // 2. Pedir la llave de la bóveda.
        let vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Pedirle el elemento al núcleo. Si no existe, avisar a la app.
        let item: &vault::Item = match vault.get_item(id) {
            Some(item) => item,
            None => return Err(MobileError::ItemNotFoundError),
        };

        // 4. Sacar los secretos de su clase.
        let secrets: ExposeItemTypeDto = item.item_type().into();

        Ok(secrets)
    }
}
