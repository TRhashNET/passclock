//! # Uso
//!
//! ¿Qué puede salir mal al crear el servicio de una cuenta?
//!
//! Aquí viven los errores de comprobar la dirección de una web o el identificador de una app.

use url::ParseError;

/// # Uso
///
/// ¿Por qué un texto no sirve como servicio?
///
/// Lo dice la variante: en qué comprobación falló. Ninguna lleva una copia del texto que llegó.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ServiceError {
    /// No es un nombre de web ni una IP: tiene espacios, caracteres prohibidos o está vacío.
    InvalidName,

    /// Parece una dirección IP, pero está mal escrita, como `192.168.1.300` o `[::1`.
    InvalidIpAddress,

    /// No tiene dominio registrable: es una sola palabra, como `localhost`.
    InvalidDomain,

    /// La dirección no es de una web: su esquema no es `http` ni `https`.
    InvalidScheme,

    /// El identificador de la app no cumple las reglas de su plataforma, Android o iOS.
    InvalidPlatformIdentifier,
}

/// # Uso
///
/// ¿Cómo llega al servicio un error de la librería `url`?
///
/// Se convierte en el error del servicio que le corresponde, para que `?` haga la conversión
/// solo:
///
/// - Una IPv4 o una IPv6 mal escrita pasa a [`ServiceError::InvalidIpAddress`].
/// - Cualquier otro error pasa a [`ServiceError::InvalidName`].
impl From<ParseError> for ServiceError {
    fn from(error: ParseError) -> Self {
        match error {
            ParseError::InvalidIpv4Address => Self::InvalidIpAddress,
            ParseError::InvalidIpv6Address => Self::InvalidIpAddress,
            _ => Self::InvalidName,
        }
    }
}
