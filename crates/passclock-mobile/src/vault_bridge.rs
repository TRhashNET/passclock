//! # Uso
//!
//! ¿Cómo usan las apps de Android e iOS la bóveda del núcleo?
//!
//! A través de `VaultBridge`, el puente de este módulo, que traduce lo que manda la app a los
//! tipos del núcleo y lo que devuelve el núcleo a los tipos que ve la app.
mod credential;
mod device_chip;
mod entry;
mod lock_type;
mod recovery;

use std::path::PathBuf;
use std::sync::{Arc, Mutex, MutexGuard};

use passclock::secret::{MasterPassword, RecoveryCode};
use passclock::vault::{self, RecoveryAccess, Vault, VaultCredential, VaultEntryId};

use crate::MobileError;

use credential::VaultCredentialDto;
use device_chip::{DeviceChipBridge, MobileDeviceChip};
use entry::{
    CreateVaultEntryDto, ExposeVaultEntryTypeDto, GetVaultEntryDto, ListVaultEntryDto,
    UpdateVaultEntryDto,
};
use recovery::RecoveryAccessDto;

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
    /// 1. Se preparan la contraseña maestra que eligió la persona y su código de recuperación.
    /// 2. Se crea el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
    /// 3. Se crea la bóveda en el archivo de `path`, que queda guardada y abierta.
    ///
    /// # Parámetros
    ///
    /// - `master_password`: la contraseña maestra que eligió la persona.
    /// - `recovery_code`: el código de recuperación que la persona ya guardó fuera del móvil.
    /// - `path`: la ruta completa del archivo `.trhn` donde se guardará la bóveda.
    /// - `mobile_device_chip`: el chip del móvil, tal como lo implementa la app. El candado de la
    ///   contraseña maestra queda atado a él.
    ///
    /// # Errores
    ///
    /// - [`MobileError::EmptySecretError`] si la contraseña maestra o el código de recuperación
    ///   están vacíos.
    /// - [`MobileError::ControlCharacterError`] si la contraseña maestra lleva caracteres de
    ///   control.
    /// - [`MobileError::SecretTooShortError`] si la contraseña maestra es demasiado corta.
    /// - [`MobileError::InvalidRecoveryCodeError`] si el código de recuperación está mal escrito.
    /// - [`MobileError::VaultAlreadyExistsError`] si ya hay un archivo en `path`.
    /// - [`MobileError::ChipKeyLostError`] o [`MobileError::ChipFailedError`] si el chip no pudo
    ///   hacer su cálculo.
    /// - [`MobileError::SystemError`] si el sistema operativo no pudo entregar bytes al azar.
    /// - [`MobileError::DiskError`] si no se pudo escribir el archivo en el disco.
    ///
    /// # Return
    ///
    /// La bóveda nueva, abierta y sin entradas.
    #[uniffi::constructor]
    pub fn new(
        master_password: String,
        recovery_code: String,
        path: String,
        mobile_device_chip: Arc<dyn MobileDeviceChip>,
    ) -> Result<Self, MobileError> {
        // 1. Preparar la contraseña maestra y el código de recuperación.
        let master_password: MasterPassword = MasterPassword::new(master_password)?;
        let recovery_code: RecoveryCode = RecoveryCode::new(recovery_code)?;

        // 2. Crear el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
        let device_chip: DeviceChipBridge = DeviceChipBridge { mobile_device_chip };

        // 3. Crear la bóveda en el archivo.
        let vault: Vault = Vault::new(
            master_password,
            recovery_code,
            PathBuf::from(path),
            &device_chip,
        )?;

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
    /// 2. Se crea el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
    /// 3. Se abre la bóveda del archivo de `path` con esa credencial.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir la bóveda, ver [`VaultCredentialDto`].
    /// - `path`: la ruta completa del archivo `.trhn` de la bóveda.
    /// - `mobile_device_chip`: el chip del móvil, tal como lo implementa la app. Tiene que ser el
    ///   mismo con el que se creó el candado.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] de la credencial, si no cumple sus reglas.
    /// - [`MobileError::InvalidCredentialError`] si la credencial no es la correcta, si la bóveda se
    ///   copió de otro móvil o si alguien modificó el archivo.
    /// - [`MobileError::LockNotFoundError`] si la bóveda no tiene ningún candado que se abra con ese
    ///   tipo de credencial.
    /// - [`MobileError::ChipKeyLostError`] si la llave del chip ya no existe o quedó inutilizada.
    ///   Hay que abrir la bóveda con otra credencial.
    /// - [`MobileError::ChipFailedError`] si el chip no pudo hacer el cálculo esta vez.
    /// - [`MobileError::InvalidVaultFileError`] si el archivo está dañado o no es una bóveda.
    /// - [`MobileError::IncompatibleVersionError`] si la bóveda es de una versión de passclock más
    ///   nueva que esta app.
    /// - [`MobileError::DiskError`] si no se pudo leer el archivo del disco.
    ///
    /// # Return
    ///
    /// La bóveda abierta.
    #[uniffi::constructor]
    pub fn open(
        credential: VaultCredentialDto,
        path: String,
        mobile_device_chip: Arc<dyn MobileDeviceChip>,
    ) -> Result<Self, MobileError> {
        // 1. Traducir la credencial que manda la app a la del núcleo.
        let credential: VaultCredential = credential.try_into()?;

        // 2. Crear el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
        let device_chip: DeviceChipBridge = DeviceChipBridge { mobile_device_chip };

        // 3. Abrir la bóveda del archivo con esa credencial.
        let vault: Vault = Vault::open(credential, PathBuf::from(path), &device_chip)?;

        Ok(Self {
            vault: Mutex::new(vault),
        })
    }

    /// # Uso
    ///
    /// ¿Cómo se activa la huella en una bóveda que ya está abierta?
    ///
    /// Se le añade su candado, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se traduce la credencial que manda la app a la del núcleo.
    /// 2. Se crea el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
    /// 3. Se toma el `Mutex` de la bóveda.
    /// 4. Se añade el candado a la bóveda, que se guarda en el archivo.
    ///
    /// Sirve para cualquier candado opcional, y hoy el único es el de la huella. Los de la contraseña
    /// maestra y el código de recuperación existen desde que nace la bóveda, así que nunca se añaden.
    ///
    /// # Parámetros
    ///
    /// - `credential`: su tipo dice qué candado se añade. Para la huella es
    ///   [`VaultCredentialDto::Biometric`], que no lleva ningún dato.
    /// - `mobile_device_chip`: el chip del móvil, tal como lo implementa la app. El candado de la
    ///   huella queda atado a él.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] de la credencial, si no cumple sus reglas.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::LockAlreadyExistsError`] si la bóveda ya tiene un candado de ese tipo.
    /// - [`MobileError::ChipKeyLostError`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`MobileError::ChipFailedError`] si el chip no pudo hacer el cálculo esta vez.
    /// - [`MobileError::SystemError`] si el sistema operativo no pudo entregar bytes al azar.
    /// - [`MobileError::DiskError`] si no se pudo guardar la bóveda en el disco.
    ///
    /// En todos los casos, la bóveda se queda con los candados de antes.
    pub fn add_vault_lock(
        &self,
        credential: VaultCredentialDto,
        mobile_device_chip: Arc<dyn MobileDeviceChip>,
    ) -> Result<(), MobileError> {
        // 1. Traducir la credencial que manda la app a la del núcleo.
        let credential: VaultCredential = credential.try_into()?;

        // 2. Crear el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
        let device_chip: DeviceChipBridge = DeviceChipBridge { mobile_device_chip };

        // 3. Tomar el `Mutex` de la bóveda, con `mut` porque añadir un candado la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 4. Añadir el candado en el núcleo, que guarda la bóveda.
        vault.add_vault_lock(credential, &device_chip)?;

        Ok(())
    }

    /// # Uso
    ///
    /// ¿Cómo se desactiva la huella en una bóveda que ya está abierta?
    ///
    /// Se le quita su candado, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se traduce la credencial que manda la app a la del núcleo.
    /// 2. Se toma el `Mutex` de la bóveda.
    /// 3. Se quita el candado de la bóveda, que se guarda en el archivo.
    ///
    /// Solo se pierde esa forma de entrar: las entradas y los demás candados siguen igual. No hace
    /// falta el chip, porque quitar un candado no calcula ninguna llave.
    ///
    /// # Parámetros
    ///
    /// - `credential`: su tipo dice qué candado se quita. Para la huella es
    ///   [`VaultCredentialDto::Biometric`], que no lleva ningún dato.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] de la credencial, si no cumple sus reglas.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::LockNotFoundError`] si la bóveda no tiene ningún candado de ese tipo.
    /// - [`MobileError::LockRequiredError`] si el candado es obligatorio: el de la contraseña maestra
    ///   o el del código de recuperación.
    /// - [`MobileError::SystemError`] si el sistema operativo no pudo entregar bytes al azar.
    /// - [`MobileError::DiskError`] si no se pudo guardar la bóveda en el disco.
    ///
    /// En todos los casos, la bóveda se queda con los candados de antes.
    pub fn remove_vault_lock(&self, credential: VaultCredentialDto) -> Result<(), MobileError> {
        // 1. Traducir la credencial que manda la app a la del núcleo.
        let credential: VaultCredential = credential.try_into()?;

        // 2. Tomar el `Mutex` de la bóveda, con `mut` porque quitar un candado la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 3. Quitar el candado en el núcleo, que guarda la bóveda.
        vault.remove_vault_lock(credential)?;

        Ok(())
    }

    /// # Uso
    ///
    /// ¿Cómo recupera el acceso quien olvidó su contraseña maestra?
    ///
    /// Antes, la app abre la bóveda con el código de recuperación de la persona, le pide una
    /// contraseña maestra nueva y le da otro código, que la persona guarda y confirma. Con todo eso
    /// reunido llama a esta función una sola vez, y el acceso se recupera de acuerdo con los
    /// siguientes pasos:
    ///
    /// 1. Se traduce la forma de recuperar el acceso que manda la app a la del núcleo.
    /// 2. Se crea el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
    /// 3. Se toma el `Mutex` de la bóveda.
    /// 4. Se cambian los dos candados de la bóveda, que se guarda en el archivo.
    ///
    /// Desde ese momento, la bóveda se abre con la contraseña maestra nueva, y el código con el que
    /// la persona entró deja de servir. Las entradas no cambian.
    ///
    /// Esta función no sabe si la persona guardó su código nuevo. Lo comprueba antes la app, con
    /// `confirm_recovery_code_saved`.
    ///
    /// # Parámetros
    ///
    /// - `recovery`: la forma de recuperar el acceso, con sus credenciales nuevas, ver
    ///   [`RecoveryAccessDto`].
    /// - `mobile_device_chip`: el chip del móvil, tal como lo implementa la app. El candado nuevo
    ///   de la contraseña maestra queda atado a él.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] de las credenciales nuevas, si no cumplen sus reglas.
    /// - [`MobileError::VaultUnavailableError`] si la bóveda quedó a medio escribir por un fallo
    ///   anterior.
    /// - [`MobileError::LockNotFoundError`] si a la bóveda le falta uno de los dos candados, algo
    ///   que solo pasa si alguien modificó el archivo.
    /// - [`MobileError::ChipKeyLostError`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`MobileError::ChipFailedError`] si el chip no pudo hacer el cálculo esta vez.
    /// - [`MobileError::SystemError`] si el sistema operativo no pudo entregar bytes al azar.
    /// - [`MobileError::DiskError`] si no se pudo guardar la bóveda en el disco.
    ///
    /// En todos los casos, la bóveda se queda con los candados de antes, y el código con el que la
    /// persona entró sigue sirviendo.
    pub fn recover_access(
        &self,
        recovery: RecoveryAccessDto,
        mobile_device_chip: Arc<dyn MobileDeviceChip>,
    ) -> Result<(), MobileError> {
        // 1. Traducir la forma de recuperar el acceso que manda la app a la del núcleo.
        let recovery: RecoveryAccess = recovery.try_into()?;

        // 2. Crear el `DeviceChipBridge`, que traduce entre el núcleo y el chip de la app.
        let device_chip: DeviceChipBridge = DeviceChipBridge { mobile_device_chip };

        // 3. Tomar el `Mutex` de la bóveda, con `mut` porque recuperar el acceso la cambia.
        let mut vault: MutexGuard<Vault> = match self.vault.lock() {
            Ok(vault) => vault,
            Err(_) => return Err(MobileError::VaultUnavailableError),
        };

        // 4. Cambiar los candados en el núcleo, que guarda la bóveda.
        vault.recover_access(recovery, &device_chip)?;

        Ok(())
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
