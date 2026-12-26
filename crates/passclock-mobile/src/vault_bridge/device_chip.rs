//! # Uso
//!
//! ¿Cómo usa el núcleo el chip del móvil, si a ese chip solo le habla la app?
//!
//! La app implementa `MobileDeviceChip`, que dice cómo se le pide un cálculo al chip, y se lo
//! entrega al puente. El puente lo guarda en `DeviceChipBridge`, que cumple el `DeviceChip` del
//! núcleo. Así, cada vez que el núcleo pide un cálculo, la petición llega a la app traducida, y la
//! respuesta vuelve igual:
//!
//! 1. El núcleo llama a `DeviceChip`.
//! 2. `DeviceChipBridge` traduce los datos y llama a `MobileDeviceChip`.
//! 3. La app habla con el chip y devuelve el resultado.
//! 4. `DeviceChipBridge` lo comprueba y se lo entrega al núcleo.

mod error;
mod key;

use std::sync::Arc;

use passclock::vault::{CryptoError, DeviceChip, DeviceChipKey};
use zeroize::Zeroizing;

use error::DeviceChipError;
use key::DeviceChipKeyDto;

/// # Uso
///
/// ¿Qué tiene que saber hacer la app con el chip del móvil?
///
/// Un solo cálculo: entregarle 32 bytes y devolver los 32 que calcula con una llave que solo tiene
/// él. En Kotlin es la interfaz `MobileDeviceChip`, y la app que la implemente tiene que cumplir dos
/// reglas:
///
/// - Los mismos bytes, con la misma llave del chip, dan siempre el mismo resultado. Si no, los
///   candados creados con el chip no se volverían a abrir.
/// - La llave del chip no sale nunca de él.
#[uniffi::export(foreign)]
pub trait MobileDeviceChip: Send + Sync {
    /// # Uso
    ///
    /// ¿Cómo se le pide el cálculo al chip?
    ///
    /// Lo escribe la app, pero no lo llama nunca por su cuenta: lo llama el puente cuando el núcleo
    /// crea o abre un candado que depende del chip.
    ///
    /// Mientras calcula, no puede llamar a `VaultBridge`: la bóveda puede estar tomada, esperando
    /// justo este resultado, y la app se quedaría bloqueada.
    ///
    /// # Parámetros
    ///
    /// - `bytes`: los 32 bytes que se entregan al chip. Se tratan siempre como un secreto: no se
    ///   deben guardar ni mostrar.
    /// - `device_chip_key`: con cuál de las llaves del chip se calcula.
    ///
    /// # Errores
    ///
    /// - [`DeviceChipError::KeyLost`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`DeviceChipError::DeviceFailed`] si el chip no pudo hacer el cálculo esta vez.
    ///
    /// # Return
    ///
    /// Los 32 bytes que calcula el chip. Tampoco se deben guardar ni mostrar: con ellos y el archivo
    /// de la bóveda se abre el candado.
    fn derive_key(
        &self,
        bytes: Vec<u8>,
        device_chip_key: DeviceChipKeyDto,
    ) -> Result<Vec<u8>, DeviceChipError>;
}

/// # Uso
///
/// ¿Cómo llega al núcleo el chip que entregó la app?
///
/// Dentro de este struct, que lo guarda y cumple el [`DeviceChip`] del núcleo. El núcleo lo usa como
/// cualquier otro chip, sin saber que detrás hay código de Kotlin.
pub(super) struct DeviceChipBridge {
    /// El chip que entregó la app.
    pub(super) mobile_device_chip: Arc<dyn MobileDeviceChip>,
}

impl DeviceChip for DeviceChipBridge {
    /// # Uso
    ///
    /// ¿Cómo se traduce una petición del núcleo al chip de la app?
    ///
    /// Se traduce de acuerdo con los siguientes pasos:
    ///
    /// 1. Se llama a la función de la app, con los bytes en un `Vec` y la llave en su versión del
    ///    puente, que son los tipos que cruzan a Kotlin.
    /// 2. Se comprueba que devolvió 32 bytes, porque un `Vec` puede medir cualquier cosa.
    /// 3. Se copian a 32 bytes que se borran de la memoria al soltarse, que es lo que espera el
    ///    núcleo.
    ///
    /// De este lado, lo que devuelve la app se borra de la memoria al terminar. Las copias que
    /// queden en Kotlin no se pueden borrar desde aquí.
    ///
    /// # Parámetros
    ///
    /// - `bytes`: los 32 bytes que se entregan al chip.
    /// - `device_chip_key`: con cuál de las llaves del chip se calcula.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez, si la app falló de
    ///   una forma no prevista o si lo que devolvió no mide 32 bytes.
    ///
    /// # Return
    ///
    /// Los 32 bytes que calculó el chip, dentro de un [`Zeroizing`], que los borra de la memoria al
    /// soltarse.
    fn derive_key(
        &self,
        bytes: &[u8; 32],
        device_chip_key: DeviceChipKey,
    ) -> Result<Zeroizing<[u8; 32]>, CryptoError> {
        // 1. Llamar a la función de Kotlin, que le pasa los bytes al chip y devuelve lo que
        //    calcula.
        let chip_bytes: Vec<u8> = self
            .mobile_device_chip
            .derive_key(bytes.to_vec(), device_chip_key.into())?;
        let chip_bytes: Zeroizing<Vec<u8>> = Zeroizing::new(chip_bytes);

        // 2. Comprobar que devolvió 32 bytes, lo que mide una llave.
        if chip_bytes.len() != 32 {
            return Err(CryptoError::ChipFailed);
        }

        // 3. Guardarlos en 32 bytes que se borran al soltarse.
        let mut key: Zeroizing<[u8; 32]> = Zeroizing::new([0u8; 32]);
        key.copy_from_slice(&chip_bytes);

        Ok(key)
    }
}
