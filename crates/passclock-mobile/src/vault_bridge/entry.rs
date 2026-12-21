//! # Uso
//!
//! ¿Cómo cruzan las entradas de la bóveda entre las apps y el núcleo?
//!
//! Con los DTO de este módulo: lo común a todas las entradas y el `enum` que dice el tipo de cada
//! una, con sus traducciones.

mod account;

use passclock::vault;

use crate::MobileError;

use account::{
    CreateAccountDto, ExposeAccountDto, GetAccountDto, ListAccountDto, UpdateAccountDto,
};

// -------------------------
// |  CREACIÓN DE ENTRADAS |
// -------------------------

/// # Uso
///
/// ¿Qué manda la app para crear una entrada en la bóveda?
///
/// Este DTO: lo común a toda entrada y los datos propios de su tipo. En Kotlin es la *data class*
/// `CreateVaultEntryDto`.
#[derive(uniffi::Record)]
pub struct CreateVaultEntryDto {
    /// Nombre con el que la persona reconoce la entrada.
    pub name: String,
    /// Notas que la persona quiera guardar con la entrada.
    pub notes: String,
    /// El tipo de la entrada, con sus datos propios.
    pub entry_type: CreateVaultEntryTypeDto,
}

impl TryFrom<CreateVaultEntryDto> for vault::CreateVaultEntryDto {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierte lo que manda la app en el DTO del núcleo?
    ///
    /// Se traduce el tipo de la entrada y se arma el DTO del núcleo. Los textos se mueven dentro
    /// de un `Zeroizing`, sin copiarse.
    ///
    /// # Parámetros
    ///
    /// - `input`: la entrada tal como la manda la app.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si la entrada es una cuenta y su servicio no es válido.
    /// - [`MobileError::EmptySecretError`] si la entrada es una cuenta y su contraseña está vacía
    ///   o solo tiene espacios.
    ///
    /// # Return
    ///
    /// El DTO del núcleo, listo para crear la entrada.
    fn try_from(input: CreateVaultEntryDto) -> Result<Self, Self::Error> {
        // 1. Traducir el tipo de la entrada.
        let entry_type: vault::CreateVaultEntryTypeDto = input.entry_type.try_into()?;

        // 2. Armar el DTO del núcleo. Los textos se mueven dentro de un `Zeroizing`, sin copiarse.
        Ok(Self {
            name: input.name.into(),
            notes: input.notes.into(),
            entry_type,
        })
    }
}

/// # Uso
///
/// ¿Qué datos propios manda la app según el tipo de la entrada que crea?
///
/// Los de una de las variantes de este enum, una por tipo. En Kotlin es la `sealed class`
/// `CreateVaultEntryTypeDto`.
#[derive(uniffi::Enum)]
pub enum CreateVaultEntryTypeDto {
    /// Los datos de una cuenta.
    Account(CreateAccountDto),
}

impl TryFrom<CreateVaultEntryTypeDto> for vault::CreateVaultEntryTypeDto {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierte el tipo de la entrada que manda la app en el del núcleo?
    ///
    /// Se traducen los datos propios del tipo y se envuelven en su variante del núcleo.
    ///
    /// # Parámetros
    ///
    /// - `input`: el tipo de la entrada, con sus datos, tal como lo manda la app.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si el tipo es una cuenta y su servicio no es válido.
    /// - [`MobileError::EmptySecretError`] si el tipo es una cuenta y su contraseña está vacía o
    ///   solo tiene espacios.
    ///
    /// # Return
    ///
    /// El tipo de la entrada en el núcleo, con sus datos.
    fn try_from(input: CreateVaultEntryTypeDto) -> Result<Self, Self::Error> {
        match input {
            CreateVaultEntryTypeDto::Account(account) => {
                // 1. Traducir los datos de la cuenta.
                let account: vault::CreateAccountDto = account.try_into()?;

                // 2. Envolverlos en la variante del núcleo.
                Ok(vault::CreateVaultEntryTypeDto::Account(account))
            }
        }
    }
}

// ---------------------
// |  LISTAR ENTRADAS  |
// ---------------------

/// # Uso
///
/// ¿Qué muestra de cada entrada la lista de la app?
///
/// Lo que lleva este DTO: su identificador, su nombre y lo que la lista muestra de su tipo, sin
/// contraseñas ni notas. En Kotlin es la *data class* `ListVaultEntryDto`.
#[derive(uniffi::Record)]
pub struct ListVaultEntryDto {
    /// El identificador de la entrada, como texto.
    pub id: String,
    /// Nombre con el que la persona reconoce la entrada.
    pub name: String,
    /// El tipo de la entrada, con lo que la lista muestra de él.
    pub entry_type: ListVaultEntryTypeDto,
}

