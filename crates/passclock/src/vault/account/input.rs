//! El formulario de una cuenta: los datos para crearla o editarla, y las reglas que deben cumplir.

use zeroize::Zeroizing;

use super::Password;
use crate::vault::VaultError;

/// Caracteres mínimos que deben tener el nombre y el sitio de una cuenta.
const MIN_FIELD_LENGTH: usize = 3;

/// Los datos para crear o editar una cuenta.
///
/// Sus campos son públicos porque solo transporta datos. La cuenta guardada es
/// [`Account`](super::Account).
///
/// Cada texto va dentro de un [`Zeroizing`], para que se borre de la memoria al soltarse,
/// también cuando el formulario se rechaza.
pub struct AccountInput {
    /// Nombre con el que el usuario reconoce la cuenta.
    pub name: Zeroizing<String>,
    /// Sitio o app al que pertenece la cuenta.
    pub site: Zeroizing<String>,
    /// Nombre de usuario o correo con el que iniciar sesión en el sitio o app.
    pub username: Zeroizing<String>,
    /// Contraseña de la cuenta.
    pub password: Password,
    /// Notas que el usuario quiera guardar para la cuenta.
    pub notes: Zeroizing<String>,
}

/// Los campos de [`AccountInput`], para que un error diga cuál de ellos tiene el problema.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AccountInputField {
    /// El nombre de la cuenta.
    Name,
    /// El sitio o app de la cuenta.
    Site,
}

impl AccountInput {
    /// Comprueba que los datos cumplan las reglas de una cuenta.
    ///
    /// # Errors
    ///
    /// - [`VaultError::FieldTooShort`] si el nombre o el sitio tienen menos de
    ///   [`MIN_FIELD_LENGTH`] caracteres, sin contar los espacios de los extremos.
    pub(super) fn validate(&self) -> Result<(), VaultError> {
        check_min_length(&self.name, AccountInputField::Name)?;
        check_min_length(&self.site, AccountInputField::Site)?;

        Ok(())
    }
}

/// Comprueba que `text` tenga al menos [`MIN_FIELD_LENGTH`] caracteres, sin contar los espacios
/// de los extremos.
///
/// # Errors
///
/// - [`VaultError::FieldTooShort`] con el `field` recibido, si tiene menos.
fn check_min_length(text: &str, field: AccountInputField) -> Result<(), VaultError> {
    if text.trim().chars().count() < MIN_FIELD_LENGTH {
        return Err(VaultError::FieldTooShort(field));
    }

    Ok(())
}
