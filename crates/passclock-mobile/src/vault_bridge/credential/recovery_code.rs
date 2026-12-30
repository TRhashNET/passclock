//! # Uso
//!
//! ¿Cómo se prepara el código de recuperación que manda la app para abrir la bóveda?
//!
//! Con la función de este módulo, que comprueba sus reglas y lo convierte en una credencial.

use passclock::secret::RecoveryCode;
use passclock::vault::VaultCredential;

use crate::MobileError;

/// # Uso
///
/// ¿Cómo se convierte el código de recuperación que escribió la persona en una credencial del
/// núcleo?
///
/// Se convierte de acuerdo con los siguientes pasos:
///
/// 1. Se prepara el código de recuperación, que comprueba sus reglas.
/// 2. Se envuelve en su variante del núcleo.
///
/// # Parámetros
///
/// - `value`: el código de recuperación, tal como lo escribió la persona.
///
/// # Errores
///
/// - [`MobileError::EmptySecretError`] si está vacío o solo tiene espacios.
/// - [`MobileError::InvalidRecoveryCodeError`] si está incompleto o mal escrito.
///
/// # Return
///
/// La credencial del núcleo, lista para abrir la bóveda.
pub(super) fn prepare_credential(value: String) -> Result<VaultCredential, MobileError> {
    // 1. Preparar el código de recuperación.
    let recovery_code: RecoveryCode = RecoveryCode::new(value)?;

    // 2. Envolverlo en la variante del núcleo.
    Ok(VaultCredential::RecoveryCode(recovery_code))
}
