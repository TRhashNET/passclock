//! # Uso
//!
//! ¿Cómo se usa el chip del aparato sin saber de qué sistema es?
//!
//! El núcleo solo dice qué cálculo necesita, en el trait `DeviceChip`, y cada app trae el código
//! que se lo pide al chip de su sistema. Así el núcleo es el mismo en todos los aparatos, y añadir
//! un sistema nuevo no obliga a cambiarlo.

use zeroize::Zeroizing;

use super::{CryptoError, EncryptionKey};

/// # Uso
///
/// ¿Con qué llave del chip se hace el cálculo?
///
/// El chip guarda una llave para cada tipo de candado que depende de él, y el núcleo dice cuál
/// quiere. Las crea cada app, y el núcleo no puede comprobar cómo lo hizo: la app tiene que cumplir
/// lo que pide cada variante.
pub enum DeviceChipKey {
    /// La llave del candado de la contraseña maestra. Calcula sin pedir la huella, para que se
    /// pueda entrar aunque el lector falle.
    MasterPassword,

    /// La llave del candado de la biometría. Tiene que exigir la huella o la cara en cada uso: es
    /// lo único que impide abrir ese candado sin la persona.
    Biometric,
}

/// # Uso
///
/// ¿Qué le pide el núcleo al chip del aparato?
///
/// Un solo cálculo: entrega 32 bytes y recibe otros 32, que salen de mezclar los primeros con una
/// llave que solo tiene el chip. Se comporta como un hash con llave: no tiene vuelta atrás, y quien
/// no tenga ese chip no puede repetirlo.
///
/// Lo implementa cada app, y la que lo haga tiene que cumplir dos reglas:
///
/// - Los mismos bytes de entrada dan siempre los mismos de salida. Si no, los candados creados con
///   el chip no se volverían a abrir.
/// - La llave del chip no sale nunca de él.
///
/// La operación concreta la elige cada sistema: en Android es HMAC-SHA256.
pub trait DeviceChip {
    /// # Uso
    ///
    /// ¿Cómo se le pide el cálculo al chip?
    ///
    /// La app lo implementa, pero no lo llama nunca por su cuenta: lo llama el núcleo, cuando crea
    /// o abre un candado que depende del chip.
    ///
    /// # Parámetros
    ///
    /// - `input`: los 32 bytes que se entregan al chip. Se tratan siempre como un secreto: no se
    ///   deben guardar ni mostrar.
    /// - `device_chip_key`: con cuál de las llaves del chip se calcula.
    ///
    /// # Errores
    ///
    /// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
    /// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
    ///
    /// # Return
    ///
    /// Los 32 bytes que devuelve el chip, dentro de un [`Zeroizing`], que los borra de la memoria
    /// al soltarse.
    fn derive_key(
        &self,
        input: &[u8; 32],
        device_chip_key: DeviceChipKey,
    ) -> Result<Zeroizing<[u8; 32]>, CryptoError>;
}

/// # Uso
///
/// ¿Cómo se ata una llave al chip del aparato?
///
/// Se ata de acuerdo con los siguientes pasos:
///
/// 1. Se entregan al chip los 32 bytes de la llave.
/// 2. Se guarda lo que devuelve en una llave nueva.
///
/// La llave que sale solo se puede volver a calcular en ese aparato, porque depende de una llave
/// que no sale nunca de su chip. Los bytes solo se ven en el momento de cruzar hacia la app.
///
/// # Parámetros
///
/// - `encryption_key`: la llave que se entrega al chip. Se presta, y sigue siendo de quien llama.
/// - `device_chip`: el chip del aparato, que entrega la app.
/// - `device_chip_key`: con cuál de las llaves del chip se calcula.
///
/// # Errores
///
/// - [`CryptoError::ChipKeyLost`] si la llave del chip ya no existe o quedó inutilizada.
/// - [`CryptoError::ChipFailed`] si el chip no pudo hacer el cálculo esta vez.
///
/// # Return
///
/// La llave nueva, que se borra de la memoria al soltarse.
pub(crate) fn derive_chip_key(
    encryption_key: &EncryptionKey,
    device_chip: &dyn DeviceChip,
    device_chip_key: DeviceChipKey,
) -> Result<EncryptionKey, CryptoError> {
    // 1. Entregar los 32 bytes de la EncryptionKey al chip.
    let chip_bytes: Zeroizing<[u8; 32]> =
        device_chip.derive_key(&encryption_key.bytes, device_chip_key)?;

    // 2. Guardar lo que devuelve en una EncryptionKey.
    Ok(EncryptionKey::new(chip_bytes))
}
