//! # Uso
//!
//! ¿Cómo se crea el servicio de una cuenta?
//!
//! A partir de lo que llega: la dirección de una web o el identificador de una app. Aquí viven el
//! servicio, la plataforma de las apps y sus errores.

mod error;
mod platform;

use serde::{Deserialize, Serialize};
use url::{Host, ParseError, Url};
use zeroize::Zeroizing;

pub use error::ServiceError;
pub use platform::Platform;

/// # Uso
///
/// ¿Qué esquemas tiene la dirección de una web?
///
/// `http` y `https`. Una dirección con otro esquema, como `ftp://` o `mailto:`, no es de una web.
const WEB_SCHEMES: [&str; 2] = ["http", "https"];

/// # Uso
///
/// ¿Dónde se usa una cuenta?
///
/// En un servicio, como Google, WhatsApp o el router de casa. Le dice a la persona de qué
/// servicio es la cuenta y, más adelante, el autocompletado lo comparará para no rellenar la
/// contraseña en una página falsa. Tiene una de tres formas, según cómo se llega a él.
#[derive(Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum Service {
    /// Una web, guardada por su dominio registrable: de `https://accounts.google.com/signin` se
    /// guarda `google.com`.
    Web(Zeroizing<String>),

    /// Una web que se abre con su dirección IP, como `192.168.1.1` o `[::1]`. Se guarda entera:
    /// una IP no tiene dominio registrable que recortar.
    Ip(Zeroizing<String>),

    /// Una app de Android o iOS, con la plataforma donde vive y su identificador.
    App {
        /// La plataforma donde vive la app.
        platform: Platform,

        /// El identificador de la app en su plataforma, como `com.whatsapp`.
        id: Zeroizing<String>,
    },
}

