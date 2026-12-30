//! # Uso
//!
//! ¿Qué hacen las apps de Android e iOS con el código de recuperación fuera de la bóveda?
//!
//! Tres cosas, y cada una tiene su función: convertirlo en el texto de su archivo, sacarlo de ese
//! texto y comprobar que la persona lo guardó.
//!
//! Aquí solo se trabaja con textos. Crear el archivo `passclock.txt`, compartirlo o abrirlo es cosa
//! de la app. Ninguna función recuerda el código: al terminar, Rust borra el suyo de la memoria, y
//! por eso la app lo entrega en cada llamada.

use passclock::secret::RecoveryCode;

use crate::MobileError;

/// # Uso
///
/// ¿Qué escribe la app en el archivo donde la persona guarda su código de recuperación?
///
/// El texto que devuelve esta función, que se prepara de acuerdo con los siguientes pasos:
///
/// 1. Se prepara el código, que comprueba que está bien escrito.
/// 2. Se convierte en el texto de su archivo, y se copia para que pueda cruzar a la app.
///
/// Lo que devuelve es una copia en claro que ya no se borra de la memoria al soltarse (decisión
/// 0006).
///
/// # Parámetros
///
/// - `recovery_code`: el código de recuperación que entregó `generate_recovery_code`.
///
/// # Errores
///
/// - [`MobileError::EmptySecretError`] si el código está vacío o solo tiene espacios.
/// - [`MobileError::InvalidRecoveryCodeError`] si el código está incompleto o mal escrito.
///
/// # Return
///
/// El texto completo del archivo, con el código entero en claro.
#[uniffi::export]
pub fn recovery_code_to_file_text(recovery_code: String) -> Result<String, MobileError> {
    // 1. Preparar el código de recuperación.
    let recovery_code: RecoveryCode = RecoveryCode::new(recovery_code)?;

    // 2. Convertirlo en el texto de su archivo, y copiarlo para que pueda cruzar a la app.
    Ok(recovery_code.to_file_text().to_string())
}

/// # Uso
///
/// ¿Cómo saca la app el código de recuperación del archivo que eligió la persona?
///
/// La app lee el archivo y entrega su texto. El código se saca de él de acuerdo con los siguientes
/// pasos:
///
/// 1. Se comprueba que es un archivo de recuperación, y se lee el código que lleva.
/// 2. Se copia a un texto, para que pueda cruzar a la app.
///
/// Solo sirve para el texto de un archivo. Si la persona escribe el código a mano, la app lo
/// entrega directamente en `VaultCredentialDto::RecoveryCode` al abrir la bóveda.
///
/// Lo que devuelve es una copia en claro que ya no se borra de la memoria al soltarse (decisión
/// 0006).
///
/// # Parámetros
///
/// - `file_text`: el texto completo del archivo, sin cambiarle nada.
///
/// # Errores
///
/// - [`MobileError::InvalidRecoveryFileError`] si el archivo no es un archivo de recuperación.
/// - [`MobileError::IncompatibleRecoveryFileError`] si esta app no sabe leer esa versión del
///   archivo.
/// - [`MobileError::EmptySecretError`] si debajo de la primera línea no hay nada.
/// - [`MobileError::InvalidRecoveryCodeError`] si el código está incompleto o mal escrito.
///
/// # Return
///
/// El código de recuperación, en claro. Si es el de esta bóveda solo se sabe al intentar abrirla
/// con él.
#[uniffi::export]
pub fn recovery_code_from_file_text(file_text: String) -> Result<String, MobileError> {
    // 1. Sacar el código de recuperación del texto del archivo.
    let recovery_code: RecoveryCode = RecoveryCode::from_file_text(file_text)?;

    // 2. Copiarlo a un texto, para que pueda cruzar a la app.
    Ok(recovery_code.expose().to_string())
}

/// # Uso
///
/// ¿Cómo comprueba la app que la persona guardó su código de recuperación?
///
/// Le pide los 8 últimos caracteres, con el código ya oculto, y los comprueba de acuerdo con los
/// siguientes pasos:
///
/// 1. Se prepara el código, que comprueba que está bien escrito.
/// 2. Se compara el final del código con lo que escribió la persona.
///
/// La app la llama antes de crear la bóveda y antes de recuperar el acceso, para no dejar a nadie
/// con un código que no tiene.
///
/// # Parámetros
///
/// - `recovery_code`: el código de recuperación completo, que solo tiene la app: la bóveda no lo
///   guarda.
/// - `typed`: los 8 caracteres que escribió la persona, sin espacios y en mayúsculas o minúsculas.
///
/// # Errores
///
/// - [`MobileError::EmptySecretError`] si el código está vacío o solo tiene espacios.
/// - [`MobileError::InvalidRecoveryCodeError`] si el código está incompleto o mal escrito.
///
/// Los dos hablan de `recovery_code`. Que la persona se equivoque en `typed` no es un error: la
/// función devuelve `false`.
///
/// # Return
///
/// `true` si lo que escribió la persona coincide con el final del código.
#[uniffi::export]
pub fn confirm_recovery_code_saved(
    recovery_code: String,
    typed: String,
) -> Result<bool, MobileError> {
    // 1. Preparar el código de recuperación.
    let recovery_code: RecoveryCode = RecoveryCode::new(recovery_code)?;

    // 2. Comprobar que lo que escribió la persona coincide con el final del código.
    Ok(recovery_code.confirm_saved(typed))
}
