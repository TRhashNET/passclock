//! # Uso
//!
//! ¿Cómo le dice la app al puente con qué credencial quiere abrir la bóveda?
//!
//! Con el enum de este módulo, que es la versión del puente de la credencial del núcleo.

use passclock::secret::MasterPassword;
use passclock::vault::VaultCredential;

use crate::MobileError;

/// # Uso
///
/// ¿Con qué intenta abrir la bóveda la persona?
///
/// Con uno de los tipos de credencial que existen, tal como lo manda la app, todavía sin preparar.
/// No implementa `Debug`, porque lleva un secreto. En Kotlin es la `sealed class`
/// `VaultCredentialDto`.
#[derive(uniffi::Enum)]
pub enum VaultCredentialDto {
    /// La contraseña maestra, tal como la escribió la persona.
    MasterPassword(String),
}

impl TryFrom<VaultCredentialDto> for VaultCredential {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierte la credencial que manda la app en la del núcleo?
    ///
    /// Según su tipo. La contraseña maestra se prepara con `MasterPassword::new` y se envuelve en
    /// su variante del núcleo.
    ///
    /// # Parámetros
    ///
    /// - `input`: la credencial tal como la manda la app.
    ///
    /// # Errores
    ///
    /// - [`MobileError::EmptySecretError`] si la contraseña maestra está vacía o solo tiene
    ///   espacios.
    /// - [`MobileError::ControlCharacterError`] si la contraseña maestra lleva caracteres de
    ///   control.
    ///
    /// # Return
    ///
    /// La credencial del núcleo, lista para abrir la bóveda.
    fn try_from(input: VaultCredentialDto) -> Result<Self, Self::Error> {
        match input {
            VaultCredentialDto::MasterPassword(value) => {
                // 1. Preparar la contraseña maestra.
                let master_password: MasterPassword = MasterPassword::new(value)?;

                // 2. Envolverla en la variante del núcleo.
                Ok(VaultCredential::MasterPassword(master_password))
            }
        }
    }
}
