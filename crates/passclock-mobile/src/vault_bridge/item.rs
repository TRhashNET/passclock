//! Los elementos de la bóveda tal como cruzan entre las apps y el núcleo: lo común a todas las
//! clases y el `enum` que dice la clase de cada uno, con sus traducciones.

use passclock::vault;

use super::account::{
    CreateAccountDto, ExposeAccountDto, GetAccountDto, ListAccountDto, UpdateAccountDto,
};
use crate::MobileError;

// --------------------------
// |  CREACIÓN DE ELEMENTOS |
// --------------------------

/// Los datos para crear un elemento en la bóveda.
#[derive(uniffi::Record)]
pub struct CreateItemDto {
    /// Nombre con el que el usuario reconoce el elemento.
    pub name: String,
    /// Notas que el usuario quiera guardar con el elemento.
    pub notes: String,
    /// La clase del elemento, con sus datos propios.
    pub item_type: CreateItemTypeDto,
}

/// Traduce el formulario de un elemento al del núcleo.
///
/// # Errors
///
/// - El [`MobileError`] del sitio, si el elemento es una cuenta y su sitio no es válido.
impl TryFrom<CreateItemDto> for vault::CreateItemDto {
    type Error = MobileError;

    fn try_from(input: CreateItemDto) -> Result<Self, Self::Error> {
        // 1. Traducir la clase del elemento.
        let item_type: vault::CreateItemTypeDto = input.item_type.try_into()?;

        // 2. Armar el formulario del nucleo con `Zeroizing` sin copiarlos
        Ok(Self {
            name: input.name.into(),
            notes: input.notes.into(),
            item_type,
        })
    }
}

/// Los datos para crear un elemento de una clase concreta.
#[derive(uniffi::Enum)]
pub enum CreateItemTypeDto {
    /// Los datos de una cuenta.
    Account(CreateAccountDto),
}

/// Traduce la clase de un elemento a la del núcleo.
///
/// # Errors
///
/// - El [`MobileError`] del sitio, si la clase es una cuenta y su sitio no es válido.
impl TryFrom<CreateItemTypeDto> for vault::CreateItemTypeDto {
    type Error = MobileError;

    fn try_from(input: CreateItemTypeDto) -> Result<Self, Self::Error> {
        match input {
            CreateItemTypeDto::Account(account) => {
                // 1. Traducir los datos de la cuenta.
                let account: vault::CreateAccountDto = account.try_into()?;

                // 2. Envolverlos en la variante del núcleo.
                Ok(vault::CreateItemTypeDto::Account(account))
            }
        }
    }
}

// ---------------------
// |  LISTAR ELEMENTOS |
// ---------------------

/// Un elemento de la bóveda tal como lo muestra la lista de la app: sin contraseña ni notas.
/// En Kotlin es la *data class* `ListItemDto`.
#[derive(uniffi::Record)]
pub struct ListItemDto {
    /// El identificador del elemento, como texto.
    pub id: String,
    /// Nombre con el que el usuario reconoce el elemento.
    pub name: String,
    /// La clase del elemento, con lo que la lista muestra de ella.
    pub item_type: ListItemTypeDto,
}

/// Traduce un elemento del núcleo, con su identificador, a lo que muestra la lista.
///
/// Copia los textos que necesita, porque el núcleo solo presta el elemento.
impl From<(vault::ItemId, &vault::Item)> for ListItemDto {
    fn from((id, item): (vault::ItemId, &vault::Item)) -> Self {
        // 1. Traducir la clase del elemento.
        let item_type: ListItemTypeDto = item.item_type().into();

        // 2. Armar lo que ve la lista, con copias de los textos.
        Self {
            id: id.to_string(),
            name: item.name().to_string(),
            item_type,
        }
    }
}

/// La clase de un elemento, con lo que la lista muestra de esa clase. En Kotlin es la
/// `sealed class` `ListItemTypeDto`.
#[derive(uniffi::Enum)]
pub enum ListItemTypeDto {
    /// Lo que la lista muestra de una cuenta.
    Account(ListAccountDto),
}

/// Traduce la clase de un elemento del núcleo a lo que muestra la lista.
impl From<&vault::ItemType> for ListItemTypeDto {
    fn from(item_type: &vault::ItemType) -> Self {
        match item_type {
            vault::ItemType::Account(account) => {
                // 1. Traducir lo que la lista muestra de la cuenta.
                let account: ListAccountDto = account.into();

                // 2. Envolverlo en la variante del puente.
                ListItemTypeDto::Account(account)
            }
        }
    }
}

// ---------------------
// |  VER UN ELEMENTO  |
// ---------------------

/// Un elemento de la bóveda tal como lo muestra la pantalla de detalle: con sus notas y sin la
/// contraseña. En Kotlin es la *data class* `GetItemDto`.
#[derive(uniffi::Record)]
pub struct GetItemDto {
    /// El identificador del elemento, como texto.
    pub id: String,
    /// Nombre con el que el usuario reconoce el elemento.
    pub name: String,
    /// Notas que el usuario guardó con el elemento.
    pub notes: String,
    /// La clase del elemento, con lo que el detalle muestra de ella.
    pub item_type: GetItemTypeDto,
}

