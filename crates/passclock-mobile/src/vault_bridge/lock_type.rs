//! # Uso
//!
//! ¿Cómo sabe la app de qué formas se puede abrir una bóveda que está cerrada?
//!
//! Con la función de este módulo, que contesta qué candados tiene el archivo, y con el enum que
//! dice de qué tipo es cada uno. No está en `VaultBridge` porque ese es la bóveda abierta.

use std::path::Path;

use passclock::vault::{Vault, VaultLockType};

use crate::MobileError;

/// # Uso
///
/// ¿De qué tipo es un candado de la bóveda?
///
/// En Kotlin es el enum `VaultLockTypeDto`. Solo dice el tipo: lo que el núcleo guarda para volver
/// a calcular la llave del candado, como la sal o la semilla, no cruza a la app. Solo viaja del
/// núcleo a la app, así que solo tiene una traducción.
#[derive(uniffi::Enum)]
pub enum VaultLockTypeDto {
    /// El candado de la contraseña maestra. Está siempre.
    MasterPassword,

    /// El candado del código de recuperación. Está siempre.
    RecoveryCode,

    /// El candado de la huella o la cara. Está solo si la persona activó la biometría.
    Biometric,
}

impl From<VaultLockType> for VaultLockTypeDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte el tipo de candado del núcleo en el que ve la app?
    ///
    /// Variante por variante, sin comodines: al añadir un tipo de candado nuevo, el compilador
    /// obliga a escribir aquí su pareja.
    ///
    /// # Parámetros
    ///
    /// - `lock_type`: el tipo de candado del núcleo.
    ///
    /// # Return
    ///
    /// El tipo de candado tal como lo ve la app.
    fn from(lock_type: VaultLockType) -> Self {
        match lock_type {
            VaultLockType::MasterPassword { .. } => VaultLockTypeDto::MasterPassword,
            VaultLockType::RecoveryCode => VaultLockTypeDto::RecoveryCode,
            VaultLockType::Biometric { .. } => VaultLockTypeDto::Biometric,
        }
    }
}

/// # Uso
///
/// ¿Cómo sabe la app qué candados tiene la bóveda antes de abrirla?
///
/// Se lo pregunta a esta función, que lo averigua de acuerdo con los siguientes pasos:
///
/// 1. El núcleo lee el archivo y saca sus candados, sin descifrar nada.
/// 2. Se traduce cada uno al tipo que ve la app.
///
/// La app la llama con la bóveda cerrada, para saber si tiene que ofrecer la biometría.
///
/// # Parámetros
///
/// - `path`: la ruta completa del archivo `.trhn` de la bóveda.
///
/// # Errores
///
/// - [`MobileError::InvalidVaultFileError`] si el archivo está dañado o no es una bóveda.
/// - [`MobileError::IncompatibleVersionError`] si la bóveda es de una versión de passclock más
///   nueva que esta app.
/// - [`MobileError::DiskError`] si no se pudo leer el archivo del disco.
///
/// # Return
///
/// Los tipos de los candados que tiene la bóveda.
#[uniffi::export]
pub fn list_vault_locks(path: String) -> Result<Vec<VaultLockTypeDto>, MobileError> {
    // 1. Pedirle al núcleo los candados que hay en el archivo.
    let lock_types: Vec<VaultLockType> = Vault::list_vault_locks(Path::new(&path))?;

    // 2. Traducir cada uno al que ve la app.
    let lock_types: Vec<VaultLockTypeDto> =
        lock_types.into_iter().map(VaultLockTypeDto::from).collect();

    Ok(lock_types)
}
