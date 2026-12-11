//! Una cuenta guardada en la bóveda: los datos para iniciar sesión en un sitio o una app.
mod id;
mod input;
mod password;

use super::VaultError;
use zeroize::Zeroizing;

pub use id::AccountId;
pub use input::{AccountInput, AccountInputField};
pub use password::Password;

/// Estructura de una cuenta.
///
/// Cada texto va dentro de un [`Zeroizing`], para que se borre de la memoria al soltarse: al
/// borrar la cuenta y también al editarla, cuando se reemplaza el valor viejo.
#[derive(Debug)]
pub struct Account {
    name: Zeroizing<String>,
    site: Zeroizing<String>,
    username: Zeroizing<String>,
    password: Password,
    notes: Zeroizing<String>,
}

impl Account {
    /// Crea una cuenta con los datos recibidos, después de comprobar que cumplen las reglas.
    ///
    /// # Errors
    ///
    /// - Los de [`AccountInput::validate`], si los datos no cumplen las reglas.
    pub(super) fn new(input: AccountInput) -> Result<Self, VaultError> {
        input.validate()?;

        Ok(Self {
            name: input.name,
            site: input.site,
            username: input.username,
            password: input.password,
            notes: input.notes,
        })
    }

    /// Actualiza los datos de la cuenta con los digitados por el usuario, después de comprobar que cumplen las reglas.
    ///
    /// # Errors
    ///
    /// - Los de [`AccountInput::validate`], si los datos no cumplen las reglas.
    pub(super) fn update(&mut self, input: AccountInput) -> Result<(), VaultError> {
        input.validate()?;

        self.name = input.name;
        self.site = input.site;
        self.username = input.username;
        self.password = input.password;
        self.notes = input.notes;

        Ok(())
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
        Account::new(AccountInput {
            name: String::from("Cuenta de prueba").into(),
            site: String::from("example.com").into(),
            username: String::from("usuario-de-prueba").into(),
            password: Password::new(String::from("contraseña-de-prueba")),
            notes: String::from("Notas de prueba").into(),
        })
        .unwrap()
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
