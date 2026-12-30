//! # Uso
//!
//! ¿Qué hacen las apps de Android e iOS con la contraseña maestra antes de tener una bóveda?
//!
//! Una sola cosa: preguntar si vale. Las reglas las pone el núcleo, para que sean las mismas aquí
//! y al crear la bóveda.

use passclock::secret::MasterPassword;

use crate::MobileError;

/// # Uso
///
/// ¿Cómo sabe la app que una contraseña maestra vale antes de crear la bóveda con ella?
///
/// Se lo pregunta a esta función, que la comprueba de acuerdo con los siguientes pasos:
///
/// 1. Se crea la contraseña maestra, que es lo que aplica todas las reglas.
/// 2. Si se pudo crear, no se devuelve nada: Rust la borra de la memoria enseguida.
///
/// La app la llama cuando la persona elige su contraseña maestra, antes de enseñarle el código de
/// recuperación. Sin esto, el error saldría al crear la bóveda, cuando la persona ya guardó un
/// código que no le serviría.
///
/// # Parámetros
///
/// - `master_password`: la contraseña maestra que eligió la persona, tal como la escribió.
///
/// # Errores
///
/// - [`MobileError::ControlCharacterError`] si lleva caracteres de control, como el tabulador.
/// - [`MobileError::EmptySecretError`] si está vacía o solo tiene espacios.
/// - [`MobileError::SecretTooShortError`] si no llega a la longitud mínima.
#[uniffi::export]
pub fn check_master_password(master_password: String) -> Result<(), MobileError> {
    // 1. Crear la contraseña maestra. Si se puede crear, es que vale; si no, devuelve el error.
    MasterPassword::new(master_password)?;

    // 2. Devolver Ok, que significa que la contraseña maestra es válida.
    Ok(())
}
