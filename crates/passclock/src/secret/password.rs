//! # Uso
//!
//! ¿Qué es una contraseña?
//!
//! Es la credencial secreta de una cuenta, y se guarda exactamente como la escribió la persona.
//! Cualquier texto vale, también uno que no generó passclock.

use serde::{Deserialize, Serialize};

use super::{Secret, SecretError};

/// # Uso
///
/// ¿Cómo se guarda la contraseña de una cuenta?
///
/// Dentro de un `Secret`, que la borra de la memoria al soltarse y la oculta al imprimirse.
#[derive(Debug, Serialize, Deserialize)]
#[serde(transparent)]
pub struct Password {
    secret: Secret,
}

impl Password {
    /// # Uso
    ///
    /// ¿Cómo se crea una contraseña?
    ///
    /// A partir del texto que escribió la persona o del que dio el generador. Se guarda tal cual,
    /// dentro de un secreto, que la oculta al imprimirla y la borra de la memoria al soltarla.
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
        let secret: Secret = Secret::new(value)?;

        Ok(Self { secret })
    }

    /// # Uso
    ///
    /// ¿Cómo se lee el texto de una contraseña?
    ///
    /// Esta función lo presta. Se llama `expose` («exponer») a propósito: el nombre le advierte a
    /// quien la llama que tiene un secreto entre manos y que no debe mostrarlo, guardarlo ni
    /// copiarlo.
    ///
    /// # Return
    ///
    /// La contraseña como texto, prestada.
    pub fn expose(&self) -> &str {
        self.secret.expose()
    }
}
