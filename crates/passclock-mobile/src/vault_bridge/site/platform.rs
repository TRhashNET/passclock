//! La plataforma de una app, tal como cruza entre la app y el núcleo, y su traducción.

use passclock::vault;

/// La plataforma de una aplicacion. En kotlin es el enum `Platform`.
#[derive(uniffi::Enum)]
pub enum Platform {
    /// Android: la app se reconoce por el nombre de su paquete.
    Android,
    /// iOS: la app se reconoce por su *bundle ID*.
    Ios,
}

///Traduccion de la plataforma de la app de kotlin a la plataforma de la bóveda del núcleo.
impl From<Platform> for vault::Platform {
    fn from(platform: Platform) -> Self {
        match platform {
            Platform::Android => vault::Platform::Android,
            Platform::Ios => vault::Platform::Ios,
        }
    }
}

/// Traduccion del nucleo a la plataforma de la app de kotlin.
impl From<vault::Platform> for Platform {
    fn from(platform: vault::Platform) -> Self {
        match platform {
            vault::Platform::Android => Platform::Android,
            vault::Platform::Ios => Platform::Ios,
        }
    }
}
