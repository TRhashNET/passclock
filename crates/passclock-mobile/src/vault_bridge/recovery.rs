//! # Uso
//!
//! ¿Cómo le dice la app al puente de qué forma se recupera el acceso a la bóveda?
//!
//! Con el enum de este módulo, que es la versión del puente de [`RecoveryAccess`], el del núcleo.

use passclock::secret::{MasterPassword, RecoveryCode};
use passclock::vault::RecoveryAccess;

use crate::MobileError;

/// # Uso
///
/// ¿De qué forma recupera el acceso la persona, y con qué credenciales nuevas se queda?
///
/// Lo dice la variante, que lleva dentro todas las credenciales que hay que cambiar en ese caso,
/// tal como las manda la app, todavía sin preparar. Van juntas para que la app no pueda mandar una
/// y olvidarse de la otra.
///
/// No implementa `Debug`, porque lleva secretos. En Kotlin es la `sealed class`
/// `RecoveryAccessDto`.
#[derive(uniffi::Enum)]
pub enum RecoveryAccessDto {
    /// La persona entró con su código de recuperación.
    RecoveryCode {
        /// La contraseña maestra nueva, tal como la escribió la persona.
        master_password: String,

        /// El código de recuperación nuevo, que la persona ya guardó.
        recovery_code: String,
    },
}

impl TryFrom<RecoveryAccessDto> for RecoveryAccess {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierte la forma de recuperar el acceso que manda la app en la del núcleo?
    ///
    /// Se convierte de acuerdo con los siguientes pasos:
    ///
    /// 1. Se preparan la contraseña maestra y el código de recuperación nuevos, y se comprueban sus
    ///    reglas.
    /// 2. Se envuelven los dos en la variante del núcleo.
    ///
    /// # Parámetros
    ///
    /// - `input`: la forma de recuperar el acceso, tal como la manda la app.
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
    /// La forma de recuperar el acceso del núcleo, con sus credenciales listas.
    fn try_from(input: RecoveryAccessDto) -> Result<Self, Self::Error> {
        match input {
            RecoveryAccessDto::RecoveryCode {
                master_password,
                recovery_code,
            } => {
                // 1. Preparar la contraseña maestra y el código de recuperación nuevos.
                let master_password: MasterPassword = MasterPassword::new(master_password)?;
                let recovery_code: RecoveryCode = RecoveryCode::new(recovery_code)?;

                // 2. Envolverlos en la variante del núcleo.
                Ok(RecoveryAccess::RecoveryCode {
                    master_password,
                    recovery_code,
                })
            }
        }
    }
}
