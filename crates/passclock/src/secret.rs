//! Los secretos: textos que no se muestran al imprimirse y que se borran de la memoria al
//! soltarse. Hoy la contraseña; más adelante el PIN, el CVV o las llaves.
mod password;

use std::fmt;
use zeroize::Zeroizing;

pub use password::Password;

/// La pieza común de todos los secretos: guarda el texto dentro de un [`Zeroizing`], que lo
/// borra de la memoria al soltarlo, y lo oculta al imprimirlo.
///
/// Cada clase de secreto guarda uno dentro y solo añade sus propias reglas.
struct Secret {
    value: Zeroizing<String>,
}

impl Secret {
    /// Crea un secreto a partir de su texto.
    fn new(value: String) -> Self {
        let protected_value: Zeroizing<String> = Zeroizing::new(value);

        Self {
            value: protected_value,
        }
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
