//! # Uso
//!
//! ¿Cómo le dice la app al puente con qué credencial quiere abrir la bóveda?
//!
//! Con el enum de este módulo, que es la versión del puente de la credencial del núcleo.

use passclock::secret::MasterPassword;
use passclock::vault::VaultLockCredential;

use crate::MobileError;

/// # Uso
///
/// ¿Con qué intenta abrir la bóveda la persona?
///
/// Con una de las clases de credencial que existen, tal como la manda la app, todavía sin
/// preparar. No implementa `Debug`, porque lleva un secreto.
#[derive(uniffi::Enum)]
pub enum VaultLockCredentialDto {
    /// La contraseña maestra, tal como la escribió la persona.
    MasterPassword(String),
}

impl TryFrom<VaultLockCredentialDto> for VaultLockCredential {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierte la credencial que manda la app en la del núcleo?
    ///
    /// Según su clase. La maestra se prepara con `MasterPassword::new` y se envuelve en su
    /// credencial.
    ///
    /// # Errores
    ///
    /// - [`MobileError::EmptySecretError`] si la maestra está vacía o solo tiene espacios.
    /// - [`MobileError::ControlCharacterError`] si la maestra lleva caracteres de control.
    fn try_from(input: VaultLockCredentialDto) -> Result<Self, Self::Error> {
        match input {
            VaultLockCredentialDto::MasterPassword(value) => {
                // 1. Preparar la maestra.
                let master_password: MasterPassword = MasterPassword::new(value)?;

                // 2. Envolverla en la variante del núcleo.
                Ok(VaultLockCredential::MasterPassword(master_password))
            }
        }
    }
}
