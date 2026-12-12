//! El sitio de una cuenta, tal como cruza entre la app y el núcleo, y su traducción.

mod platform;

use passclock::vault;

use platform::Platform;

/// El sitio de una cuenta tal como lo manda la app: qué es y su texto. En Kotlin es la
/// `sealed class` `Site`.
#[derive(uniffi::Enum)]
pub enum Site {
    /// Una web: lo que escribió el usuario o lo que entregó el navegador (dominio, dirección o IP).
    Web { address: String },
    /// Una app, con la plataforma donde vive y su identificador.
    App { platform: Platform, id: String },
}

/// Traduccion de los datos del sitio de la app de kotlin a los del núcleo.
impl TryFrom<Site> for vault::Site {
    type Error = vault::SiteError;

    fn try_from(site: Site) -> Result<Self, Self::Error> {
        match site {
            Site::Web { address } => vault::Site::web(&address),
            Site::App { platform, id } => {
                let platform: vault::Platform = platform.into();
                vault::Site::app(platform, &id)
            }
        }
    }
}

/// Traduccion de los datos del sitio del núcleo a los de la app de kotlin.
/// Una IP vuelve como web, con su texto: en la app las dos se escriben en el mismo campo.
impl From<&vault::Site> for Site {
    fn from(site: &vault::Site) -> Self {
        match site {
            vault::Site::Web(address) => Site::Web {
                address: address.as_str().to_string(),
            },
            vault::Site::Ip(address) => Site::Web {
                address: address.as_str().to_string(),
            },
            vault::Site::App { platform, id } => {
                let platform: Platform = (*platform).into();
                Site::App {
                    platform,
                    id: id.as_str().to_string(),
                }
            }
        }
    }
}