impl From<(vault::VaultEntryId, &vault::VaultEntry)> for ListVaultEntryDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte una entrada del núcleo en lo que muestra la lista?
    ///
    /// Se traduce su tipo y se copian los textos que hacen falta, porque el núcleo solo presta la
    /// entrada.
    ///
    /// # Parámetros
    ///
    /// - `(id, entry)`: el identificador de la entrada y la entrada, prestada.
    ///
    /// # Return
    ///
    /// Lo que la lista muestra de la entrada.
    fn from((id, entry): (vault::VaultEntryId, &vault::VaultEntry)) -> Self {
        // 1. Traducir el tipo de la entrada.
        let entry_type: ListVaultEntryTypeDto = entry.entry_type().into();

        // 2. Armar lo que ve la lista, con copias de los textos.
        Self {
            id: id.to_string(),
            name: entry.name().to_string(),
            entry_type,
        }
    }
}

/// # Uso
///
/// ¿Qué muestra la lista de cada tipo de entrada?
///
/// Una variante por tipo, con lo que la lista muestra de él. En Kotlin es la `sealed class`
/// `ListVaultEntryTypeDto`.
#[derive(uniffi::Enum)]
pub enum ListVaultEntryTypeDto {
    /// Lo que la lista muestra de una cuenta.
    Account(ListAccountDto),
}

impl From<&vault::VaultEntryType> for ListVaultEntryTypeDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte el tipo de una entrada del núcleo en lo que muestra la lista?
    ///
    /// Se traduce lo que la lista muestra de ese tipo y se envuelve en su variante del puente.
    ///
    /// # Parámetros
    ///
    /// - `entry_type`: el tipo de la entrada en el núcleo, prestado.
    ///
    /// # Return
    ///
    /// Lo que la lista muestra del tipo.
    fn from(entry_type: &vault::VaultEntryType) -> Self {
        match entry_type {
            vault::VaultEntryType::Account(account) => {
                // 1. Traducir lo que la lista muestra de la cuenta.
                let account: ListAccountDto = account.into();

                // 2. Envolverlo en la variante del puente.
                ListVaultEntryTypeDto::Account(account)
            }
        }
    }
}

// ----------------------
// |  VER UNA ENTRADA   |
// ----------------------

/// # Uso
///
/// ¿Qué muestra de una entrada la pantalla de detalle?
///
/// Lo que lleva este DTO: su identificador, su nombre, sus notas y lo que el detalle muestra de su
/// tipo, sin la contraseña. En Kotlin es la *data class* `GetVaultEntryDto`.
#[derive(uniffi::Record)]
pub struct GetVaultEntryDto {
    /// El identificador de la entrada, como texto.
    pub id: String,
    /// Nombre con el que la persona reconoce la entrada.
    pub name: String,
    /// Notas que la persona guardó con la entrada.
    pub notes: String,
    /// El tipo de la entrada, con lo que el detalle muestra de él.
    pub entry_type: GetVaultEntryTypeDto,
}

impl From<(vault::VaultEntryId, &vault::VaultEntry)> for GetVaultEntryDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte una entrada del núcleo en lo que muestra el detalle?
    ///
    /// Se traduce su tipo y se copian los textos que hacen falta, porque el núcleo solo presta la
    /// entrada.
    ///
    /// # Parámetros
    ///
    /// - `(id, entry)`: el identificador de la entrada y la entrada, prestada.
    ///
    /// # Return
    ///
    /// Lo que el detalle muestra de la entrada.
    fn from((id, entry): (vault::VaultEntryId, &vault::VaultEntry)) -> Self {
        // 1. Traducir el tipo de la entrada.
        let entry_type: GetVaultEntryTypeDto = entry.entry_type().into();

        // 2. Armar lo que ve el detalle, con copias de los textos.
        Self {
            id: id.to_string(),
            name: entry.name().to_string(),
            notes: entry.notes().to_string(),
            entry_type,
        }
    }
}

/// # Uso
///
/// ¿Qué muestra el detalle de cada tipo de entrada?
///
/// Una variante por tipo, con lo que el detalle muestra de él. En Kotlin es la `sealed class`
/// `GetVaultEntryTypeDto`.
#[derive(uniffi::Enum)]
pub enum GetVaultEntryTypeDto {
    /// Lo que el detalle muestra de una cuenta.
    Account(GetAccountDto),
}

impl From<&vault::VaultEntryType> for GetVaultEntryTypeDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte el tipo de una entrada del núcleo en lo que muestra el detalle?
    ///
    /// Se traduce lo que el detalle muestra de ese tipo y se envuelve en su variante del puente.
    ///
    /// # Parámetros
    ///
    /// - `entry_type`: el tipo de la entrada en el núcleo, prestado.
    ///
    /// # Return
    ///
    /// Lo que el detalle muestra del tipo.
    fn from(entry_type: &vault::VaultEntryType) -> Self {
        match entry_type {
            vault::VaultEntryType::Account(account) => {
                // 1. Traducir lo que el detalle muestra de la cuenta.
                let account: GetAccountDto = account.into();

                // 2. Envolverlo en la variante del puente.
                GetVaultEntryTypeDto::Account(account)
            }
        }
    }
}

// -------------------------
// |  EDITAR UNA ENTRADA   |
// -------------------------

