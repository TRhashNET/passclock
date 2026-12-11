//! Data Transfer Object (DTO) de un item de la bóveda.
//!
//! Un DTO es una estructura que contiene los datos de un item, pero no tiene la lógica de negocio que tiene el item.
//! Se usa para recibir los datos digitados por el usuario.
//!
//! Esta estructura es general, y puede contener datos de cualquier tipo de item.
//! Por eso, el campo `item_type` es un enum que indica qué tipo de item es, y contiene los datos propios de ese tipo de item.

use zeroize::Zeroizing;

use super::{ItemError, ItemField};
use crate::vault::{CreateAccountDto, UpdateAccountDto};

/// Caracteres mínimos que debe tener el nombre de un item.
const MIN_FIELD_LENGTH: usize = 3;

/// Los datos para crear un item de la bóveda.
pub struct CreateItemDto {
    /// Nombre con el que el usuario reconoce el item.
    pub name: Zeroizing<String>,

    /// Notas que el usuario quiera guardar para el item.
    pub notes: Zeroizing<String>,

    /// La clase del item, con el DTO de sus datos propios.
    pub item_type: CreateItemTypeDto,
}

/// La clase de un item, con el DTO de esa clase.
pub enum CreateItemTypeDto {
    /// Los datos de una cuenta.
    Account(CreateAccountDto),
}

/// Los datos para editar un item de la bóveda. Cada campo es opcional: `None` significa «no lo
/// cambies» y `Some` trae el valor nuevo.
pub struct UpdateItemDto {
    /// Nombre nuevo del item, o `None` para dejar el que tiene.
    pub name: Option<Zeroizing<String>>,

    /// Notas nuevas del item, o `None` para dejar las que tiene.
    pub notes: Option<Zeroizing<String>>,

    /// Los cambios en los datos propios de la clase, o `None` para no tocarlos.
    pub item_type: Option<UpdateItemTypeDto>,
}

/// La clase de un item, con el DTO para editar esa clase.
pub enum UpdateItemTypeDto {
    /// Los cambios en una cuenta.
    Account(UpdateAccountDto),
}

impl CreateItemDto {
    /// Comprueba que los datos cumplan las reglas de un item.
    ///
    /// # Errors
    ///
    /// - [`ItemError::FieldTooShort`] si el nombre tiene menos de [`MIN_FIELD_LENGTH`]
    ///   caracteres, sin contar los espacios de los extremos.
    pub(super) fn validate(&self) -> Result<(), ItemError> {
        check_min_length(&self.name, ItemField::Name)?;

        Ok(())
    }
}

impl UpdateItemDto {
    /// Comprueba que los datos que llegan cumplan las reglas de un item. Los campos en `None` no
    /// se revisan, porque no cambian.
    ///
    /// # Errors
    ///
    /// - [`ItemError::FieldTooShort`] si llega un nombre con menos de [`MIN_FIELD_LENGTH`]
    ///   caracteres, sin contar los espacios de los extremos.
    pub(super) fn validate(&self) -> Result<(), ItemError> {
        // Llegó un nombre nuevo: se revisa.
        if let Some(name) = &self.name {
            check_min_length(name, ItemField::Name)?;
        }

        Ok(())
    }
}

/// Comprueba que `text` tenga al menos [`MIN_FIELD_LENGTH`] caracteres, sin contar los espacios
/// de los extremos.
///
/// # Errors
///
/// - [`ItemError::FieldTooShort`] con el `field` recibido, si tiene menos.
fn check_min_length(text: &str, field: ItemField) -> Result<(), ItemError> {
    if text.trim().chars().count() < MIN_FIELD_LENGTH {
        return Err(ItemError::FieldTooShort(field));
    }

    Ok(())
}
