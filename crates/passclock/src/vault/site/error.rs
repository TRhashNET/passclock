//! Errores del sitio.

use url::ParseError;

/// Por qué un texto no es un sitio válido. Dice en qué comprobación falló sin llevar una copia
/// del texto.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SiteError {
    /// No es un nombre de web ni una IP: tiene espacios, caracteres prohibidos o está vacío.
    InvalidName,
    /// Parece una dirección IP, pero está mal escrita, como `192.168.1.300` o `[::1`.
    InvalidIpAddress,
    /// No tiene dominio registrable: es una sola palabra, como `localhost`.
    InvalidDomain,
    /// El esquema de la URL no encaja con lo que se espera, y depende del tipo de sitio
    /// que se quiera construir. Por ejemplo, para una web se espera `http` o `https`,
    /// para android se espera `android-app`, y para iOS se espera `ios-app`.
    InvalidScheme,

    /// El identificador de la app no cumple las reglas de la plataforma. (Android, Ios, etc.)
    InvalidPlatformIdentifier,
}

impl From<ParseError> for SiteError {
    fn from(error: ParseError) -> Self {
        match error {
            ParseError::InvalidIpv4Address => Self::InvalidIpAddress,
            ParseError::InvalidIpv6Address => Self::InvalidIpAddress,
            _ => Self::InvalidName,
        }
    }
}
