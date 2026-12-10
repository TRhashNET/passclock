//! La bóveda es el lugar donde se almacenan las cuentas y contraseñas de los sitios y apps.

mod account;
mod account_id;
mod account_input;
mod error;
mod password;

use std::collections::HashMap;

pub use account::Account;
pub use account_id::AccountId;
pub use account_input::{AccountInput, AccountInputField};
pub use error::VaultError;
pub use password::Password;

/// la boveda: Es el lugar donde se guardan las cuentas, con su identificador.
#[derive(Default)]
pub struct Vault {
    accounts: HashMap<AccountId, Account>,
}

impl Vault {
    /// Crea una bóveda vacía.
    pub fn new() -> Self {
        Self {
            accounts: HashMap::new(),
        }
    }

    /// Crea una cuenta con sus datos, la guarda en la bóveda y devuelve su identificador.
    ///
    /// # Parameters
    ///
    /// - `input`: los datos de la cuenta, ver [`AccountInput`].
    ///
    /// # Errors
    ///
    /// - [`VaultError::OsError`] si el sistema operativo no pudo entregar los bytes aleatorios
    ///   del identificador.
    /// - [`VaultError::FieldTooShort`] si el nombre o el sitio tienen menos de 3 caracteres.
    pub fn create_account(&mut self, input: AccountInput) -> Result<AccountId, VaultError> {
        let account: Account = Account::new(input)?;
        let id: AccountId = AccountId::random()?;

        self.accounts.insert(id, account);

        Ok(id)
    }

    /// Devuelve todas las cuentas de la bóveda, cada una con su identificador.
    ///
    /// Las cuentas salen sin un orden fijo: quien las muestre las ordena como necesite.
    pub fn list_accounts(&self) -> Vec<(AccountId, &Account)> {
        let mut accounts: Vec<(AccountId, &Account)> = Vec::new();

        for (id, account) in &self.accounts {
            accounts.push((*id, account));
        }

        accounts
    }

    /// Devuelve la cuenta con el identificador `id`, si existe. Sino devuelve `None`.
    ///
    /// # Parameters
    ///
    /// `id`: [`AccountId`] de la cuenta que se quiere buscar.
    ///
    /// # Returns
    ///
    /// `Some(&Account)` si la cuenta existe, o `None` si no existe.
    pub fn get_account(&self, id: AccountId) -> Option<&Account> {
        self.accounts.get(&id)
    }

    /// Reemplaza los datos de la cuenta con el identificador `id` por los recibidos.
    ///
    /// # Parameters
    ///
    /// - `id`: [`AccountId`] de la cuenta que se quiere editar.
    /// - `input`: los datos nuevos de la cuenta, ver [`AccountInput`].
    ///
    /// # Errors
    ///
    /// - [`VaultError::AccountNotFound`] si la bóveda no tiene ninguna cuenta con ese
    ///   identificador.
    /// - [`VaultError::FieldTooShort`] si el nombre o el sitio tienen menos de 3 caracteres.
    pub fn update_account(&mut self, id: AccountId, input: AccountInput) -> Result<(), VaultError> {
        match self.accounts.get_mut(&id) {
            Some(account) => account.update(input),
            None => Err(VaultError::AccountNotFound(id)),
        }
    }

    /// Borra de la bóveda la cuenta con el identificador `id`.
    ///
    /// # Parameters
    ///
    /// - `id`: [`AccountId`] de la cuenta que se quiere borrar.
    ///
    /// # Errors
    ///
    /// - [`VaultError::AccountNotFound`] si la bóveda no tiene ninguna cuenta con ese
    ///   identificador.
    pub fn delete_account(&mut self, id: AccountId) -> Result<(), VaultError> {
        match self.accounts.remove(&id) {
            Some(_) => Ok(()),
            None => Err(VaultError::AccountNotFound(id)),
        }
    }
}
