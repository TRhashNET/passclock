//! # Uso
//!
//! ¿Cómo cruza el servicio de una cuenta entre la app y el núcleo?
//!
//! Con el enum de este módulo y sus dos traducciones.

mod platform;

use passclock::vault;

use platform::Platform;

/// # Uso
///
/// ¿Dónde se usa una cuenta, tal como lo manda la app?
///
/// En una web o en una app: qué es y su texto. En Kotlin es la `sealed class` `Service`.
#[derive(uniffi::Enum)]
pub enum Service {
    /// Una web: lo que escribió la persona o lo que entregó el navegador (dominio, dirección o IP).
    Web { address: String },
    /// Una app, con la plataforma donde vive y su identificador.
    App { platform: Platform, id: String },
}

impl TryFrom<Service> for vault::Service {
    type Error = vault::ServiceError;

    /// # Uso
    ///
    /// ¿Cómo se convierte el servicio que manda la app en el del núcleo?
    ///
    /// Con los constructores del núcleo, que lo validan: `Service::web` para una web o una IP, y
    /// `Service::app` para una app.
    ///
    /// # Parámetros
    ///
    /// - `service`: el servicio tal como lo manda la app.
    ///
    /// # Errores
    ///
    /// - El [`vault::ServiceError`] que corresponda, si el servicio no es válido.
    ///
    /// # Return
    ///
    /// El servicio del núcleo, ya validado.
    fn try_from(service: Service) -> Result<Self, Self::Error> {
        match service {
            Service::Web { address } => vault::Service::web(&address),
            Service::App { platform, id } => {
                let platform: vault::Platform = platform.into();
                vault::Service::app(platform, &id)
            }
        }
    }
}

impl From<&vault::Service> for Service {
    /// # Uso
    ///
    /// ¿Cómo se convierte el servicio del núcleo en el que ve la app?
    ///
    /// Se copia su texto. Una IP vuelve como web, porque en la app las dos se escriben en el
    /// mismo campo.
    ///
    /// # Parámetros
    ///
    /// - `service`: el servicio del núcleo, prestado.
    ///
    /// # Return
    ///
    /// El servicio tal como lo ve la app.
    fn from(service: &vault::Service) -> Self {
        match service {
            vault::Service::Web(address) => Service::Web {
                address: address.as_str().to_string(),
            },
            vault::Service::Ip(address) => Service::Web {
                address: address.as_str().to_string(),
            },
            vault::Service::App { platform, id } => {
                let platform: Platform = (*platform).into();
                Service::App {
                    platform,
                    id: id.as_str().to_string(),
                }
            }
        }
    }
}
