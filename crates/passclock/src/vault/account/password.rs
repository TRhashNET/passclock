//! La contraseña de una cuenta. Al imprimirla con `{:?}` muestra `***`, nunca su valor, y al
//! soltarla se borra de la memoria.
mod error;

use std::fmt;
use zeroize::Zeroizing;

/// Estructura de una contraseña. Su texto va dentro de un [`Zeroizing`], que lo borra de la
/// memoria al soltarlo.
pub struct Password {
    value: Zeroizing<String>,
}

/// Implementacion de `Password`.
impl Password {
    /// Crea una contraseña a partir de su texto.
    pub fn new(value: String) -> Self {
        let protected_value: Zeroizing<String> = Zeroizing::new(value);

        Self {
            value: protected_value,
        }
    }

    /// Devuelve la contraseña como texto.
    ///
    /// Se llama `expose` para que cada sitio del codigo que la use
    /// sepa que está exponiendo la contraseña y que debe tener cuidado con ella.
    pub fn expose(&self) -> &str {
        &self.value
    }
}

/// Implementación de `Debug` para `Password`. Muestra `***` en lugar de la contraseña.
impl fmt::Debug for Password {
    /// Muestra `***` en lugar de la contraseña, para que nunca salga en un `{:?}`, un log o un
    /// mensaje de error.
    fn fmt(&self, formatter: &mut fmt::Formatter<'_>) -> fmt::Result {
        formatter.write_str("***")
    }
}

/// Test de la estructura `Password`.
#[cfg(test)]
mod tests {
    use super::*;

    /// Al imprimir una contraseña con `{:?}` se muestra `***` y no su valor.
    #[test]
    fn debug_hides_the_password() {
        let password: Password = Password::new(String::from("Contraseña de prueba"));

        let printed: String = format!("{:?}", password);
        assert!(
            !printed.contains("Contraseña de prueba"),
            "la contraseña aparece al imprimirla"
        );
    }
    /// `expose` devuelve el mismo texto con el que se creo la contraseña.
    #[test]
    fn expose_returns_the_password() {
        let password: Password = Password::new(String::from("contraseña de prueba"));

        assert_eq!(
            password.expose(),
            "contraseña de prueba",
            "expose no devuelve el valor correcto"
        );
    }
}
