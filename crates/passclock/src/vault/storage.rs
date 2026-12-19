//! # Uso
//!
//! ¿Cómo se guarda y se abre la bóveda?
//!
//! En este módulo vive todo lo del archivo `.trhn`: su cabecera, la conversión a CBOR y la
//! escritura en el disco.
mod body;
mod error;
mod header;

use std::fs::{self, File};
use std::io::{Error, Write};
use std::path::{Path, PathBuf};

use zeroize::Zeroizing;

use crate::crypto::{CryptoError, EncryptedData, VaultKey, VaultLock, VaultLockCredential};

use super::{Vault, VaultContent, VaultError};

use body::FileBody;
pub use error::StorageError;
use header::{FileHeader, HEADER_LEN};

impl Vault {
    /// # Uso
    ///
    /// ¿Cómo se guarda la bóveda en el archivo `.trhn`?
    ///
    /// Se guarda entera, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se arma la cabecera: la marca y la versión del formato.
    /// 2. Se convierte el contenido a CBOR y se cifra con la llave de la bóveda. Los bytes en
    ///    claro se borran de la memoria al terminar.
    /// 3. Se arma el cuerpo, con las cerraduras y el contenido cifrado, y se convierte a CBOR.
    /// 4. Se juntan la cabecera y el cuerpo en los bytes del archivo.
    /// 5. Se escriben en el disco, en `self.path`, sin dejar nunca el archivo a medias.
    ///
    /// # Errores
    ///
    /// - [`VaultError::StorageFailed`] con [`StorageError::EncodeFailed`] si no se pudo convertir
    ///   el contenido o el cuerpo a CBOR.
    /// - [`VaultError::CryptoFailed`] con
    ///   [`CryptoError::OsError`](super::CryptoError::OsError) si el sistema operativo no pudo
    ///   entregar bytes al azar para el nonce.
    /// - [`VaultError::CryptoFailed`] con
    ///   [`CryptoError::DataTooLong`](super::CryptoError::DataTooLong) si el contenido pasa de
    ///   256 GiB.
    /// - [`VaultError::StorageFailed`] con [`StorageError::WriteFailed`] si no se pudo escribir
    ///   el archivo en el disco.
    pub(super) fn save(&self) -> Result<(), VaultError> {
        // 1. La cabecera: la marca y la versión del formato.
        let header: FileHeader = FileHeader::new();
        let header_bytes: Vec<u8> = header.to_bytes();

        // 2. Convertir el contenido a CBOR (un serializador) en claro y cifrarlo con la llave de la bóveda.
        let content_cbor: Vec<u8> = match cbor4ii::serde::to_vec(Vec::new(), &self.content) {
            Ok(bytes) => bytes,
            Err(_) => return Err(StorageError::EncodeFailed.into()),
        };
        let content_bytes: Zeroizing<Vec<u8>> = Zeroizing::new(content_cbor);

        let data: EncryptedData = self.vault_key.lock(&content_bytes)?;

        // 3. El cuerpo: las cerraduras y el contenido cifrado, convertidos juntos a CBOR.
        let body: FileBody = FileBody {
            vault_locks: self.vault_locks.clone(),
            data,
        };
        let body_bytes: Vec<u8> = match cbor4ii::serde::to_vec(Vec::new(), &body) {
            Ok(bytes) => bytes,
            Err(_) => return Err(StorageError::EncodeFailed.into()),
        };

        // 4. El archivo: la cabecera seguida del cuerpo.
        let mut file_bytes: Vec<u8> = Vec::new();
        file_bytes.extend_from_slice(&header_bytes);
        file_bytes.extend_from_slice(&body_bytes);

        // 5. Guardar el archivo en el disco.
        if let Err(error) = write_file(&self.path, &file_bytes) {
            return Err(StorageError::WriteFailed(error.kind()).into());
        }

        Ok(())
    }

