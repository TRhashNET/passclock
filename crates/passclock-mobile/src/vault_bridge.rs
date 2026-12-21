//! # Uso
//!
//! ¿Cómo usan las apps de Android e iOS la bóveda del núcleo?
//!
//! A través de `VaultBridge`, el puente de este módulo, que traduce lo que manda la app a los
//! tipos del núcleo y lo que devuelve el núcleo a los tipos que ve la app.
mod credential;
mod entry;

use std::path::PathBuf;
use std::sync::{Mutex, MutexGuard};

use passclock::secret::MasterPassword;
use passclock::vault::{self, Vault, VaultCredential, VaultEntryId};

use crate::MobileError;

use credential::VaultCredentialDto;
use entry::{
    CreateVaultEntryDto, ExposeVaultEntryTypeDto, GetVaultEntryDto, ListVaultEntryDto,
    UpdateVaultEntryDto,
};

/// # Uso
///
/// ¿Qué bóveda usan las apps?
///
/// La [`Vault`] del núcleo, guardada dentro de un [`Mutex`]. UniFFI solo deja que sus métodos
/// reciban `&self`, porque Kotlin puede llamarlos desde varios hilos a la vez, y el `Mutex` hace
/// que solo uno toque la bóveda cada vez. En Kotlin es la clase `VaultBridge`.
#[derive(uniffi::Object)]
pub struct VaultBridge {
    vault: Mutex<Vault>,
}

