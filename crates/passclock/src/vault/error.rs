//! # Uso
//!
//! ¿Qué puede salir mal al trabajar con la bóveda?
//!
//! Aquí viven los errores de la bóveda: los suyos propios y los que le llegan de sus partes (las
//! entradas, la criptografía y el archivo), convertidos para que `?` los suba solo.

use super::{CryptoError, FileError, VaultEntryError, VaultEntryId};

/// # Uso
///
/// ¿Qué errores puede dar la bóveda?
///
/// Los que ocurren al crearla, abrirla o guardarla, al añadir, cambiar o quitar sus candados, y al
/// crear, cambiar o borrar sus entradas. Cuando el error viene de una de sus partes, la variante
/// guarda el motivo original.
#[derive(Debug, PartialEq, Eq)]
pub enum VaultError {
    /// El sistema operativo no pudo entregar los bytes al azar para el identificador de una
    /// entrada.
    OsError(getrandom::Error),

    /// La bóveda no tiene ninguna entrada con ese identificador. Guarda el identificador
    /// recibido.
    EntryNotFound(VaultEntryId),

    /// Los datos de la entrada no cumplen sus reglas. Guarda el motivo.
    InvalidEntry(VaultEntryError),

    /// Falló una operación criptográfica, como generar la llave de la bóveda o crear su
    /// candado. Guarda el motivo.
    CryptoFailed(CryptoError),

    /// No se pudo guardar o abrir el archivo de la bóveda. Guarda el motivo.
    FileFailed(FileError),

    /// La bóveda ya tiene un candado del mismo tipo que la credencial presentada. Solo
    /// puede haber un candado del mismo tipo.
    LockAlreadyExists,

    /// Se quiso quitar un candado obligatorio: el de la contraseña maestra o el del código de
    /// recuperación. Una bóveda no puede quedarse sin ellos.
    LockRequired,
}

/// # Uso
///
/// ¿Cómo llega a la bóveda un error de `getrandom`?
///
/// Se convierte en [`VaultError::OsError`], para que `?` haga la conversión solo.
impl From<getrandom::Error> for VaultError {
    fn from(error: getrandom::Error) -> Self {
        Self::OsError(error)
    }
}

/// # Uso
///
/// ¿Cómo llega a la bóveda un error de una entrada?
///
/// Se convierte en [`VaultError::InvalidEntry`], para que `?` haga la conversión solo.
impl From<VaultEntryError> for VaultError {
    fn from(error: VaultEntryError) -> Self {
        Self::InvalidEntry(error)
    }
}

/// # Uso
///
/// ¿Cómo llega a la bóveda un error de la criptografía?
///
/// Se convierte en [`VaultError::CryptoFailed`], para que `?` haga la conversión solo.
impl From<CryptoError> for VaultError {
    fn from(error: CryptoError) -> Self {
        Self::CryptoFailed(error)
    }
}

/// # Uso
///
/// ¿Cómo llega a la bóveda un error del archivo?
///
/// Se convierte en [`VaultError::FileFailed`], para que `?` haga la conversión solo.
impl From<FileError> for VaultError {
    fn from(error: FileError) -> Self {
        Self::FileFailed(error)
    }
}