/// Traduce un elemento del núcleo, con su identificador, a lo que muestra el detalle.
///
/// Copia los textos que necesita, porque el núcleo solo presta el elemento.
impl From<(vault::ItemId, &vault::Item)> for GetItemDto {
    fn from((id, item): (vault::ItemId, &vault::Item)) -> Self {
        // 1. Traducir la clase del elemento.
        let item_type: GetItemTypeDto = item.item_type().into();

        // 2. Armar lo que ve el detalle, con copias de los textos.
        Self {
            id: id.to_string(),
            name: item.name().to_string(),
            notes: item.notes().to_string(),
            item_type,
        }
    }
}

/// La clase de un elemento, con lo que el detalle muestra de esa clase. En Kotlin es la
/// `sealed class` `GetItemTypeDto`.
#[derive(uniffi::Enum)]
pub enum GetItemTypeDto {
    /// Lo que el detalle muestra de una cuenta.
    Account(GetAccountDto),
}

/// Traduce la clase de un elemento del núcleo a lo que muestra el detalle.
impl From<&vault::ItemType> for GetItemTypeDto {
    fn from(item_type: &vault::ItemType) -> Self {
        match item_type {
            vault::ItemType::Account(account) => {
                // 1. Traducir lo que el detalle muestra de la cuenta.
                let account: GetAccountDto = account.into();

                // 2. Envolverlo en la variante del puente.
                GetItemTypeDto::Account(account)
            }
        }
    }
}

// ------------------------
// |  EDITAR UN ELEMENTO  |
// ------------------------

/// Los cambios que manda la app para editar un elemento. Cada campo es opcional: `None` (en
/// Kotlin, `null`) significa «no lo cambies» y `Some` trae el valor nuevo.
#[derive(uniffi::Record)]
pub struct UpdateItemDto {
    /// Nombre nuevo, o `None` para dejar el que tiene.
    pub name: Option<String>,
    /// Notas nuevas, o `None` para dejar las que tiene.
    pub notes: Option<String>,
    /// Los cambios en los datos propios de la clase, o `None` para no tocarlos.
    pub item_type: Option<UpdateItemTypeDto>,
}

/// Traduce los cambios de un elemento a los del núcleo.
///
/// # Errors
///
/// - El [`MobileError`] del sitio, si llega un sitio nuevo para la cuenta y no es válido.
impl TryFrom<UpdateItemDto> for vault::UpdateItemDto {
    type Error = MobileError;

    fn try_from(input: UpdateItemDto) -> Result<Self, Self::Error> {
        // 1. Traducir el nombre, si llegó uno nuevo.
        let name = input.name.map(|username| username.into());

        // 2. Traducir las notas, si llegaron nuevas.
        let notes = input.notes.map(|notes| notes.into());

        // 3. Traducir los cambios de la clase, si llegaron. Puede fallar por el sitio.
        let item_type: Option<vault::UpdateItemTypeDto> = match input.item_type {
            Some(item_type) => Some(item_type.try_into()?),
            None => None,
        };

        // 4. Armar los cambios del núcleo.
        Ok(Self {
            name,
            notes,
            item_type,
        })
    }
}

/// Los cambios en una clase concreta de elemento.
#[derive(uniffi::Enum)]
pub enum UpdateItemTypeDto {
    /// Los cambios en una cuenta.
    Account(UpdateAccountDto),
}

/// Traduce los cambios de la clase de un elemento a los del núcleo.
///
/// # Errors
///
/// - El [`MobileError`] del sitio, si la clase es una cuenta y llega un sitio nuevo que no es
///   válido.
impl TryFrom<UpdateItemTypeDto> for vault::UpdateItemTypeDto {
    type Error = MobileError;

    fn try_from(input: UpdateItemTypeDto) -> Result<Self, Self::Error> {
        match input {
            UpdateItemTypeDto::Account(account) => {
                // 1. Traducir los cambios de la cuenta.
                let account: vault::UpdateAccountDto = account.try_into()?;

                // 2. Envolverlos en la variante del núcleo.
                Ok(vault::UpdateItemTypeDto::Account(account))
            }
        }
    }
}

// --------------------------
// |  EXPONER LOS SECRETOS  |
// --------------------------

/// Los secretos de un elemento, según su clase: lo que la app muestra al pulsar el ojo. En
/// Kotlin es la `sealed class` `ExposeItemTypeDto`.
///
/// Solo lleva los secretos. El nombre, las notas y lo que no es secreto ya los trae
/// [`GetItemDto`].
#[derive(uniffi::Enum)]
pub enum ExposeItemTypeDto {
    /// Los secretos de una cuenta.
    Account(ExposeAccountDto),
}

/// Traduce la clase de un elemento del núcleo a sus secretos.
impl From<&vault::ItemType> for ExposeItemTypeDto {
    fn from(item_type: &vault::ItemType) -> Self {
        match item_type {
            vault::ItemType::Account(account) => {
                // 1. Sacar los secretos de la cuenta.
                let account: ExposeAccountDto = account.into();

                // 2. Envolverlos en la variante del puente.
                ExposeItemTypeDto::Account(account)
            }
        }
    }
}
