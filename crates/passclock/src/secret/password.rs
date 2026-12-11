//! La contraseña: un secreto de texto libre para entrar en una cuenta. Cualquier texto vale,
//! también uno que no generó PassClock.

use super::Secret;

/// Una contraseña. Su texto va dentro de un `Secret`, que lo borra de la memoria al soltarse y
/// lo oculta al imprimirse.
#[derive(Debug)]
pub struct Password {
    secret: Secret,
}

impl Password {
    /// Crea una contraseña a partir de su texto.
    pub fn new(value: String) -> Self {
        let secret: Secret = Secret::new(value);

        Self { secret }
    }

    /// Devuelve la contraseña como texto.
    ///
    /// Se llama `expose` para que cada sitio del código que lo use sepa que está exponiendo un
    /// secreto y que debe tener cuidado con él.
    pub fn expose(&self) -> &str {
        self.secret.expose()
    }
}
