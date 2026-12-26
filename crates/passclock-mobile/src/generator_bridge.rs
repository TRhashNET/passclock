//! # Uso
//!
//! ¿Cómo piden las apps de Android e iOS un secreto generado al azar?
//!
//! Con las funciones de este módulo, que llaman al generador del núcleo: una da contraseñas y la
//! otra, códigos de recuperación.

use passclock::generator;
use passclock::secret::RecoveryCode;

use crate::MobileError;

/// Genera una contraseña de `length` caracteres con el generador del nucleo.
///
/// `length` llega como `u8` porque UniFFI no admite `usize` ya que su tamaño depende
/// de la arquitectura del sistema y Kotlin y Swift no tienen un tipo equivalente
///
/// # Errors
///
/// - [`MobileError::InvalidPasswordLengthError`] si `length` no está entre
///   [`generator::MIN_PASSWORD_LENGTH`] y [`generator::MAX_PASSWORD_LENGTH`].
/// - [`MobileError::PasswordGenerationError`] si el sistema operativo no puede entregar bytes
///   aleatorios.
#[uniffi::export]
pub fn generate_password(length: u8) -> Result<String, MobileError> {
    let length: usize = usize::from(length);
    let password: String = generator::generate_password(length)?;
    Ok(password)
}

/// # Uso
///
/// ¿De dónde saca la app el código de recuperación de una bóveda nueva?
///
/// Se lo pide a esta función, que lo prepara de acuerdo con los siguientes pasos:
///
/// 1. Se genera el código en el núcleo, al azar.
/// 2. Se copia a un texto, que es lo que puede cruzar a la app.
///
/// La app la llama antes de crear la bóveda, para que la persona guarde su código primero. Después
/// se lo entrega a `VaultBridge::new`. Un código que no llega a usarse no abre nada.
///
/// Lo que devuelve es una copia en claro que cruza a la app y que ya no se borra de la memoria al
/// soltarse (decisión 0006).
///
/// # Errores
///
/// - [`MobileError::PasswordGenerationError`] si el sistema operativo no pudo entregar bytes al
///   azar.
///
/// # Return
///
/// El código de recuperación nuevo, en claro.
#[uniffi::export]
pub fn generate_recovery_code() -> Result<String, MobileError> {
    // 1. Generar el código de recuperación en el núcleo.
    let recovery_code: RecoveryCode = generator::generate_recovery_code()?;

    // 2. Copiarlo a un texto, que es lo que puede cruzar a la app.
    Ok(recovery_code.expose().to_string())
}
