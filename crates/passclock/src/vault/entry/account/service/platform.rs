//! # Uso
//!
//! ¿Qué reglas cumple el identificador de una app?
//!
//! Las de su plataforma. Este módulo guarda las plataformas que conoce passclock y comprueba el
//! identificador de una app con las reglas de cada una.

use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

use super::ServiceError;

/// # Uso
///
/// ¿En qué plataforma vive una app?
///
/// En Android o en iOS. Hace falta saberlo para comprobar su identificador, porque cada
/// plataforma tiene sus reglas: Android y iOS no aceptan los mismos caracteres, y en iOS las
/// mayúsculas dan igual.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum Platform {
    /// Android: el identificador es el nombre del paquete, como `com.banco.app`.
    Android,

    /// iOS: el identificador es el *bundle ID*, como `com.banco.app`.
    Ios,
}

impl Platform {
    /// # Uso
    ///
    /// ¿Cómo se comprueba el identificador de una app de esta plataforma?
    ///
    /// Con las reglas de la plataforma: las de Android en `parse_android` y las de iOS en
    /// `parse_ios`. Si las cumple, el identificador sale listo para guardar: exacto en Android y
    /// en minúsculas en iOS, donde las mayúsculas dan igual.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la app, como `com.banco.app`.
    ///
    /// # Errores
    ///
    /// - [`ServiceError::InvalidPlatformIdentifier`] si el identificador no cumple las reglas de
    ///   esta plataforma.
    ///
    /// # Return
    ///
    /// El identificador listo para guardar.
    pub(super) fn parse(self, id: &str) -> Result<Zeroizing<String>, ServiceError> {
        match self {
            Self::Android => parse_android(id),
            Self::Ios => parse_ios(id),
        }
    }
}

/// # Uso
///
/// ¿Es válido este nombre de paquete de Android?
///
/// Lo es si cumple las reglas oficiales de Android para el *application ID*, como
/// `com.banco.app`. Si las cumple, se devuelve **exacto**, sin pasarlo a minúsculas: Android no
/// dice que las mayúsculas den igual, así que `com.Banco.app` y `com.banco.app` se tratan como
/// apps distintas.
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
/// # Parámetros
///
/// - `id`: el nombre del paquete que llega.
///
/// # Errores
///
/// - [`ServiceError::InvalidPlatformIdentifier`] si incumple cualquiera de las tres reglas.
///
/// # Return
///
/// El nombre del paquete, exacto, listo para guardar.
fn parse_android(id: &str) -> Result<Zeroizing<String>, ServiceError> {
    // 1. Verificamos que el identificador tenga al menos un punto, es decir, al menos dos partes.
    if !id.contains('.') {
        return Err(ServiceError::InvalidPlatformIdentifier);
    }

    // 2. Verificar que cada segmento empieza con una letra y que todos los caracteres son letras, números o `_`.
    for segment in id.split('.') {
        // 3. Verificamos que el segmento no esté vacío, es decir, que no haya dos puntos seguidos o un punto al final.
        if segment.is_empty() {
            return Err(ServiceError::InvalidPlatformIdentifier);
        }

        // 4. Verificamos que el primer carácter del segmento sea una letra y que los demás sean letras, números o `_`.
        for (position, character) in segment.chars().enumerate() {
            let is_letter: bool = character.is_ascii_alphabetic();
            let is_digit_or_underscore: bool = character.is_ascii_digit() || character == '_';

            if position == 0 {
                if !is_letter {
                    return Err(ServiceError::InvalidPlatformIdentifier);
                }
            } else {
                if !is_letter && !is_digit_or_underscore {
                    return Err(ServiceError::InvalidPlatformIdentifier);
                }
            }
        }
    }

    Ok(Zeroizing::new(String::from(id)))
}

/// # Uso
///
/// ¿Es válido este identificador de app de iOS?
///
/// Lo es si cumple las reglas oficiales de Apple para el *bundle ID*, como `com.banco.app`. Si
/// las cumple, se devuelve **en minúsculas**: en iOS las mayúsculas dan igual, así que
/// `com.Banco.App` y `com.banco.app` son la misma app y tienen que dar el mismo servicio.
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
/// # Parámetros
///
/// - `id`: el identificador de la app que llega.
///
/// # Errores
///
/// - [`ServiceError::InvalidPlatformIdentifier`] si incumple cualquiera de las dos reglas.
///
/// # Return
///
/// El identificador en minúsculas, listo para guardar.
fn parse_ios(id: &str) -> Result<Zeroizing<String>, ServiceError> {
    // 1. Verificamos que el identificador no esté vacío.
    if id.is_empty() {
        return Err(ServiceError::InvalidPlatformIdentifier);
    }

    // 2. Verificamos que todos los caracteres sean letras, números, `-` o `.`.
    for character in id.chars() {
        let is_allowed: bool =
            character.is_ascii_alphanumeric() || character == '-' || character == '.';

        if !is_allowed {
            return Err(ServiceError::InvalidPlatformIdentifier);
        }
    }

    // 3. En iOS las mayúsculas dan igual, así que se devuelve en minúsculas.
    Ok(Zeroizing::new(id.to_lowercase()))
}
