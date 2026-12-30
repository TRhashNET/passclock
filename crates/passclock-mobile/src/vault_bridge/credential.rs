//! # Uso
//!
//! ¿Cómo le dice la app al puente con qué credencial quiere abrir la bóveda?
//!
//! Con el enum de este módulo, que es la versión del puente de la credencial del núcleo. Las que
//! llevan un texto de la persona se preparan cada una en su propio archivo.

mod master_password;
mod recovery_code;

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

    /// El código de recuperación, tal como lo escribió la persona.
    RecoveryCode(String),

    /// La huella o la cara de la persona. No lleva ningún dato: el sistema la comprueba y solo
    /// entonces el chip acepta calcular.
    Biometric,
}

impl TryFrom<VaultCredentialDto> for VaultCredential {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierte la credencial que manda la app en la del núcleo?
    ///
    /// Según su tipo. La contraseña maestra y el código de recuperación se preparan en su propio
    /// archivo, que comprueba sus reglas. La biometría no lleva ningún dato, así que solo se cambia
    /// por su variante del núcleo.
    ///
    /// # Parámetros
    ///
    /// - `input`: la credencial tal como la manda la app.
    ///
    /// # Errores
    ///
    /// - [`MobileError::EmptySecretError`] si la contraseña maestra o el código de recuperación
    ///   están vacíos o solo tienen espacios.
    /// - [`MobileError::ControlCharacterError`] si la contraseña maestra lleva caracteres de
    ///   control.
    /// - [`MobileError::SecretTooShortError`] si la contraseña maestra es demasiado corta.
    /// - [`MobileError::InvalidRecoveryCodeError`] si el código de recuperación está incompleto o
    ///   mal escrito.
    ///
    /// # Return
    ///
    /// La credencial del núcleo, lista para abrir la bóveda.
    fn try_from(input: VaultCredentialDto) -> Result<Self, Self::Error> {
        match input {
            VaultCredentialDto::MasterPassword(value) => master_password::prepare_credential(value),
            VaultCredentialDto::RecoveryCode(value) => recovery_code::prepare_credential(value),
            VaultCredentialDto::Biometric => Ok(VaultCredential::Biometric),
        }
    }
}