/// # Uso
///
/// ¿Qué manda la app para editar una entrada?
///
/// Este DTO, en el que cada campo es opcional: `None` (en Kotlin, `null`) significa «no lo
/// cambies» y `Some` trae el valor nuevo. En Kotlin es la *data class* `UpdateVaultEntryDto`.
#[derive(uniffi::Record)]
pub struct UpdateVaultEntryDto {
    /// Nombre nuevo, o `None` para dejar el que tiene.
    pub name: Option<String>,
    /// Notas nuevas, o `None` para dejar las que tiene.
    pub notes: Option<String>,
    /// Los cambios en los datos propios del tipo, o `None` para no tocarlos.
    pub entry_type: Option<UpdateVaultEntryTypeDto>,
}

impl TryFrom<UpdateVaultEntryDto> for vault::UpdateVaultEntryDto {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierten los cambios que manda la app en los del núcleo?
    ///
    /// Se traduce cada campo que llegó y se dejan en `None` los que no llegaron.
    ///
    /// # Parámetros
    ///
    /// - `input`: los cambios tal como los manda la app.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si llega un servicio nuevo para la cuenta y no es
    ///   válido.
    /// - [`MobileError::EmptySecretError`] si llega una contraseña nueva vacía o solo con
    ///   espacios.
    ///
    /// # Return
    ///
    /// Los cambios del núcleo, listos para editar la entrada.
    fn try_from(input: UpdateVaultEntryDto) -> Result<Self, Self::Error> {
        // 1. Traducir el nombre, si llegó uno nuevo.
        let name = input.name.map(|name| name.into());

        // 2. Traducir las notas, si llegaron nuevas.
        let notes = input.notes.map(|notes| notes.into());

        // 3. Traducir los cambios del tipo, si llegaron. Puede fallar por el servicio o por la
        //    contraseña.
        let entry_type: Option<vault::UpdateVaultEntryTypeDto> = match input.entry_type {
            Some(entry_type) => Some(entry_type.try_into()?),
            None => None,
        };

        // 4. Armar los cambios del núcleo.
        Ok(Self {
            name,
            notes,
            entry_type,
        })
    }
}

/// # Uso
///
/// ¿Qué cambios manda la app según el tipo de la entrada que edita?
///
/// Los de una de las variantes de este enum, una por tipo. En Kotlin es la `sealed class`
/// `UpdateVaultEntryTypeDto`.
#[derive(uniffi::Enum)]
pub enum UpdateVaultEntryTypeDto {
    /// Los cambios en una cuenta.
    Account(UpdateAccountDto),
}

impl TryFrom<UpdateVaultEntryTypeDto> for vault::UpdateVaultEntryTypeDto {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierten los cambios de un tipo de entrada en los del núcleo?
    ///
    /// Se traducen los cambios del tipo y se envuelven en su variante del núcleo.
    ///
    /// # Parámetros
    ///
    /// - `input`: los cambios del tipo tal como los manda la app.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si el tipo es una cuenta y llega un servicio nuevo que no
    ///   es válido.
    /// - [`MobileError::EmptySecretError`] si el tipo es una cuenta y llega una contraseña nueva
    ///   vacía o solo con espacios.
    ///
    /// # Return
    ///
    /// Los cambios del tipo en el núcleo.
    fn try_from(input: UpdateVaultEntryTypeDto) -> Result<Self, Self::Error> {
        match input {
            UpdateVaultEntryTypeDto::Account(account) => {
                // 1. Traducir los cambios de la cuenta.
                let account: vault::UpdateAccountDto = account.try_into()?;

                // 2. Envolverlos en la variante del núcleo.
                Ok(vault::UpdateVaultEntryTypeDto::Account(account))
            }
        }
    }
}

// --------------------------
// |  EXPONER LOS SECRETOS  |
// --------------------------

/// # Uso
///
/// ¿Qué muestra la app al pulsar el ojo de una entrada?
///
/// Los secretos de la entrada, según su tipo: una variante por tipo. Solo lleva los secretos; el
/// nombre, las notas y lo que no es secreto ya los trae [`GetVaultEntryDto`]. En Kotlin es la
/// `sealed class` `ExposeVaultEntryTypeDto`.
#[derive(uniffi::Enum)]
pub enum ExposeVaultEntryTypeDto {
    /// Los secretos de una cuenta.
    Account(ExposeAccountDto),
}

impl From<&vault::VaultEntryType> for ExposeVaultEntryTypeDto {
    /// # Uso
    ///
    /// ¿Cómo se sacan los secretos del tipo de una entrada del núcleo?
    ///
    /// Se sacan los secretos de ese tipo y se envuelven en su variante del puente.
    ///
    /// # Parámetros
    ///
    /// - `entry_type`: el tipo de la entrada en el núcleo, prestado.
    ///
    /// # Return
    ///
    /// Los secretos del tipo, en claro.
    fn from(entry_type: &vault::VaultEntryType) -> Self {
        match entry_type {
            vault::VaultEntryType::Account(account) => {
                // 1. Sacar los secretos de la cuenta.
                let account: ExposeAccountDto = account.into();

                // 2. Envolverlos en la variante del puente.
                ExposeVaultEntryTypeDto::Account(account)
            }
        }
    }
}
