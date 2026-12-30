//! # Uso
//!
//! ¿Cómo vuelve a entrar quien olvidó su contraseña maestra?
//!
//! Abre la bóveda con otra credencial, como el código de recuperación, y elige una contraseña
//! maestra nueva. Aquí viven las formas de recuperar el acceso y la función que cambia los candados.

use super::{DeviceChip, Vault, VaultCredential, VaultError};
use crate::secret::{MasterPassword, RecoveryCode};

/// # Uso
///
/// ¿De qué forma se recupera el acceso a la bóveda?
///
/// Lo dice la variante, que lleva dentro las credenciales nuevas que hacen falta en ese caso. Así
/// no se puede recuperar el acceso y dejar sin cambiar alguno de los candados.
pub enum RecoveryAccess {
    /// La persona entró con su código de recuperación. Cambian el candado de la contraseña maestra,
    /// porque la olvidó, y el de recuperación, porque su código ya se usó.
    RecoveryCode {
        /// La contraseña maestra nueva.
        master_password: MasterPassword,

        /// El código de recuperación nuevo, que la persona ya guardó.
        recovery_code: RecoveryCode,
    },
}

impl Vault {
    /// # Uso
    ///
    /// ¿Cómo recupera el acceso quien olvidó su contraseña maestra?
    ///
    /// Antes tiene que abrir la bóveda con una credencial que todavía conserve, como su código de
    /// recuperación. Después, el acceso se recupera de acuerdo con los siguientes pasos:
    ///
    /// 1. Se preparan las credenciales nuevas, según la forma de recuperar el acceso.
    /// 2. Se cambian sus candados y se guarda la bóveda. Cambian todos o ninguno.
    ///
    /// Desde ese momento, la bóveda se abre con la contraseña maestra nueva, y el código con el que
    /// la persona entró deja de servir.
    ///
    /// # Parámetros
    ///
    /// - `recovery`: la forma de recuperar el acceso, con sus credenciales nuevas, ver
    ///   [`RecoveryAccess`].
    /// - `device_chip`: el chip del aparato, que entrega la app. El candado nuevo de la contraseña
    ///   maestra queda atado a él.
    ///
    /// # Errores
    ///
    /// - [`VaultError::CryptoFailed`] si no se pudo crear un candado, por ejemplo porque falló el
    ///   chip, o si no se pudo cifrar la bóveda.
    /// - [`VaultError::FileFailed`] si no se pudo guardar la bóveda en el disco.
    ///
    /// En los dos casos, la bóveda se queda con los candados de antes, y el código con el que la
    /// persona entró sigue sirviendo.
    pub fn recover_access(
        &mut self,
        recovery: RecoveryAccess,
        device_chip: &dyn DeviceChip,
    ) -> Result<(), VaultError> {
        // 1. Preparar las credenciales nuevas segun la forma de recuperar el acceso.
        let credentials: Vec<VaultCredential> = match recovery {
            RecoveryAccess::RecoveryCode {
                master_password,
                recovery_code,
            } => {
                vec![
                    VaultCredential::MasterPassword(master_password),
                    VaultCredential::RecoveryCode(recovery_code),
                ]
            }
        };

        // 2. Cambiar los candados de la bóveda por los de esas credenciales nuevas.
        self.replace_vault_locks(credentials, device_chip)
    }
}
