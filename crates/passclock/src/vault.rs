//! # Uso
//!
//! ¿Qué es una bóveda?
//!
//! Es el lugar donde viven las entradas de la persona (`VaultEntry`), sean del tipo que sean.
//! Toda bóveda tiene una llave (`vault_key`, una `EncryptionKey`), que cifra su contenido, y al
//! menos un candado (`VaultLock`), que guarda esa llave. Así no se pierde el acceso a ella ni queda
//! desprotegida.

mod content;
mod entry;
mod error;
mod file;
mod meta;

use std::path::PathBuf;

use crate::crypto::EncryptionKey;
use crate::secret::MasterPassword;
use content::VaultContent;
use meta::{VaultLock, VaultMeta};

pub use crate::crypto::CryptoError;
pub use entry::{
    Account, CreateAccountDto, CreateVaultEntryDto, CreateVaultEntryTypeDto, Platform, Service,
    ServiceError, UpdateAccountDto, UpdateVaultEntryDto, UpdateVaultEntryTypeDto, VaultEntry,
    VaultEntryError, VaultEntryField, VaultEntryId, VaultEntryType,
};
pub use error::VaultError;
pub use file::FileError;
pub use meta::VaultCredential;

/// # Uso
///
/// ¿Qué tiene una bóveda abierta?
///
/// Tiene sus metadatos, que dicen dónde vive su archivo y guardan su llave y sus candados, y su
/// contenido, con las entradas. Todo vive en la RAM mientras la bóveda está abierta.
pub struct Vault {
    /// Lo que la bóveda necesita para abrirse y guardarse: dónde vive su archivo, su llave y sus
    /// candados.
    meta: VaultMeta,

    /// Las entradas de la bóveda.
    content: VaultContent,
}

impl Vault {
    /// # Uso
    ///
    /// ¿Cómo nace una bóveda?
    ///
    /// Una bóveda nace una sola vez, en el primer arranque, cuando la persona elige su contraseña
    /// maestra. Se crea de acuerdo con los siguientes pasos:
    ///
    /// 1. Se comprueba que en `path` no hay ya ningún archivo, para no sustituir una bóveda que
    ///    ya existe por una vacía.
    /// 2. Se genera la llave de la bóveda al azar.
    /// 3. Se prepara la contraseña maestra como credencial del candado.
    /// 4. Se crea el candado de la contraseña maestra, que guarda una copia cifrada de la llave.
    /// 5. Se arma la bóveda, todavía sin entradas.
    /// 6. Se guarda en el archivo de `path`, para que exista en el disco desde el primer momento.
    ///
    /// La bóveda queda guardada en el disco y, además, abierta en la RAM, lista para recibir sus
    /// otros candados y sus entradas.
    ///
    /// # Parámetros
    ///
    /// - `master_password`: la contraseña maestra que eligió la persona, ya preparada. Se entrega
    ///   por valor, y se borra de la memoria en cuanto se crea su candado.
    /// - `path`: la ruta completa del archivo `.trhn` donde se guardará la bóveda. No puede haber
    ///   ya ningún archivo en ella.
    ///
    /// # Errores
    ///
    /// - [`VaultError::FileFailed`] con [`FileError::AlreadyExists`] si ya hay un archivo en
    ///   `path`.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::OsError`] si el sistema operativo no pudo
    ///   entregar bytes al azar para la llave, la sal o el nonce.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::KeyDerivationFailed`] si Argon2id no pudo
    ///   sacar la llave del candado. Con los ajustes fijos de passclock no debería ocurrir nunca.
    /// - [`VaultError::FileFailed`] con otro [`FileError`] si no se pudo comprobar la ruta,
    ///   convertir la bóveda a CBOR o escribirla en el disco.
    ///
    /// # Return
    ///
    /// La bóveda nueva, guardada en el disco, abierta y sin entradas.
    pub fn new(master_password: MasterPassword, path: PathBuf) -> Result<Self, VaultError> {
        // 1. Comprobar que no hay ya un archivo en la ruta, para no sustituir una bóveda existente.
        file::check_path(&path)?;

        // 2. Generar la llave de la bóveda.
        let vault_key: EncryptionKey = EncryptionKey::generate()?;

        // 3. Preparar la contraseña maestra como credencial del candado.
        let credential: VaultCredential = VaultCredential::MasterPassword(master_password);

        // 4. Crear el candado de la bóveda con la llave y la credencial.
        let vault_lock: VaultLock = VaultLock::create_vault_lock(&vault_key, credential)?;

        // 5. Armar la bóveda, todavía sin entradas.
        let vault: Vault = Self {
            meta: VaultMeta {
                path,
                vault_key,
                vault_locks: vec![vault_lock],
            },
            content: VaultContent::default(),
        };

        // 6. Guardarla en el disco.
        vault.save()?;

        // 7. Devolverla abierta.
        Ok(vault)
    }

