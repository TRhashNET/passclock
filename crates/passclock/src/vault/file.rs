//! # Uso
//!
//! ¿Cómo se guarda y se abre la bóveda?
//!
//! En este módulo vive todo lo del archivo `.trhn`: su cabecera, su cuerpo, la conversión a CBOR
//! y la escritura en el disco.

mod body;
mod error;
mod header;

use std::fs::{self, File};
use std::io::{Error, Write};
use std::path::{Path, PathBuf};
use zeroize::Zeroizing;

use super::{
    Vault, VaultContent, VaultCredential, VaultError, VaultLock, VaultLockType, VaultMeta,
};

use crate::crypto::{CryptoError, DeviceChip, EncryptedData, EncryptionKey};

use body::FileBody;
use header::{FileHeader, HEADER_LEN};

pub use error::FileError;

impl Vault {
    /// # Uso
    ///
    /// ¿Cómo se abre una bóveda guardada?
    ///
    /// Se abre con la credencial que presenta la persona, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se lee el archivo y se saca su cuerpo, con `read_body`: los candados y el contenido
    ///    cifrado.
    /// 2. Se busca el candado que se abre con el tipo de la credencial.
    /// 3. Se abre con la credencial, y entrega la llave de la bóveda.
    /// 4. Se descifra el contenido con esa llave. Antes, su etiqueta comprueba que nadie lo
    ///    modificó.
    /// 5. Se convierte el contenido de CBOR en sus entradas, sin volver a comprobar sus reglas.
    /// 6. Se arma la bóveda.
    ///
    /// La bóveda queda abierta en la RAM, igual que al crearla con `new`.
    ///
    /// # Parámetros
    ///
    /// - `credential`: lo que presenta la persona para abrir la bóveda: la contraseña maestra, el
    ///   código de recuperación o la biometría. Se entrega por valor, y se borra de la memoria en
    ///   cuanto se abre su candado.
    /// - `path`: la ruta completa del archivo `.trhn`.
    /// - `device_chip`: el chip del aparato, que entrega la app. Con el candado de recuperación no
    ///   se usa.
    ///
    /// # Errores
    ///
    /// - [`VaultError::FileFailed`] con [`FileError::ReadFailed`] si no se pudo leer el archivo:
    ///   por ejemplo, porque no existe o porque falta permiso.
    /// - [`VaultError::FileFailed`] con [`FileError::InvalidFormat`] si el archivo no es una
    ///   bóveda de passclock.
    /// - [`VaultError::FileFailed`] con [`FileError::IncompatibleVersion`] si la bóveda es de una
    ///   versión de passclock más nueva que esta.
    /// - [`VaultError::FileFailed`] con [`FileError::DecodeFailed`] si el cuerpo o el contenido
    ///   del archivo están dañados.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::NoCredentialMatch`] si la bóveda no
    ///   tiene ningún candado que se abra con ese tipo de credencial.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::ChipKeyLost`] si la llave del chip ya no
    ///   existe o quedó inutilizada. Hay que abrir la bóveda con otra credencial.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::ChipFailed`] si el chip no pudo hacer el
    ///   cálculo esta vez. Se puede volver a intentar.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::DecryptionFailed`] si la credencial no
    ///   es la correcta, si la bóveda se copió de otro aparato y se abre con un candado atado a su
    ///   chip, o si alguien modificó el archivo.
    /// - [`VaultError::CryptoFailed`] con otro [`CryptoError`] si el candado está dañado.
    ///
    /// # Return
    ///
    /// La bóveda abierta.
    pub fn open(
        credential: VaultCredential,
        path: PathBuf,
        device_chip: &dyn DeviceChip,
    ) -> Result<Self, VaultError> {
        // 1. Leer el archivo y sacar su cuerpo: los candados y el contenido cifrado.
        let body: FileBody = read_body(&path)?;

        // 2. Buscar el candado que se abre con el tipo de la credencial.
        let found: Option<&VaultLock> = body
            .vault_locks
            .iter()
            .find(|vault_lock| vault_lock.matches_credential(&credential));

        let vault_lock: &VaultLock = match found {
            Some(vault_lock) => vault_lock,
            None => return Err(CryptoError::NoCredentialMatch.into()),
        };

        // 3. Abrir el candado con la credencial.
        let vault_key: EncryptionKey = vault_lock.open_vault_lock(credential, device_chip)?;

        // 4. Descifrar el contenido con la llave de la bóveda.
        let content_bytes: Zeroizing<Vec<u8>> = vault_key.decrypt_data(&body.data)?;

        // 5. Convertir el contenido de CBOR en sus entradas.
        let content: VaultContent = match cbor4ii::serde::from_slice(&content_bytes) {
            Ok(content) => content,
            Err(_) => return Err(FileError::DecodeFailed.into()),
        };

        // 6. Armar la bóveda, abierta.
        Ok(Self {
            meta: VaultMeta {
                path,
                vault_key,
                vault_locks: body.vault_locks,
            },
            content,
        })
    }

