//! # Uso
//!
//! ¿Qué es una entrada de la bóveda?
//!
//! Es lo que la persona guarda en la bóveda y tiene credenciales.

mod account;
mod dto;
mod error;
mod id;

use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

pub use account::{Account, CreateAccountDto, Platform, Service, ServiceError, UpdateAccountDto};

pub use dto::{
    CreateVaultEntryDto, CreateVaultEntryTypeDto, UpdateVaultEntryDto, UpdateVaultEntryTypeDto,
};
pub use error::{VaultEntryError, VaultEntryField};
pub use id::VaultEntryId;

/// # Uso
///
/// ¿Qué tiene toda entrada de la bóveda, sea del tipo que sea?
///
/// Un identificador, un nombre, unas notas y su tipo, que trae los datos propios de ese tipo.
#[derive(Serialize, Deserialize)]
pub struct VaultEntry {
    /// El identificador de la entrada. Se genera al azar al crearla y no cambia nunca.
    id: VaultEntryId,

    /// El nombre con el que la persona reconoce la entrada, como «Google personal».
    name: Zeroizing<String>,

    /// Las notas de la persona.
    notes: Zeroizing<String>,

    /// El tipo de la entrada, con sus datos propios.
    entry_type: VaultEntryType,
}

/// # Uso
///
/// ¿De qué tipo es una entrada?
///
/// Lo dice la variante, que además guarda los datos propios de ese tipo.
#[derive(Serialize, Deserialize)]
pub enum VaultEntryType {
    /// Una cuenta: lo que sirve para iniciar sesión en una web o una app.
    Account(Account),
}

impl VaultEntry {
    /// # Uso
    ///
    /// ¿Cómo se crea una entrada?
    ///
    /// Se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se comprueba que los datos cumplen las reglas comunes a todas las entradas.
    /// 2. Se crea su tipo a partir de su DTO: una cuenta, a partir del DTO de la cuenta.
    /// 3. Se arma la entrada con su identificador y sus datos.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador que le da la bóveda, generado al azar.
    /// - `input`: los datos de la entrada nueva, ver [`CreateVaultEntryDto`].
    ///
    /// # Errores
    ///
    /// - [`VaultEntryError::FieldTooShort`] si el nombre tiene menos de 3 caracteres, sin contar los
    ///
    /// # Return
    ///
    /// La entrada nueva.
    pub(super) fn new(
        id: VaultEntryId,
        input: CreateVaultEntryDto,
    ) -> Result<Self, VaultEntryError> {
        // 1. Comprobar las reglas comunes a todas las entradas.
        input.validate()?;

        // 2. Crear su tipo a partir de su DTO.
        let entry_type: VaultEntryType = VaultEntryType::new(input.entry_type);

        // 3. Armar la entrada.
        Ok(Self {
            id,
            name: input.name,
            notes: input.notes,
            entry_type,
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se cambian los datos de una entrada?
    ///
    /// Se cambian solo los que llegan; los que llegan en `None` se quedan como están. Se hace de
    /// acuerdo con los siguientes pasos:
    ///
    /// 1. Se comprueba que los datos que llegan cumplen sus reglas.
    /// 2. Se cambia el nombre, si llegó uno nuevo.
    /// 3. Se cambian las notas, si llegaron nuevas.
    /// 4. Se cambian los datos propios de su tipo, si llegaron cambios.
    ///
    /// Los valores viejos se borran de la memoria al soltarse.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos nuevos, ver [`UpdateVaultEntryDto`].
    ///
    /// # Errores
    ///
    /// - [`VaultEntryError::FieldTooShort`] si llega un nombre con menos de 3 caracteres, sin contar
    pub(super) fn update(&mut self, input: UpdateVaultEntryDto) -> Result<(), VaultEntryError> {
        // 1. Comprobar las reglas de los datos que llegan.
        input.validate()?;

        // 2. Cambiar el nombre, si llegó uno nuevo.
        if let Some(name) = input.name {
            self.name = name;
        }

        // 3. Cambiar las notas, si llegaron nuevas.
        if let Some(notes) = input.notes {
            self.notes = notes;
        }

        // 4. Cambiar los datos propios de su tipo, si llegaron cambios.
        if let Some(entry_type) = input.entry_type {
            self.entry_type.update(entry_type);
        }

        Ok(())
    }

    // |------------------------------|
    // |           GETTERS            |
    // |------------------------------|

    /// # Uso
    ///
    /// ¿Cuál es el identificador de la entrada?
    ///
    /// # Return
    ///
    /// Su identificador, que no cambia nunca.
    pub fn id(&self) -> VaultEntryId {
        self.id
    }

    /// # Uso
    ///
    /// ¿Con qué nombre reconoce la persona esta entrada?
    ///
    /// # Return
    ///
    /// El nombre de la entrada.
    pub fn name(&self) -> &str {
        &self.name
    }

    /// # Uso
    ///
    /// ¿Qué notas guardó la persona en esta entrada?
    ///
    /// # Return
    ///
    /// Las notas de la entrada.
    pub fn notes(&self) -> &str {
        &self.notes
    }

    /// # Uso
    ///
    /// ¿De qué tipo es la entrada?
    ///
    /// # Return
    ///
    /// Su tipo, con sus datos propios.
    pub fn entry_type(&self) -> &VaultEntryType {
        &self.entry_type
    }
}

impl VaultEntryType {
    /// # Uso
    ///
    /// ¿Cómo se crea el tipo de una entrada?
    ///
    /// A partir de su DTO: una cuenta, a partir del DTO de la cuenta.
    ///
    /// # Parámetros
    ///
    /// - `input`: el DTO del tipo, con sus datos propios.
    ///
    /// # Return
    ///
    /// El tipo de la entrada, con sus datos propios.
    fn new(input: CreateVaultEntryTypeDto) -> Self {
        match input {
            CreateVaultEntryTypeDto::Account(account_input) => {
                let account: Account = Account::new(account_input);
                Self::Account(account)
            }
        }
    }

    /// # Uso
    ///
    /// ¿Cómo se cambian los datos propios del tipo de una entrada?
    ///
    /// A partir de su DTO: una cuenta, con el DTO de los cambios de la cuenta. Los valores viejos
    /// se borran de la memoria al soltarse.
    ///
    /// # Parámetros
    ///
    /// - `input`: el DTO con los cambios del tipo.
    fn update(&mut self, input: UpdateVaultEntryTypeDto) {
        match (self, input) {
            (Self::Account(account), UpdateVaultEntryTypeDto::Account(account_input)) => {
                account.update(account_input);
            }
        }
    }
}