    /// # Uso
    ///
    /// ¿Cómo se abre una bóveda guardada?
    ///
    /// Se abre con la credencial que presenta la persona, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se lee el archivo entero.
    /// 2. Se comprueba la cabecera: la marca, y que la versión no sea más nueva que la de esta app.
    /// 3. Se convierte el cuerpo de CBOR en sus cerraduras y su contenido cifrado.
    /// 4. Se busca la cerradura que se abre con la clase de la credencial.
    /// 5. Se abre con la credencial, y entrega la llave de la bóveda.
    /// 6. Se descifra el contenido con esa llave. Antes, su etiqueta comprueba que nadie lo
    ///    modificó.
    /// 7. Se convierte el contenido de CBOR en sus elementos, sin volver a comprobar sus reglas.
    /// 8. Se arma la bóveda.
    ///
    /// La bóveda queda abierta en la RAM, igual que al crearla con `new`.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir la bóveda; hoy, la contraseña
    ///   maestra. Se entrega por valor, y se borra de la memoria en cuanto se abre su cerradura.
    /// - `path`: la ruta completa del archivo `.trhn`.
    ///
    /// # Errores
    ///
    /// - [`VaultError::StorageFailed`] con [`StorageError::ReadFailed`] si no se pudo leer el
    ///   archivo: por ejemplo, porque no existe o porque falta permiso.
    /// - [`VaultError::StorageFailed`] con [`StorageError::InvalidFile`] si el archivo no es una
    ///   bóveda de passclock.
    /// - [`VaultError::StorageFailed`] con [`StorageError::IncompatibleVersion`] si la bóveda es
    ///   de una versión de passclock más nueva que esta.
    /// - [`VaultError::StorageFailed`] con [`StorageError::DecodeFailed`] si el cuerpo o el
    ///   contenido del archivo están dañados.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::NoCredentialMatch`] si la bóveda no
    ///   tiene ninguna cerradura que se abra con esa clase de credencial.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::DecryptionFailed`] si la credencial no
    ///   es la correcta, o si alguien modificó el archivo.
    /// - [`VaultError::CryptoFailed`] con otro [`CryptoError`] si la cerradura está dañada.
    ///
    /// # Return
    ///
    /// La bóveda abierta.
    pub fn open(credential: VaultLockCredential, path: PathBuf) -> Result<Self, VaultError> {
        // 1. Leer el archivo entero.
        let file_bytes: Vec<u8> = match fs::read(&path) {
            Ok(bytes) => bytes,
            Err(error) => return Err(StorageError::ReadFailed(error.kind()).into()),
        };

        // 2. La cabecera: la marca y la versión del formato.
        let (header_bytes, body_bytes): (&[u8; HEADER_LEN], &[u8]) =
            match file_bytes.split_first_chunk::<HEADER_LEN>() {
                Some(parts) => parts,
                None => return Err(StorageError::InvalidFile.into()),
            };
        FileHeader::from_bytes(header_bytes)?;

        // 3. El cuerpo: las cerraduras y el contenido cifrado.
        let body: FileBody = match cbor4ii::serde::from_slice(body_bytes) {
            Ok(body) => body,
            Err(_) => return Err(StorageError::DecodeFailed.into()),
        };

        // 4. Buscar la cerradura que se abre con la clase de la credencial.
        let found: Option<&VaultLock> = body
            .vault_locks
            .iter()
            .find(|vault_lock| vault_lock.matches_credential(&credential));

        let vault_lock: &VaultLock = match found {
            Some(vault_lock) => vault_lock,
            None => return Err(CryptoError::NoCredentialMatch.into()),
        };

        // 5. Abrir la cerradura correspondiente con la credencial correspondiente.
        let vault_key: VaultKey = vault_lock.open_vault_lock(credential)?;

        // 6. Descifrar el contenido con la llave de la bóveda.
        let content_bytes: Zeroizing<Vec<u8>> = vault_key.unlock(&body.data)?;

        // 7. Convertir el contenido de CBOR en sus elementos.
        let content: VaultContent = match cbor4ii::serde::from_slice(&content_bytes) {
            Ok(content) => content,
            Err(_) => return Err(StorageError::DecodeFailed.into()),
        };

        // 8. Armar la bóveda, abierta.
        Ok(Self {
            content,
            vault_key,
            vault_locks: body.vault_locks,
            path,
        })
    }
}

/// # Uso
///
/// ¿Cómo se escribe un archivo sin dejarlo nunca a medias?
///
/// Se escribe primero al lado, en un archivo temporal, y después se sustituye el original de un
/// solo golpe, de acuerdo con los siguientes pasos:
///
/// 1. Se arma la ruta del temporal: la misma ruta con `.tmp` al final, en la misma carpeta,
///    porque renombrar no funciona entre discos distintos.
/// 2. Se crea el temporal y se escriben en él todos los bytes.
/// 3. Se obliga a que los bytes lleguen al disco, y se cierra el temporal.
/// 4. Se renombra el temporal con el nombre del original, que queda sustituido en una sola
///    operación.
///
/// Si algo falla antes del paso 4, el original sigue intacto. Si queda un temporal a medias, el
/// siguiente guardado lo sobrescribe.
///
/// # Parámetros
///
/// - `path`: la ruta del archivo que se quiere escribir.
/// - `bytes`: el contenido completo del archivo.
///
/// # Errores
///
/// - [`std::io::Error`] si el sistema operativo no pudo crear, escribir o renombrar el archivo:
///   por ejemplo, porque falta permiso, porque el disco está lleno o porque otro programa lo
///   tiene bloqueado.
fn write_file(path: &Path, bytes: &[u8]) -> Result<(), Error> {
    // 1. Ruta temporal: la misma ruta con `.tmp` al final, en la misma carpeta.
    let temp_path: PathBuf = path.with_added_extension("tmp");

    // 2. Crear el archivo temporal y escribir todos los bytes.
    let mut temp_file: File = File::create(&temp_path)?;
    temp_file.write_all(bytes)?;

    // 3. Forzar a que los bytes lleguen al disco y cerrar el temporal.
    temp_file.sync_all()?;
    drop(temp_file);

    // 4. Renombrar el temporal con el nombre del original, que queda sustituido en una sola operación.
    fs::rename(&temp_path, path)?;

    Ok(())
}

/// # Uso
///
/// ¿Cómo se evita sustituir una bóveda que ya existe por una nueva y vacía?
///
/// Comprobando, antes de crear la bóveda nueva, que en su ruta no hay ya ningún archivo. Hace
/// falta porque `save` sustituye lo que encuentre sin preguntar.
///
/// # Parámetros
///
/// - `path`: la ruta donde se va a crear la bóveda nueva.
///
/// # Errores
///
/// - [`StorageError::FileAlreadyExists`] si ya hay un archivo en `path`.
/// - [`StorageError::WriteFailed`] si el sistema operativo no deja comprobarlo, por ejemplo
///   porque falta permiso para mirar la carpeta. Si no se puede mirar, tampoco se podría escribir.
pub(super) fn ensure_file_does_not_exist(path: &Path) -> Result<(), StorageError> {
    // 1. Preguntar al sistema operativo si ya hay algo en esa ruta.
    let file_exists: bool = match path.try_exists() {
        Ok(exists) => exists,
        Err(error) => return Err(StorageError::WriteFailed(error.kind())),
    };

    // 2. Si lo hay, negarse
    if file_exists {
        return Err(StorageError::FileAlreadyExists);
    }

    Ok(())
}