    /// # Uso
    ///
    /// ¿Qué candados tiene una bóveda que está cerrada?
    ///
    /// Se averigua de acuerdo con los siguientes pasos:
    ///
    /// 1. Se lee el archivo y se saca su cuerpo, con `read_body`. No se descifra nada: los candados
    ///    van en claro, porque hay que leerlos antes de abrir.
    /// 2. Se devuelve el tipo de cada candado.
    ///
    /// Sirve para saber cómo se puede abrir la bóveda antes de pedirle nada a la persona. Los de la
    /// contraseña maestra y el código de recuperación están siempre; los demás, solo si se
    /// añadieron.
    ///
    /// # Parámetros
    ///
    /// - `path`: la ruta completa del archivo `.trhn`.
    ///
    /// # Errores
    ///
    /// - [`VaultError::FileFailed`] con [`FileError::ReadFailed`] si no se pudo leer el archivo.
    /// - [`VaultError::FileFailed`] con [`FileError::InvalidFormat`] si el archivo no es una
    ///   bóveda de passclock.
    /// - [`VaultError::FileFailed`] con [`FileError::IncompatibleVersion`] si la bóveda es de una
    ///   versión de passclock más nueva que esta.
    /// - [`VaultError::FileFailed`] con [`FileError::DecodeFailed`] si el cuerpo está dañado.
    ///
    /// # Return
    ///
    /// Los tipos de los candados, en el orden en que están en el archivo.
    pub fn list_vault_locks(path: &Path) -> Result<Vec<VaultLockType>, VaultError> {
        // 1. Leer el archivo y sacar su cuerpo, sin descifrar nada.
        let body: FileBody = read_body(path)?;

        // 2. Quedarse con el tipo de cada candado.
        let lock_types: Vec<VaultLockType> = body
            .vault_locks
            .into_iter()
            .map(|vault_lock| vault_lock.vault_lock_type)
            .collect();

        Ok(lock_types)
    }