    /// # Uso
    ///
    /// ¿Cómo se guarda una entrada nueva en la bóveda?
    ///
    /// Se guarda de acuerdo con los siguientes pasos:
    ///
    /// 1. Se genera un identificador al azar, que no cambia nunca.
    /// 2. Se crea la entrada con ese identificador y sus datos, después de comprobar que cumplen
    ///    sus reglas.
    /// 3. Se mete en la bóveda abierta.
    /// 4. Se guarda la bóveda en el disco.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos de la entrada nueva, ver [`CreateVaultEntryDto`].
    ///
    /// # Errores
    ///
    /// - [`VaultError::OsError`] si el sistema operativo no pudo entregar los bytes al azar del
    ///   identificador. La bóveda no cambia.
    /// - [`VaultError::InvalidEntry`] si el nombre tiene menos de 3 caracteres. La bóveda no
    ///   cambia.
    /// - [`VaultError::FileFailed`] o [`VaultError::CryptoFailed`] si no se pudo guardar la
    ///   bóveda en el disco. La entrada sí queda en la bóveda abierta, y llegará al disco con el
    ///   siguiente guardado que salga bien.
    ///
    /// # Return
    ///
    /// El identificador de la entrada nueva.
    pub fn create_entry(&mut self, input: CreateVaultEntryDto) -> Result<VaultEntryId, VaultError> {
        // 1. Generar un identificador al azar.
        let id: VaultEntryId = VaultEntryId::random()?;

        // 2. Crear la entrada con su identificador, comprobando sus reglas.
        let entry: VaultEntry = VaultEntry::new(id, input)?;

        // 3. Meterla en la bóveda abierta.
        self.content.entries.insert(id, entry);

        // 4. Guardar la bóveda en el disco.
        self.save()?;

        // 5. Devolver su identificador.
        Ok(id)
    }

    /// # Uso
    ///
    /// ¿Qué entradas tiene la bóveda?
    ///
    /// Todas, cada una con su identificador. Salen sin un orden fijo: quien las muestre las ordena
    /// como necesite.
    ///
    /// # Return
    ///
    /// Una lista con cada entrada y su identificador, vacía si la bóveda todavía no tiene ninguna.
    pub fn list_entries(&self) -> Vec<(VaultEntryId, &VaultEntry)> {
        let mut entries: Vec<(VaultEntryId, &VaultEntry)> = Vec::new();

        for (id, entry) in &self.content.entries {
            entries.push((*id, entry));
        }

        entries
    }

    /// # Uso
    ///
    /// ¿Cómo se busca una entrada concreta de la bóveda?
    ///
    /// Por su identificador, que no cambia nunca.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada que se busca.
    ///
    /// # Return
    ///
    /// `Some` con la entrada si la bóveda la tiene, o `None` si no tiene ninguna con ese
    /// identificador.
    pub fn get_entry(&self, id: VaultEntryId) -> Option<&VaultEntry> {
        self.content.entries.get(&id)
    }

    /// # Uso
    ///
    /// ¿Cómo se cambian los datos de una entrada?
    ///
    /// Se cambian de acuerdo con los siguientes pasos:
    ///
    /// 1. Se busca la entrada por su identificador.
    /// 2. Se cambian los datos que llegan, después de comprobar que cumplen sus reglas. Los que
    ///    no llegan se quedan como estaban.
    /// 3. Se guarda la bóveda en el disco.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada que se quiere cambiar.
    /// - `input`: los datos nuevos, ver [`UpdateVaultEntryDto`].
    ///
    /// # Errores
    ///
    /// - [`VaultError::EntryNotFound`] si la bóveda no tiene ninguna entrada con ese
    ///   identificador. La bóveda no cambia.
    /// - [`VaultError::InvalidEntry`] si el nombre nuevo tiene menos de 3 caracteres. La bóveda
    ///   no cambia.
    /// - [`VaultError::FileFailed`] o [`VaultError::CryptoFailed`] si no se pudo guardar la
    ///   bóveda en el disco. El cambio sí queda en la bóveda abierta, y llegará al disco con el
    ///   siguiente guardado que salga bien.
    pub fn update_entry(
        &mut self,
        id: VaultEntryId,
        input: UpdateVaultEntryDto,
    ) -> Result<(), VaultError> {
        // 1. Buscar la entrada.
        let entry: &mut VaultEntry = match self.content.entries.get_mut(&id) {
            Some(entry) => entry,
            None => return Err(VaultError::EntryNotFound(id)),
        };

        // 2. Cambiar sus datos, comprobando sus reglas.
        entry.update(input)?;

        // 3. Guardar la bóveda en el disco.
        self.save()?;

        Ok(())
    }

    /// # Uso
    ///
    /// ¿Cómo se borra una entrada de la bóveda?
    ///
    /// Se borra de acuerdo con los siguientes pasos:
    ///
    /// 1. Se quita la entrada de la bóveda abierta. Sus datos se borran de la memoria al
    ///    soltarse.
    /// 2. Se guarda la bóveda en el disco.
    ///
    /// # Parámetros
    ///
    /// - `id`: el identificador de la entrada que se quiere borrar.
    ///
    /// # Errores
    ///
    /// - [`VaultError::EntryNotFound`] si la bóveda no tiene ninguna entrada con ese
    ///   identificador. La bóveda no cambia.
    /// - [`VaultError::FileFailed`] o [`VaultError::CryptoFailed`] si no se pudo guardar la
    ///   bóveda en el disco. La entrada sí queda borrada de la bóveda abierta, y desaparecerá del
    ///   disco con el siguiente guardado que salga bien.
    pub fn delete_entry(&mut self, id: VaultEntryId) -> Result<(), VaultError> {
        // 1. Quitar la entrada de la bóveda abierta.
        let removed: Option<VaultEntry> = self.content.entries.remove(&id);
        if removed.is_none() {
            return Err(VaultError::EntryNotFound(id));
        }

        // 2. Guardar la bóveda en el disco.
        self.save()?;

        Ok(())
    }
}
