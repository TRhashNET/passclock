//! # Uso
//!
//! ¿Cómo cruza la plataforma de una app entre la app y el núcleo?
//!
//! Con el enum de este módulo y sus dos traducciones.

use passclock::vault;

/// # Uso
///
/// ¿En qué plataforma vive una app?
///
/// En una de las variantes de este enum. En Kotlin es el enum `Platform`.
#[derive(uniffi::Enum)]
pub enum Platform {
    /// Android: la app se reconoce por el nombre de su paquete.
    Android,
    /// iOS: la app se reconoce por su *bundle ID*.
    Ios,
}

impl From<Platform> for vault::Platform {
    /// # Uso
    ///
    /// ¿Cómo se convierte la plataforma que manda la app en la del núcleo?
    ///
    /// Variante por variante: cada una tiene su pareja en el núcleo.
    ///
    /// # Parámetros
    ///
    /// - `platform`: la plataforma tal como la manda la app.
    ///
    /// # Return
    ///
    /// La plataforma del núcleo.
    fn from(platform: Platform) -> Self {
        match platform {
            Platform::Android => vault::Platform::Android,
            Platform::Ios => vault::Platform::Ios,
        }
    }
}

impl From<vault::Platform> for Platform {
    /// # Uso
    ///
    /// ¿Cómo se convierte la plataforma del núcleo en la que ve la app?
    ///
    /// Variante por variante: cada una tiene su pareja en el puente.
    ///
    /// # Parámetros
    ///
    /// - `platform`: la plataforma del núcleo.
    ///
    /// # Return
    ///
    /// La plataforma tal como la ve la app.
    fn from(platform: vault::Platform) -> Self {
        match platform {
            vault::Platform::Android => Platform::Android,
            vault::Platform::Ios => Platform::Ios,
        }
    }
}
