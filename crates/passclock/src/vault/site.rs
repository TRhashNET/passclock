//! El sitio de una cuenta: la web o la app donde se usa. Es lo que el autocompletado compara
//! para no rellenar una contraseña en una página falsa.
mod error;
mod platform;

use serde::{Deserialize, Serialize};
use url::{Host, ParseError, Url};
use zeroize::Zeroizing;

pub use error::SiteError;
pub use platform::Platform;

const WEB_SCHEMES: [&str; 2] = ["http", "https"];

#[derive(Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum Site {
    /// Una web con un dominio válido, como `example.com`.
    Web(Zeroizing<String>),

    /// Una web que se abre con su dirección IP, como `192.168.1.1` o `[::1]`. Se guarda entera:
    /// una IP no tiene dominio registrable que recortar.
    Ip(Zeroizing<String>),

    /// Una app de Android o iOS, con su identificador y la plataforma donde vive.
    App {
        platform: Platform,
        id: Zeroizing<String>,
    },
}

impl Site {
    /// Crea el sitio de una web a partir de su dirección: completa, como la que se copia del
    /// navegador (`https://accounts.google.com/signin`), o solo el nombre, como lo entrega Android
    /// (`accounts.google.com`). También acepta direcciones IP (`192.168.1.1`).
    ///
    /// Con un nombre, lo pasa a minúsculas, convierte las letras no latinas
    /// a punycode y se queda con el dominio registrable según la Public Suffix List.
    ///
    /// Con una IP, la escribe en su forma estándar y la guarda entera.
    ///
    /// # Errors
    ///
    /// - [`SiteError::InvalidName`] No es un nombre de web ni una IP: tiene espacios, caracteres prohibidos o está vacío.
    /// - [`SiteError::InvalidIpAddress`] Parece una IP pero está mal escrita, como `192.168.1.300` o `[::1`.
    /// - [`SiteError::InvalidScheme`] La dirección no es de una web: su esquema no es `http` ni `https`.
    /// - [`SiteError::InvalidDomain`] No tiene dominio registrable: es una sola palabra, como `localhost`.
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
    /// 9. ¿host es una IP?                  si sí    → Site::Ip("192.168.1.1")
    ///  │ no: es un nombre
    ///  ▼
    /// 10. psl::domain_str(nombre)          si None  → InvalidDomain
    ///  │ "accounts.google.com" → "google.com"
    ///  ▼
    /// 11. Site::Web("google.com")
    /// ```
    pub fn web(address: &str) -> Result<Self, SiteError> {
        // 1. Guardamos el texto original y se parsea como URL
        // Segun la documentacion de `url::Url`, una url es asi:
        // url = scheme ":" [ hierarchical | non-hierarchical ] [ "?" query ]? [ "#" fragment ]?
        let parsed: Result<Url, ParseError> = Url::parse(address);

        // 2. Verificamos que el esquema no falte. Si falta, se puede parsear el host directamente del texto original.
        // Por eso se verifica contra el error `RelativeUrlWithoutBase`, que es el que devuelve `url::Url` cuando falta el esquema.
        let missing_scheme: bool = parsed == Err(ParseError::RelativeUrlWithoutBase);

        // 3. Surgen dos caminos:
        // - Si falta el esquema, se parsea el host directamente como texto original.
        // - Si no falta el esquema, se parsea la url completa y se obtiene el host de la url.
        let host: Host = if missing_scheme {
            Host::parse(address)?
        } else {
            // 4. Al llegar aqui es porque lo que llego es una url completa.
            // Se parsea la url completa y se obtiene el host de la url.
            let url: Url = parsed?;

            let is_web: bool = WEB_SCHEMES.contains(&url.scheme());

            // 5. Verificamos que la url completa tenga un esquema valido para una web.
            // Es decir que sea `http` o `https`. Si no es asi, se devuelve un error.
            if !is_web {
                return Err(SiteError::InvalidScheme);
            }

            // 6. Al llegar aqui es porque la url completa tiene un esquema valido para una web.
            let url_host: Host<&str> = match url.host() {
                // 7. Verificamos que la url completa tenga un host valido. Si no es asi, se devuelve un error.
                Some(url_host) => url_host,
                // 8. Si la url completa no tiene un host valido, se devuelve un error.
                None => return Err(SiteError::InvalidName),
            };

            // Obtenemos una copia del host de la url completa para poder devolverla como resultado.
            url_host.to_owned()
        };

        // 9. Verificamos si el host es una IP o un nombre de dominio. Si es una IP, se devuelve como Site::Ip.
        // Si es un nombre de dominio, se verifica que tenga un dominio registrable y se devuelve como Site::Web.
        let domain: Zeroizing<String> = match host {
            Host::Domain(domain) => Zeroizing::new(domain),
            Host::Ipv4(_) | Host::Ipv6(_) => {
                let ip: Zeroizing<String> = Zeroizing::new(host.to_string());
                return Ok(Self::Ip(ip));
            }
        };

        // 10. Verificamos que el nombre de dominio tenga un dominio registrable. Si no es asi, se devuelve un error.
        let registrable_domain: &str = match psl::domain_str(&domain) {
            Some(registrable) => registrable,
            None => return Err(SiteError::InvalidDomain),
        };

        // 11. Si el nombre de dominio tiene un dominio registrable, se devuelve como Site::Web con el dominio registrable.
        let site: Zeroizing<String> = Zeroizing::new(String::from(registrable_domain));

        Ok(Self::Web(site))
    }

    /// Crea el sitio de una app a partir de su plataforma y su identificador: el nombre del
    /// paquete en Android o el *bundle ID* en iOS, como `com.banco.app`.
    ///
    /// El identificador se guarda exacto: no hay dueño que recortar, y `com.banco.app` y
    /// `com.banco.app.beta` son apps distintas. En iOS se pasa a minúsculas, porque ahí
    /// `com.Banco.App` y `com.banco.app` son la misma app.
    ///
    /// # Errors
    ///
    /// - [`SiteError::InvalidPlatformIdentifier`] El identificador no cumple las reglas de su plataforma.
    pub fn app(platform: Platform, id: &str) -> Result<Self, SiteError> {
        // 1. Leer el identificador con las reglas de su plataforma.
        // devuelve error si no cumple las reglas de la plataforma.
        let parsed_id: Zeroizing<String> = platform.parse(id)?;

        Ok(Self::App {
            platform,
            id: parsed_id,
        })
    }
}