impl Service {
    /// # Uso
    ///
    /// ¿Cómo se crea el servicio de una web?
    ///
    /// A partir de su dirección, que puede llegar completa, como la que se copia del navegador
    /// (`https://accounts.google.com/signin`), o solo con el nombre, como lo entrega Android
    /// (`accounts.google.com`). También acepta direcciones IP (`192.168.1.1`):
    ///
    /// - Con un nombre, lo pasa a minúsculas, convierte las letras no latinas a punycode y se
    ///   queda con el dominio registrable según la Public Suffix List.
    /// - Con una IP, la escribe en su forma estándar y la guarda entera.
    ///
    /// # Guía
    ///
    /// ```text
    /// address: el texto que llega
    ///  │
    ///  ▼
    /// 1. parsed = Url::parse(address)      Ok(url) o Err(motivo)
    ///  │
    ///  ▼
    /// 2. missing_scheme = ¿parsed es Err(RelativeUrlWithoutBase)?
    ///  │
    ///  ▼
    /// 3. host = uno de dos caminos
    ///  ├─ true: nombre o IP sueltos
    ///  │    Host::parse(address)           si falla → InvalidName / InvalidIpAddress
    ///  │
    ///  └─ false: dirección completa
    ///       4. url = parsed?               si Err   → InvalidName / InvalidIpAddress
    ///       5. ¿http o https?              si no    → InvalidScheme
    ///       6. url.host()                  ¿tiene host?
    ///          7. Some(url_host)           si sí    → copia propia con to_owned()
    ///          8. None                     si no    → InvalidName
    ///  │
    ///  ▼
    /// 9. ¿host es una IP?                  si sí    → Service::Ip("192.168.1.1")
    ///  │ no: es un nombre
    ///  ▼
    /// 10. psl::domain_str(nombre)          si None  → InvalidDomain
    ///  │ "accounts.google.com" → "google.com"
    ///  ▼
    /// 11. Service::Web("google.com")
    /// ```
    ///
    /// # Parámetros
    ///
    /// - `address`: la dirección de la web, completa o solo con el nombre.
    ///
    /// # Errores
    ///
    /// - [`ServiceError::InvalidName`] si no es un nombre de web ni una IP: tiene espacios,
    ///   caracteres prohibidos o está vacío.
    /// - [`ServiceError::InvalidIpAddress`] si parece una IP pero está mal escrita, como
    ///   `192.168.1.300` o `[::1`.
    /// - [`ServiceError::InvalidScheme`] si la dirección no es de una web: su esquema no es
    ///   `http` ni `https`.
    /// - [`ServiceError::InvalidDomain`] si no tiene dominio registrable: es una sola palabra,
    ///   como `localhost`.
    ///
    /// # Return
    ///
    /// `Service::Web` con el dominio registrable, o `Service::Ip` con la dirección IP.
    pub fn web(address: &str) -> Result<Self, ServiceError> {
        // 1. Se parsea el texto original como URL.
        // Según la documentación de `url::Url`, una URL es así:
        // url = scheme ":" [ hierarchical | non-hierarchical ] [ "?" query ]? [ "#" fragment ]?
        let parsed: Result<Url, ParseError> = Url::parse(address);

        // 2. Verificamos si falta el esquema. Si falta, el host se puede parsear directamente del
        // texto original. Por eso se compara con `RelativeUrlWithoutBase`, que es el error que
        // devuelve `url::Url` cuando falta el esquema.
        let missing_scheme: bool = parsed == Err(ParseError::RelativeUrlWithoutBase);

        // 3. Surgen dos caminos:
        // - Si falta el esquema, se parsea el host directamente del texto original.
        // - Si no falta, se parsea la URL completa y se obtiene su host.
        let host: Host = if missing_scheme {
            Host::parse(address)?
        } else {
            // 4. Si se llega aquí, lo que llegó es una URL completa.
            let url: Url = parsed?;

            let is_web: bool = WEB_SCHEMES.contains(&url.scheme());

            // 5. Verificamos que el esquema sea el de una web, es decir, `http` o `https`. Si no
            // lo es, se devuelve un error.
            if !is_web {
                return Err(ServiceError::InvalidScheme);
            }

            // 6. Si se llega aquí, la URL tiene un esquema válido para una web.
            let url_host: Host<&str> = match url.host() {
                // 7. La URL tiene un host válido.
                Some(url_host) => url_host,
                // 8. La URL no tiene un host válido: se devuelve un error.
                None => return Err(ServiceError::InvalidName),
            };

            // Se obtiene una copia propia del host, para poder devolverla como resultado.
            url_host.to_owned()
        };

        // 9. Verificamos si el host es una IP o un nombre de dominio. Si es una IP, se devuelve
        // como `Service::Ip`. Si es un nombre, sigue al paso 10.
        let domain: Zeroizing<String> = match host {
            Host::Domain(domain) => Zeroizing::new(domain),
            Host::Ipv4(_) | Host::Ipv6(_) => {
                let ip: Zeroizing<String> = Zeroizing::new(host.to_string());
                return Ok(Self::Ip(ip));
            }
        };

        // 10. Verificamos que el nombre tenga un dominio registrable. Si no lo tiene, se devuelve
        // un error.
        let registrable_domain: &str = match psl::domain_str(&domain) {
            Some(registrable) => registrable,
            None => return Err(ServiceError::InvalidDomain),
        };

        // 11. Se devuelve como `Service::Web`, con el dominio registrable.
        let registrable: Zeroizing<String> = Zeroizing::new(String::from(registrable_domain));

        Ok(Self::Web(registrable))
    }

    /// # Uso
    ///
    /// ¿Cómo se crea el servicio de una app?
    ///
    /// A partir de su plataforma y su identificador: el nombre del paquete en Android o el
    /// *bundle ID* en iOS, como `com.banco.app`. El identificador se comprueba con las reglas de
    /// su plataforma y se guarda entero: no hay dueño que recortar, y `com.banco.app` y
    /// `com.banco.app.beta` son apps distintas. En iOS se pasa a minúsculas, porque ahí
    /// `com.Banco.App` y `com.banco.app` son la misma app.
    ///
    /// # Parámetros
    ///
    /// - `platform`: la plataforma donde vive la app.
    /// - `id`: el identificador de la app en esa plataforma.
    ///
    /// # Errores
    ///
    /// - [`ServiceError::InvalidPlatformIdentifier`] si el identificador no cumple las reglas de
    ///   su plataforma.
    ///
    /// # Return
    ///
    /// `Service::App` con la plataforma y el identificador, listo para guardar.
    pub fn app(platform: Platform, id: &str) -> Result<Self, ServiceError> {
        // 1. Leer el identificador con las reglas de su plataforma. Devuelve un error si no las
        // cumple.
        let parsed_id: Zeroizing<String> = platform.parse(id)?;

        // 2. Armar el servicio de la app.
        Ok(Self::App {
            platform,
            id: parsed_id,
        })
    }
}
