//! Una cuenta guardada en la bóveda: los datos para iniciar sesión en un sitio o una app.

use super::Password;

/// Estructura de una cuenta.
#[derive(Debug)]
pub struct Account {
    name: String,
    site: String,
    username: String,
    password: Password,
    notes: String,
}

impl Account {
    /// Crea una cuenta con sus datos.
    pub fn new(
        name: String,
        site: String,
        username: String,
        password: Password,
        notes: String,
    ) -> Self {
        Self {
            name,
            site,
            username,
            password,
            notes,
        }
    }

    /// Devuelve el nombre con el que el usuario reconoce la cuenta.
    pub fn name(&self) -> &str {
        &self.name
    }

    /// Devuelve el sitio o app al que pertenece la cuenta.
    pub fn site(&self) -> &str {
        &self.site
    }

    /// Devuelve el nombre de usuario o correo con el que iniciar sesión en el sitio o app.
    pub fn username(&self) -> &str {
        &self.username
    }

    /// Devuelve la contraseña de la cuenta.
    pub fn password(&self) -> &Password {
        &self.password
    }

    /// Devuelve las notas que el usuario haya guardado para la cuenta.
    pub fn notes(&self) -> &str {
        &self.notes
    }
}

/// Tests de la estructura `Account`.
#[cfg(test)]
mod tests {
    use super::*;

    /// Crea una cuenta con datos que se vea que son de pruebas.
    fn create_account_test() -> Account {
        Account::new(
            String::from("Cuenta de prueba"),
            String::from("example.com"),
            String::from("usuario-de-prueba"),
            Password::new(String::from("contraseña-de-prueba")),
            String::from("Notas de prueba"),
        )
    }

    /// Prueba que los datos de la cuenta se guardan y se devuelven correctamente.
    #[test]
    fn account_saves_and_returns_data() {
        let account: Account = create_account_test();

        assert_eq!(account.name(), "Cuenta de prueba");
        assert_eq!(account.site(), "example.com");
        assert_eq!(account.username(), "usuario-de-prueba");
        assert_eq!(account.password().expose(), "contraseña-de-prueba");
        assert_eq!(account.notes(), "Notas de prueba");
    }

    /// Prueba que al imprimir una cuenta con `{:?}` no se expone la contraseña.
    #[test]
    fn account_debug_does_not_expose_password() {
        let account: Account = create_account_test();

        let printed: String = format!("{:?}", account);
        assert!(
            !printed.contains("contraseña-de-prueba"),
            "la contraseña aparece al imprimir la cuenta"
        );
    }
}
