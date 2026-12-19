//! La contraseña: un secreto de texto libre para entrar en una cuenta. Cualquier texto vale,
//! también uno que no generó PassClock.

use serde::{Deserialize, Serialize};

use super::{Secret, SecretError};

/// Una contraseña. Su texto va dentro de un `Secret`, que lo borra de la memoria al soltarse y
/// lo oculta al imprimirse.
#[derive(Debug, Serialize, Deserialize)]
#[serde(transparent)]
pub struct Password {
    secret: Secret,
}

impl Password {
    /// # Uso
    ///
    /// ¿Cómo se crea una contraseña? Con esta función, a partir del texto que escribió la persona
    /// o del que dio el generador. La guarda dentro de un secreto, que la oculta al imprimirla y
    /// la borra de la memoria al soltarla.
    ///
    /// # Parámetros
    ///
    /// - `value`: el texto de la contraseña.
    ///
    /// # Errores
    ///
    /// - [`SecretError::Empty`] si el texto está vacío o solo tiene espacios.
    ///
    /// # Return
    ///
    /// La contraseña, con el texto tal cual.
    pub fn new(value: String) -> Result<Self, SecretError> {
        let secret = Secret::new(value)?;

        Ok(Self { secret })
    }

    /// # Uso
    ///
    /// ¿Cómo se lee el texto de una contraseña? Con esta función. Se llama `expose` para que cada
    /// sitio del código que la use sepa que está exponiendo un secreto y tenga cuidado con él.
    ///
    /// # Return
    ///
    /// La contraseña como texto.
    pub fn expose(&self) -> &str {
        self.secret.expose()
    }
}
