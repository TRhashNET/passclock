//! # Uso
//!
//! ¿Dónde viven los secretos de passclock?
//!
//! En este módulo. Un secreto es un dato que debe estar oculto para las personas no autorizadas:
//! no se muestra al imprimirse y se borra de la memoria al soltarse. La pieza común es `Secret`,
//! privada de este módulo. Cada tipo de secreto, como `Password` o `MasterPassword`, guarda uno
//! dentro y añade sus propias reglas; así, solo ellos pueden crear un secreto o leer su texto.
mod error;
mod master_password;
mod password;
mod recovery_code;

use serde::{Deserialize, Serialize};
use std::fmt;
use zeroize::Zeroizing;

pub(crate) use recovery_code::RECOVERY_CODE_LENGTH;

pub use error::SecretError;
pub use master_password::{MIN_MASTER_PASSWORD_LENGTH, MasterPassword};
pub use password::Password;
pub use recovery_code::RecoveryCode;

/// # Uso
///
/// ¿Qué tienen en común todos los secretos?
///
/// Esta pieza: guarda el texto dentro de un [`Zeroizing`], que lo borra de la memoria al soltarse,
/// y lo oculta al imprimirse. Cada tipo de secreto guarda uno dentro y solo añade sus propias
/// reglas.
#[derive(Serialize, Deserialize)]
#[serde(transparent)]
struct Secret {
    value: Zeroizing<String>,
}

impl Secret {
    /// # Uso
    ///
    /// ¿Cómo se crea un secreto?
    ///
    /// El texto se protege antes de mirarlo, se comprueba que no esté vacío y se guarda. Un
    /// secreto sin contenido no protege nada, sea una contraseña, un PIN o una llave.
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
        // 1. Envolver el texto antes de verlo, para que no quede en la memoria si falla la
        //    validación.
        let protected_value: Zeroizing<String> = Zeroizing::new(value);

        // 2. Validar el texto.
        if protected_value.trim().is_empty() {
            return Err(SecretError::Empty);
        }

        // 3. Devolver el secreto.
        Ok(Self {
            value: protected_value,
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se lee el texto de un secreto?
    ///
    /// Esta función lo presta. Se llama `expose` («exponer») a propósito: el nombre le advierte a
    /// quien la llama que tiene un secreto entre manos y que no debe mostrarlo, guardarlo ni
    /// copiarlo.
    ///
    /// # Return
    ///
    /// El texto del secreto, prestado.
    fn expose(&self) -> &str {
        &self.value
    }
}

/// # Uso
///
/// ¿Qué se ve al imprimir un secreto?
///
/// Solo `***`. `Debug` se escribe a mano, y no con `derive`, para que el secreto nunca salga en
/// un `{:?}`, un log o un mensaje de error.
impl fmt::Debug for Secret {
    /// # Uso
    ///
    /// ¿Cómo se escribe un secreto en un `{:?}`?
    ///
    /// Se escribe `***` en su lugar.
    ///
    /// # Parámetros
    ///
    /// - `formatter`: el destino donde se escribe el texto.
    ///
    /// # Errores
    ///
    /// - [`fmt::Error`] si el destino no pudo recibir el texto.
    ///
    /// # Return
    ///
    /// `Ok(())` si se escribió.
    fn fmt(&self, formatter: &mut fmt::Formatter<'_>) -> fmt::Result {
        formatter.write_str("***")
    }
}
