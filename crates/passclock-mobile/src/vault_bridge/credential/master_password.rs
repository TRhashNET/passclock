//! # Uso
//!
//! ¿Cómo se prepara la contraseña maestra que manda la app para abrir la bóveda?
//!
//! Con la función de este módulo, que comprueba sus reglas y la convierte en una credencial.

use passclock::secret::MasterPassword;
use passclock::vault::VaultCredential;

use crate::MobileError;

/// # Uso
///
/// ¿Cómo se convierte la contraseña maestra que escribió la persona en una credencial del núcleo?
///
/// Se convierte de acuerdo con los siguientes pasos:
///
/// 1. Se prepara la contraseña maestra, que comprueba sus reglas.
/// 2. Se envuelve en su variante del núcleo.
///
/// # Parámetros
///
/// - `value`: la contraseña maestra, tal como la escribió la persona.
///
/// # Errores
///
/// - [`MobileError::EmptySecretError`] si está vacía o solo tiene espacios.
/// - [`MobileError::ControlCharacterError`] si lleva caracteres de control.
/// - [`MobileError::SecretTooShortError`] si es demasiado corta.
///
/// # Return
///
/// La credencial del núcleo, lista para abrir la bóveda.
pub(super) fn prepare_credential(value: String) -> Result<VaultCredential, MobileError> {
    // 1. Preparar la contraseña maestra.
    let master_password: MasterPassword = MasterPassword::new(value)?;

    // 2. Envolverla en la variante del núcleo.
    Ok(VaultCredential::MasterPassword(master_password))
}
