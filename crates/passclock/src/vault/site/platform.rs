//! La plataforma de una app: cada una tiene sus propias reglas para el identificador.

use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

use super::SiteError;

/// La plataforma donde vive una app. Hace falta para saber qué reglas cumple su identificador:
/// Android y iOS no aceptan los mismos caracteres, y en iOS las mayúsculas dan igual.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum Platform {
    /// Android: el identificador es el nombre del paquete, como `com.banco.app`.
    Android,
    /// iOS: el identificador es el *bundle ID*, como `com.banco.app`.
    Ios,
}

impl Platform {
    /// Lee el identificador de una app con las reglas de esta plataforma y lo devuelve listo
    /// para guardar: exacto en Android y en minúsculas en iOS, donde las mayúsculas dan igual.
    ///
    /// # Errors
    ///
    /// - [`SiteError::InvalidPlatformIdentifier`] El identificador no cumple las reglas de esta
    ///   plataforma.
    pub(super) fn parse(self, id: &str) -> Result<Zeroizing<String>, SiteError> {
        match self {
            Self::Android => parse_android(id),
            Self::Ios => parse_ios(id),
        }
    }
}

/// Lee un nombre de paquete de Android (su *application ID*), como `com.banco.app`, y lo
/// devuelve listo para guardar.
///
/// Comprueba que cumple las reglas oficiales de Android y, si las cumple, lo devuelve
/// **exacto**, sin pasarlo a minúsculas: Android no dice que las mayúsculas den igual, así que
/// `com.Banco.app` y `com.banco.app` se tratan como apps distintas.
///
/// # Reglas
///
/// Son las de la documentación oficial de Android, «Set the application ID»:
/// <https://developer.android.com/build/configure-app-module#set-application-id>
///
/// Se comprueban en este orden:
///
/// 1. Tiene al menos dos partes, es decir, al menos un punto: `banco` no vale, `com.banco` sí.
/// 2. Cada parte empieza con una letra (`a`–`z` o `A`–`Z`): `com.1banco` no vale. Una parte
///    vacía, como en `com..app` o `com.banco.`, tampoco, porque no tiene primera letra.
/// 3. Todos los caracteres son letras, números o `_`: `com.mi_app2` vale, `com.banco-app` no.
///
/// # Errors
///
/// - [`SiteError::InvalidPlatformIdentifier`] si incumple cualquiera de las tres reglas.
fn parse_android(id: &str) -> Result<Zeroizing<String>, SiteError> {
    // 1. Verificamos que el identificador tenga al menos un punto, es decir, al menos dos partes.
    if !id.contains('.') {
        return Err(SiteError::InvalidPlatformIdentifier);
    }

    // 2. Verificar que cada segmento empieza con una letra y que todos los caracteres son letras, números o `_`.
    for segment in id.split('.') {
        // 3. Verificamos que el segmento no esté vacío, es decir, que no haya dos puntos seguidos o un punto al final.
        if segment.is_empty() {
            return Err(SiteError::InvalidPlatformIdentifier);
        }

        // 4. Verificamos que el primer caracter del segmento sea una letra y que los demás sean letras, números o `_`.
        for (position, character) in segment.chars().enumerate() {
            let is_letter: bool = character.is_ascii_alphabetic();
            let is_digit_or_underscore: bool = character.is_ascii_digit() || character == '_';

            if position == 0 {
                if !is_letter {
                    return Err(SiteError::InvalidPlatformIdentifier);
                }
            } else {
                if !is_letter && !is_digit_or_underscore {
                    return Err(SiteError::InvalidPlatformIdentifier);
                }
            }
        }
    }

    Ok(Zeroizing::new(String::from(id)))
}

/// Lee un identificador de app de iOS (su *bundle ID*), como `com.banco.app`, y lo devuelve
/// listo para guardar.
///
/// Comprueba que cumple las reglas oficiales de Apple y, si las cumple, lo devuelve **en
/// minúsculas**: en iOS las mayúsculas dan igual, así que `com.Banco.App` y `com.banco.app`
/// son la misma app y tienen que dar el mismo sitio.
///
/// # Reglas
///
/// Son las de la documentación oficial de Apple, «CFBundleIdentifier»:
/// <https://developer.apple.com/documentation/bundleresources/information-property-list/cfbundleidentifier>
///
/// Se comprueban en este orden:
///
/// 1. No está vacío. Apple no lo escribe, pero un identificador vacío no identifica nada.
/// 2. Todos los caracteres son letras (`A`–`Z`, `a`–`z`), números (`0`–`9`), `-` o `.`:
///    `com.banco-app` vale, `com.banco_app` no.
///
/// A diferencia de Android, Apple no exige puntos: el formato `com.banco.app` es costumbre, no
/// regla.
///
/// # Errors
///
/// - [`SiteError::InvalidPlatformIdentifier`] si incumple cualquiera de las dos reglas.
fn parse_ios(id: &str) -> Result<Zeroizing<String>, SiteError> {
    // 1. Veririficamos que el identificador no esté vacío.
    if id.is_empty() {
        return Err(SiteError::InvalidPlatformIdentifier);
    }

    // 2. Verificamos que todos los caracteres sean letras, números, `-` o `.`.
    for character in id.chars() {
        let is_allowed: bool =
            character.is_ascii_alphanumeric() || character == '-' || character == '.';

        if !is_allowed {
            return Err(SiteError::InvalidPlatformIdentifier);
        }
    }
    // 3. En iOS las mayúsculas dan igual, así que se devuelve en minúsculas.
    Ok(Zeroizing::new(id.to_lowercase()))
}
