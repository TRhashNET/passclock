//! Los secretos: textos que no se muestran al imprimirse y que se borran de la memoria al
//! soltarse.
mod error;
mod master_password;
mod password;

use serde::{Deserialize, Serialize};
use std::fmt;
use zeroize::Zeroizing;

pub use error::SecretError;
pub use master_password::MasterPassword;
pub use password::Password;

/// La pieza común de todos los secretos: guarda el texto dentro de un [`Zeroizing`], que lo
/// borra de la memoria al soltarlo, y lo oculta al imprimirlo.
///
/// Cada clase de secreto guarda uno dentro y solo añade sus propias reglas.
#[derive(Serialize, Deserialize)]
#[serde(transparent)]
struct Secret {
    value: Zeroizing<String>,
}

impl Secret {
    /// # Uso
    ///
    /// ¿Cómo se crea un secreto? Con esta función, que guarda el texto protegido después de
    /// comprobar que no está vacío: un secreto sin contenido no protege nada, sea una contraseña,
    /// un PIN o una llave.
    ///
    /// # Parámetros
    ///
    /// - `value`: el texto del secreto, tal como lo escribió la persona.
    ///
    /// # Errores
    ///
    /// - [`SecretError::Empty`] si el texto está vacío o solo tiene espacios.
    ///
    /// # Return
    ///
    /// El secreto, con el texto tal cual, también con sus espacios.
    fn new(value: String) -> Result<Self, SecretError> {
        // 1. Envolver el texto antes de verlo, para que no quede en la memoria si falla la validación.
        let protected_value: Zeroizing<String> = Zeroizing::new(value);

        // 2. Validar el texto.
        if protected_value.trim().is_empty() {
            return Err(SecretError::Empty);
        }

        Ok(Self {
            value: protected_value,
        })
    }

    /// Devuelve el secreto como texto.
    ///
    /// Se llama `expose` para que cada sitio del código que lo use sepa que está exponiendo un
    /// secreto y que debe tener cuidado con él.
    fn expose(&self) -> &str {
        &self.value
    }
}

/// Implementación de `Debug` para `Secret`. Muestra `***` en lugar del secreto.
impl fmt::Debug for Secret {
    /// Muestra `***` en lugar del secreto, para que nunca salga en un `{:?}`, un log o un
    /// mensaje de error.
    fn fmt(&self, formatter: &mut fmt::Formatter<'_>) -> fmt::Result {
        formatter.write_str("***")
    }
}