#[uniffi::export]
impl VaultBridge {
    /// # Uso
    ///
    /// ¿Cómo se crea la bóveda la primera vez que alguien usa passclock?
    ///
    /// Se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se prepara la contraseña maestra que escribió la persona.
    /// 2. Se crea la bóveda en el archivo de `path`, que queda guardada y abierta.
    ///
    /// # Parámetros
    ///
    /// - `master_password`: la contraseña maestra que eligió la persona.
    /// - `path`: la ruta completa del archivo `.trhn` donde se guardará la bóveda.
    ///
    /// # Errores
    ///
    /// Los de preparar la contraseña maestra y los de crear la bóveda, traducidos a
    /// [`MobileError`].
    ///
    /// # Return
    ///
    /// La bóveda nueva, abierta y sin entradas.
    #[uniffi::constructor]
    pub fn new(master_password: String, path: String) -> Result<Self, MobileError> {
        // 1. Preparar la contraseña maestra.
        let master_password: MasterPassword = MasterPassword::new(master_password)?;

        // 2. Crear la bóveda en el archivo.
        let vault: Vault = Vault::new(master_password, PathBuf::from(path))?;

        Ok(Self {
            vault: Mutex::new(vault),
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se abre la bóveda que ya existe?
    ///
    /// Se abre de acuerdo con los siguientes pasos:
    ///
    /// 1. Se traduce la credencial que manda la app a la del núcleo.
    /// 2. Se abre la bóveda del archivo de `path` con esa credencial.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir la bóveda; hoy, la contraseña
    ///   maestra.
    /// - `path`: la ruta completa del archivo `.trhn` de la bóveda.
    ///
    /// # Errores
    ///
    /// Los de preparar la contraseña maestra y los de abrir la bóveda, traducidos a
    /// [`MobileError`].
    ///
    /// # Return
    ///
    /// La bóveda abierta.
    #[uniffi::constructor]
    pub fn open(credential: VaultCredentialDto, path: String) -> Result<Self, MobileError> {
        // 1. Traducir la credencial que manda la app a la del núcleo.
        let credential: VaultCredential = credential.try_into()?;

        // 2. Abrir la bóveda del archivo con esa credencial.
        let vault: Vault = Vault::open(credential, PathBuf::from(path))?;

        Ok(Self {
            vault: Mutex::new(vault),
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se crea una entrada con los datos que manda la app?
    ///
    /// Se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se traducen los datos de la app a los del núcleo, que los valida.
    /// 2. Se toma el `Mutex` de la bóveda.
    /// 3. Se crea la entrada en la bóveda, que se guarda en el archivo.
    /// 4. Se devuelve su identificador como texto.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos de la entrada nueva.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si la entrada es una cuenta y su servicio no es válido.
    /// - [`MobileError::EmptySecretError`] si la entrada es una cuenta y su contraseña está vacía
    ///   o solo tiene espacios.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::EntryNameTooShortError`] si el nombre tiene menos de 3 caracteres.
    /// - [`MobileError::SystemError`] si el sistema operativo no pudo entregar los bytes del
    ///   identificador.
    /// - El [`MobileError`] del cifrado o del archivo, si no se pudo guardar la bóveda.
    ///
    /// # Return
    ///
    /// El identificador de la entrada nueva, como texto.
    pub fn create_entry(&self, input: CreateVaultEntryDto) -> Result<String, MobileError> {
        // 1. Traducir lo que llega: los datos del puente a los del núcleo.
        let input: vault::CreateVaultEntryDto = input.try_into()?;

        // 2. Tomar el `Mutex` de la bóveda para que nadie más la toque mientras se crea la
        //    entrada.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Crear la entrada en la bóveda.
        let id: VaultEntryId = vault.create_entry(input)?;

        // 4. Traducir la respuesta del núcleo: el identificador, como texto.
        Ok(id.to_string())
    }

    /// # Uso
    ///
    /// ¿Qué entradas muestra la lista de la app?
    ///
    /// Todas las de la bóveda, tal como las muestra la lista: sin contraseñas ni notas, y sin un
    /// orden fijo.
    ///
    /// # Errores
    ///
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    ///
    /// # Return
    ///
    /// Las entradas de la bóveda, con lo que la lista muestra de cada una.
    pub fn list_entries(&self) -> Result<Vec<ListVaultEntryDto>, MobileError> {
        // 1. Tomar el `Mutex` de la bóveda.
        let vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 2. Pedirle al núcleo la lista de entradas, con su identificador y sin orden fijo.
        let entries: Vec<(VaultEntryId, &vault::VaultEntry)> = vault.list_entries();

        // 3. Preparar la lista del puente.
        let mut list: Vec<ListVaultEntryDto> = Vec::new();

        // 4. Traducir cada entrada del núcleo a lo que ve la lista de la app, con una copia de
        //    su identificador y de su nombre, y sin las contraseñas ni las notas.
        for entry in entries {
            list.push(entry.into());
        }

        Ok(list)
    }

    /// # Uso
    ///
    /// ¿Qué muestra la pantalla de detalle de una entrada?
    ///
    /// La entrada con el identificador `id`, con sus notas y sin la contraseña.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada, como texto.
    ///
    /// # Errores
    ///
    /// - [`MobileError::InvalidEntryIdError`] si `id` no es un identificador de entrada válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::EntryNotFoundError`] si la bóveda no tiene ninguna entrada con ese
    ///   identificador.
    ///
    /// # Return
    ///
    /// Lo que el detalle muestra de la entrada.
    pub fn get_entry(&self, id: String) -> Result<GetVaultEntryDto, MobileError> {
        // 1. Traducir lo que llega: el identificador en texto al del núcleo.
        let id: VaultEntryId = VaultEntryId::parse(&id)?;

        // 2. Tomar el `Mutex` de la bóveda.
        let vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Pedirle la entrada al núcleo. Si no existe, avisar a la app.
        let entry: &vault::VaultEntry = match vault.get_entry(id) {
            Some(entry) => entry,
            None => return Err(MobileError::EntryNotFoundError),
        };

        // 4. Traducir la entrada del núcleo a lo que ve el detalle.
        let detail: GetVaultEntryDto = (id, entry).into();

        Ok(detail)
    }

    /// # Uso
    ///
    /// ¿Cómo se editan los datos de una entrada?
    ///
    /// Se cambian solo los que llegan en `input`; los que llegan en `None` se quedan como están.
    /// La bóveda se guarda en el archivo después del cambio.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada, como texto.
    /// - `input`: los cambios.
    ///
    /// # Errores
    ///
    /// - [`MobileError::InvalidEntryIdError`] si `id` no es un identificador de entrada válido.
    /// - El [`MobileError`] del servicio, si llega un servicio nuevo que no es válido.
    /// - [`MobileError::EmptySecretError`] si llega una contraseña nueva vacía o solo con
    ///   espacios.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::EntryNotFoundError`] si la bóveda no tiene ninguna entrada con ese
    ///   identificador.
    /// - [`MobileError::EntryNameTooShortError`] si llega un nombre nuevo con menos de 3
    ///   caracteres.
    /// - El [`MobileError`] del cifrado o del archivo, si no se pudo guardar la bóveda.
    pub fn update_entry(&self, id: String, input: UpdateVaultEntryDto) -> Result<(), MobileError> {
        // 1. Traducir el identificador en texto al del núcleo.
        let id: VaultEntryId = VaultEntryId::parse(&id)?;

        // 2. Traducir los cambios a los del núcleo, antes de tomar el `Mutex`.
        let input: vault::UpdateVaultEntryDto = input.try_into()?;

        // 3. Tomar el `Mutex` de la bóveda, con `mut` porque editar la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 4. Editar la entrada en el núcleo.
        vault.update_entry(id, input)?;

        // 5. No hay nada que devolver.
        Ok(())
    }

    /// # Uso
    ///
    /// ¿Cómo se borra una entrada de la bóveda?
    ///
    /// Se borra la entrada con el identificador `id`, y la bóveda se guarda en el archivo.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada, como texto.
    ///
    /// # Errores
    ///
    /// - [`MobileError::InvalidEntryIdError`] si `id` no es un identificador de entrada válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::EntryNotFoundError`] si la bóveda no tiene ninguna entrada con ese
    ///   identificador.
    /// - El [`MobileError`] del cifrado o del archivo, si no se pudo guardar la bóveda.
    pub fn delete_entry(&self, id: String) -> Result<(), MobileError> {
        // 1. Traducir lo que llega: el identificador en texto al del núcleo.
        let id: VaultEntryId = VaultEntryId::parse(&id)?;

        // 2. Tomar el `Mutex` de la bóveda, con `mut` porque borrar la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Borrar la entrada en el núcleo.
        vault.delete_entry(id)?;

        // 4. No hay nada que devolver.
        Ok(())
    }

    /// # Uso
    ///
    /// ¿Qué secretos muestra la app al pulsar el ojo de una entrada?
    ///
    /// Los de la entrada con el identificador `id`, según su tipo. La app lo llama solo cuando la
    /// persona pulsa el ojo o copia un secreto oculto.
    ///
    /// Lo que devuelve es una copia en claro que cruza a la app y que ya no se borra de la
    /// memoria al soltarse (decisión 0006).
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada, como texto.
    ///
    /// # Errores
    ///
    /// - [`MobileError::InvalidEntryIdError`] si `id` no es un identificador de entrada válido.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::EntryNotFoundError`] si la bóveda no tiene ninguna entrada con ese
    ///   identificador.
    ///
    /// # Return
    ///
    /// Los secretos de la entrada, en claro.
    pub fn expose_secrets(&self, id: String) -> Result<ExposeVaultEntryTypeDto, MobileError> {
        // 1. Traducir el identificador en texto al del núcleo.
        let id: VaultEntryId = VaultEntryId::parse(&id)?;

        // 2. Tomar el `Mutex` de la bóveda.
        let vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Pedirle la entrada al núcleo. Si no existe, avisar a la app.
        let entry: &vault::VaultEntry = match vault.get_entry(id) {
            Some(entry) => entry,
            None => return Err(MobileError::EntryNotFoundError),
        };

        // 4. Sacar los secretos de su tipo.
        let secrets: ExposeVaultEntryTypeDto = entry.entry_type().into();

        Ok(secrets)
    }
}
