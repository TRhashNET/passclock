//! # Uso
//!
//! ¿Con qué datos se crea o se edita una entrada?
//!
//! Con los DTO de este módulo. Un DTO lleva solo los datos que escribió la persona, sin la lógica
//! de la entrada:
//!
//! 1. Quien usa el núcleo llena el DTO con los datos que escribió la persona.
//! 2. [`VaultEntry`](super::VaultEntry) comprueba con él que los datos cumplan las reglas de una
//!    entrada.
//! 3. Si las cumplen, la entrada se crea con ellos o cambia los suyos.
//!
//! Los datos propios de cada tipo de entrada viajan en el campo `entry_type`, un enum que dice de
//! qué tipo es la entrada y trae el DTO de ese tipo.

use zeroize::Zeroizing;

use super::{VaultEntryError, VaultEntryField};
use crate::vault::{CreateAccountDto, UpdateAccountDto};

/// # Uso
///
/// ¿Cuántos caracteres necesita, como mínimo, el nombre de una entrada?
///
/// Tres, sin contar los espacios de los extremos.
const MIN_FIELD_LENGTH: usize = 3;

/// # Uso
///
/// ¿Qué datos hacen falta para crear una entrada?
///
/// Los de este DTO: el nombre, las notas y el tipo de la entrada con sus datos propios. El
/// identificador no viene aquí, porque lo genera la bóveda.
pub struct CreateVaultEntryDto {
    /// Nombre con el que la persona reconoce la entrada.
    pub name: Zeroizing<String>,

    /// Notas que la persona quiera guardar en la entrada.
    pub notes: Zeroizing<String>,

    /// El tipo de la entrada, con el DTO de sus datos propios.
    pub entry_type: CreateVaultEntryTypeDto,
}

/// # Uso
///
/// ¿De qué tipo es la entrada que se va a crear?
///
/// Lo dice la variante, que además trae el DTO con los datos propios de ese tipo.
pub enum CreateVaultEntryTypeDto {
    /// Los datos de una cuenta nueva.
    Account(CreateAccountDto),
}

/// # Uso
///
/// ¿Qué datos hacen falta para editar una entrada?
///
/// Solo los que cambian. Cada campo es opcional: `None` significa «no lo cambies» y `Some` trae el
/// valor nuevo.
pub struct UpdateVaultEntryDto {
    /// Nombre nuevo de la entrada, o `None` para dejar el que tiene.
    pub name: Option<Zeroizing<String>>,

    /// Notas nuevas de la entrada, o `None` para dejar las que tiene.
    pub notes: Option<Zeroizing<String>>,

    /// Los cambios en los datos propios de su tipo, o `None` para no tocarlos.
    pub entry_type: Option<UpdateVaultEntryTypeDto>,
}

/// # Uso
///
/// ¿De qué tipo es la entrada que se va a editar?
///
/// Lo dice la variante, que además trae el DTO con los cambios propios de ese tipo.
pub enum UpdateVaultEntryTypeDto {
    /// Los cambios en una cuenta.
    Account(UpdateAccountDto),
}

impl CreateVaultEntryDto {
    /// # Uso
    ///
    /// ¿Cumplen sus reglas los datos de la entrada nueva?
    ///
    /// Se comprueba antes de crear la entrada:
    ///
    /// 1. El nombre tiene al menos [`MIN_FIELD_LENGTH`] caracteres, sin contar los espacios de los
    ///    extremos.
    ///
    /// # Errores
    ///
    /// - [`VaultEntryError::FieldTooShort`] si el nombre es más corto.
    ///
    /// # Return
    ///
    /// `Ok(())` si los datos cumplen todas las reglas.
    pub(super) fn validate(&self) -> Result<(), VaultEntryError> {
        check_min_length(&self.name, VaultEntryField::Name)?;

        Ok(())
    }
}

impl UpdateVaultEntryDto {
    /// # Uso
    ///
    /// ¿Cumplen sus reglas los datos que llegan para editar la entrada?
    ///
    /// Se comprueba antes de cambiar la entrada, y solo en los campos que llegan con `Some`; los
    /// que vienen en `None` no se revisan, porque no cambian:
    ///
    /// 1. Si llega un nombre nuevo, tiene al menos [`MIN_FIELD_LENGTH`] caracteres, sin contar los
    ///    espacios de los extremos.
    ///
    /// # Errores
    ///
    /// - [`VaultEntryError::FieldTooShort`] si llega un nombre más corto.
    ///
    /// # Return
    ///
    /// `Ok(())` si los datos que llegan cumplen todas las reglas.
    pub(super) fn validate(&self) -> Result<(), VaultEntryError> {
        // Llegó un nombre nuevo: se revisa.
        if let Some(name) = &self.name {
            check_min_length(name, VaultEntryField::Name)?;
        }

        Ok(())
    }
}

/// # Uso
///
/// ¿Tiene un texto los caracteres mínimos que pide un campo de la entrada?
///
/// Se comprueba así:
///
/// 1. Se quitan los espacios de los extremos.
/// 2. Se cuentan los caracteres que quedan.
/// 3. Se comparan con [`MIN_FIELD_LENGTH`].
///
/// # Parámetros
///
/// - `text`: el texto que escribió la persona.
/// - `field`: el campo al que pertenece el texto, para que el error diga cuál es.
///
/// # Errores
///
/// - [`VaultEntryError::FieldTooShort`] con el `field` recibido, si quedan menos de
///   [`MIN_FIELD_LENGTH`] caracteres.
///
/// # Return
///
/// `Ok(())` si el texto tiene los caracteres suficientes.
fn check_min_length(text: &str, field: VaultEntryField) -> Result<(), VaultEntryError> {
    if text.trim().chars().count() < MIN_FIELD_LENGTH {
        return Err(VaultEntryError::FieldTooShort(field));
    }

    Ok(())
}