    /// # Uso
    ///
    /// ¿Cómo se guarda la bóveda en el archivo `.trhn`?
    ///
    /// Se guarda entera, de acuerdo con los siguientes pasos:
    ///
    /// 1. Se arma la cabecera: la marca y la versión del formato.
    /// 2. Se convierte el contenido a CBOR y se cifra con la llave de la bóveda. Los bytes en
    ///    claro se borran de la memoria al terminar.
    /// 3. Se arma el cuerpo, con los candados y el contenido cifrado, y se convierte a CBOR.
    /// 4. Se juntan la cabecera y el cuerpo en los bytes del archivo.
    /// 5. Se escriben en el disco, en la ruta de la bóveda, sin dejar nunca el archivo a medias.
    ///
    /// # Errores
    ///
    /// - [`VaultError::FileFailed`] con [`FileError::EncodeFailed`] si no se pudo convertir el
    ///   contenido o el cuerpo a CBOR.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::OsError`] si el sistema operativo no pudo
    ///   entregar bytes al azar para el nonce.
    /// - [`VaultError::CryptoFailed`] con [`CryptoError::DataTooLong`] si el contenido pasa de
    ///   256 GiB.
    /// - [`VaultError::FileFailed`] con [`FileError::WriteFailed`] si no se pudo escribir el
    ///   archivo en el disco.
    pub(super) fn save(&self) -> Result<(), VaultError> {
        // 1. La cabecera: la marca y la versión del formato.
        let header: FileHeader = FileHeader::new();
        let header_bytes: Vec<u8> = header.to_bytes();

        // 2. Convertir el contenido a CBOR, en claro, y cifrarlo con la llave de la bóveda.
        let content_cbor: Vec<u8> = match cbor4ii::serde::to_vec(Vec::new(), &self.content) {
            Ok(bytes) => bytes,
            Err(_) => return Err(FileError::EncodeFailed.into()),
        };
        let content_bytes: Zeroizing<Vec<u8>> = Zeroizing::new(content_cbor);

        let data: EncryptedData = self.meta.vault_key.encrypt_data(&content_bytes)?;

        // 3. El cuerpo: los candados y el contenido cifrado, convertidos juntos a CBOR.
        let body: FileBody = FileBody {
            vault_locks: self.meta.vault_locks.clone(),
            data,
        };
        let body_bytes: Vec<u8> = match cbor4ii::serde::to_vec(Vec::new(), &body) {
            Ok(bytes) => bytes,
            Err(_) => return Err(FileError::EncodeFailed.into()),
        };

        // 4. El archivo: la cabecera seguida del cuerpo.
        let mut file_bytes: Vec<u8> = Vec::new();
        file_bytes.extend_from_slice(&header_bytes);
        file_bytes.extend_from_slice(&body_bytes);

        // 5. Guardar el archivo en el disco.
        if let Err(error) = write(&self.meta.path, &file_bytes) {
            return Err(FileError::WriteFailed(error.kind()).into());
        }

        Ok(())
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
/// No hay que confundirla con `std::fs::write`, que se llama igual y recibe lo mismo. Esa escribe
/// directamente encima del original: si se corta a mitad, por un apagón o porque se cierra la
/// app, deja la bóveda dañada. Por eso el guardado de la bóveda pasa siempre por esta.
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
fn write(path: &Path, bytes: &[u8]) -> Result<(), Error> {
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
/// ¿Está libre la ruta donde se va a crear una bóveda nueva?
///
/// Se comprueba antes de crear la bóveda, en `Vault::new`, para no sustituir una bóveda que ya
/// existe por una nueva y vacía. Hace falta porque `save` sobrescribe lo que encuentre en la ruta
/// sin preguntar. Se comprueba de acuerdo con los siguientes pasos:
///
/// 1. Se pregunta al sistema operativo si ya hay algo en `path`: un archivo, una carpeta o
///    cualquier otra cosa.
/// 2. Si lo hay, se rechaza la ruta.
///
/// Solo mira si la ruta está ocupada. No comprueba que la carpeta exista, que haya permiso para
/// escribir en ella ni que el nombre termine en `.trhn`: si algo de eso falla, el error sale
/// después, al guardar.
///
/// # Parámetros
///
/// - `path`: la ruta completa del archivo `.trhn` donde se va a crear la bóveda nueva.
///
/// # Errores
///
/// - [`FileError::AlreadyExists`] si ya hay algo en `path`, sea una bóveda, otro archivo o una
///   carpeta.
/// - [`FileError::WriteFailed`] si el sistema operativo no deja comprobarlo, por ejemplo porque
///   falta permiso para mirar la carpeta. Si no se puede mirar, tampoco se podría escribir.
///
/// # Return
///
/// `Ok(())` si la ruta está libre y se puede crear la bóveda en ella.
pub(super) fn check_path(path: &Path) -> Result<(), FileError> {
    // 1. Preguntar al sistema operativo si ya hay algo en esa ruta.
    let file_exists: bool = match path.try_exists() {
        Ok(exists) => exists,
        Err(error) => return Err(FileError::WriteFailed(error.kind())),
    };

    // 2. Si lo hay, negarse.
    if file_exists {
        return Err(FileError::AlreadyExists);
    }

    Ok(())
}

/// # Uso
///
/// ¿Cómo se saca del disco el cuerpo de una bóveda, sin abrirla?
///
/// Se saca de acuerdo con los siguientes pasos:
///
/// 1. Se lee el archivo entero.
/// 2. Se comprueba la cabecera: la marca, y que la versión no sea más nueva que la de esta app.
/// 3. Se convierte el cuerpo de CBOR en sus candados y su contenido, que sigue cifrado.
///
/// Es la parte que comparten abrir la bóveda y preguntar qué candados tiene. Los candados y el
/// contenido van en un solo bloque, así que se leen juntos, y cada una usa lo que necesita.
///
/// # Parámetros
///
/// - `path`: la ruta completa del archivo `.trhn`.
///
/// # Errores
///
/// - [`FileError::ReadFailed`] si no se pudo leer el archivo: por ejemplo, porque no existe o
///   porque falta permiso.
/// - [`FileError::InvalidFormat`] si el archivo no es una bóveda de passclock.
/// - [`FileError::IncompatibleVersion`] si la bóveda es de una versión de passclock más nueva que
///   esta.
/// - [`FileError::DecodeFailed`] si el cuerpo está dañado.
///
/// # Return
///
/// El cuerpo del archivo: los candados, en claro, y el contenido, cifrado.
fn read_body(path: &Path) -> Result<FileBody, FileError> {
    // 1. Leer el archivo entero.
    let file_bytes: Vec<u8> = match fs::read(path) {
        Ok(bytes) => bytes,
        Err(error) => return Err(FileError::ReadFailed(error.kind())),
    };

    // 2. La cabecera: la marca y la versión del formato.
    let (header_bytes, body_bytes): (&[u8; HEADER_LEN], &[u8]) =
        match file_bytes.split_first_chunk::<HEADER_LEN>() {
            Some(parts) => parts,
            None => return Err(FileError::InvalidFormat),
        };
    FileHeader::from_bytes(header_bytes)?;

    // 3. El cuerpo: los candados y el contenido cifrado.
    match cbor4ii::serde::from_slice(body_bytes) {
        Ok(body) => Ok(body),
        Err(_) => Err(FileError::DecodeFailed),
    }
}
