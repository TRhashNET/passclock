//! # Uso
//!
//! ¿Cómo le dice la app al núcleo que el chip no pudo hacer un cálculo?
//!
//! Con el error de este módulo y sus traducciones.

use std::fmt;

use passclock::vault::CryptoError;

/// # Uso
///
/// ¿Qué puede salir mal al pedirle un cálculo al chip?
///
/// Dos cosas, separadas según lo que se puede hacer después: que haya que rehacer el candado, o que
/// baste con volver a intentarlo. En Kotlin es `DeviceChipException`, y la lanza la app. Va al revés
/// que [`MobileError`](crate::MobileError), que sale del núcleo hacia la app.
#[derive(Debug, uniffi::Error)]
pub enum DeviceChipError {
    /// La llave del chip ya no existe o quedó inutilizada. Reintentar no sirve.
    KeyLost,

    /// El chip no pudo hacer el cálculo esta vez. Se puede volver a intentar.
    DeviceFailed,
}

impl fmt::Display for DeviceChipError {
    /// # Uso
    ///
    /// ¿Qué texto tiene cada error?
    ///
    /// Uno corto para quien programa. La persona no lo ve nunca, y está porque UniFFI exige que
    /// cada error tenga el suyo.
    ///
    /// # Parámetros
    ///
    /// - `f`: dónde se escribe el texto.
    ///
    /// # Errores
    ///
    /// - [`fmt::Error`] si no se pudo escribir en `f`.
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            DeviceChipError::KeyLost => write!(f, "La llave del chip ya no existe."),
            DeviceChipError::DeviceFailed => write!(f, "El chip no pudo hacer el cálculo."),
        }
    }
}

impl From<DeviceChipError> for CryptoError {
    /// # Uso
    ///
    /// ¿Cómo llega al núcleo un error del chip?
    ///
    /// Variante por variante: cada una tiene su pareja en [`CryptoError`]. Gracias a esta
    /// traducción, el `?` de `DeviceChipBridge` hace la conversión solo.
    ///
    /// # Parámetros
    ///
    /// - `error`: el error que lanzó la app.
    ///
    /// # Return
    ///
    /// El error del núcleo que le corresponde.
    fn from(error: DeviceChipError) -> Self {
        match error {
            DeviceChipError::KeyLost => CryptoError::ChipKeyLost,
            DeviceChipError::DeviceFailed => CryptoError::ChipFailed,
        }
    }
}

impl From<uniffi::UnexpectedUniFFICallbackError> for DeviceChipError {
    /// # Uso
    ///
    /// ¿Qué pasa si la app lanza una excepción que no es ninguna de las previstas?
    ///
    /// UniFFI la entrega como `UnexpectedUniFFICallbackError`, y aquí se convierte en
    /// [`DeviceChipError::DeviceFailed`]. Sin esta traducción, Rust entraría en pánico.
    ///
    /// # Parámetros
    ///
    /// - `_error`: el fallo que entrega UniFFI. Su texto no se usa.
    ///
    /// # Return
    ///
    /// Siempre [`DeviceChipError::DeviceFailed`].
    fn from(_error: uniffi::UnexpectedUniFFICallbackError) -> Self {
        DeviceChipError::DeviceFailed
    }
}
