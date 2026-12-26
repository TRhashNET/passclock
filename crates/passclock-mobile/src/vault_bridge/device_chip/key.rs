//! # Uso
//!
//! ¿Cómo le dice el núcleo a la app con qué llave del chip tiene que calcular?
//!
//! Con el enum de este módulo, que es la versión del puente de la llave del núcleo.

use passclock::vault::DeviceChipKey;

/// # Uso
///
/// ¿Con qué llave del chip se hace el cálculo?
///
/// El chip guarda una para cada tipo de candado que depende de él, y las crea la app. En Kotlin es
/// el enum `DeviceChipKeyDto`. Solo viaja del núcleo a la app, así que solo tiene una traducción.
#[derive(uniffi::Enum)]
pub enum DeviceChipKeyDto {
    /// La llave del candado de la contraseña maestra. Calcula sin pedir la huella.
    MasterPassword,

    /// La llave del candado de la biometría. Tiene que exigir la huella o la cara en cada uso.
    Biometric,
}

impl From<DeviceChipKey> for DeviceChipKeyDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte la llave que pide el núcleo en la que ve la app?
    ///
    /// Variante por variante: cada una tiene su pareja en el puente.
    ///
    /// # Parámetros
    ///
    /// - `device_chip_key`: la llave que pide el núcleo.
    ///
    /// # Return
    ///
    /// La llave tal como la ve la app.
    fn from(device_chip_key: DeviceChipKey) -> Self {
        match device_chip_key {
            DeviceChipKey::MasterPassword => DeviceChipKeyDto::MasterPassword,
            DeviceChipKey::Biometric => DeviceChipKeyDto::Biometric,
        }
    }
}
