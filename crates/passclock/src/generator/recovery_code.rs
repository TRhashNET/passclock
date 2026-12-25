//! # Uso
//!
//! ¿Cómo se genera un código de recuperación?
//!
//! Con `generate_recovery_code`, que elige al azar sus caracteres. Lo que es un código de
//! recuperación está en `secret`; aquí solo se crea.

use crate::secret::{RECOVERY_CODE_LENGTH, RecoveryCode};

use super::GeneratorError;
use super::random_text::random_text;

/// # Uso
///
/// ¿Con qué caracteres se forma un código de recuperación?
///
/// Con los 16 del hexadecimal: las cifras y las letras de la A a la F.
const HEX_DIGITS: &[u8] = b"0123456789ABCDEF";

/// # Uso
///
/// ¿Cómo se genera un código de recuperación nuevo?
///
/// El código se genera de acuerdo con los siguientes pasos:
///
/// 1. Se eligen al azar sus 64 caracteres. Cada uno tiene 16 posibilidades, así que el código es
///    tan difícil de adivinar como 32 bytes al azar.
/// 2. Se convierten en un `RecoveryCode`, que los protege en la memoria.
///
/// La llama la app durante la introducción, antes de que exista la bóveda, porque `Vault::new` pide
/// el código ya creado. Un código que no llega a usarse no abre nada.
///
/// # Errores
///
/// - [`GeneratorError::OsError`] si el sistema operativo no pudo entregar bytes al azar.
///
/// # Return
///
/// El código de recuperación nuevo.
pub fn generate_recovery_code() -> Result<RecoveryCode, GeneratorError> {
    // 1. Elegir los caracteres al azar.
    let text: String = random_text(HEX_DIGITS, RECOVERY_CODE_LENGTH)?;

    // 2. Convertirlos en un RecoveryCode, que los protege en la memoria.
    let recovery_code: RecoveryCode = RecoveryCode::new(text)
        .expect("El texto generado tiene que ser un código de recuperación válido");

    Ok(recovery_code)
}
