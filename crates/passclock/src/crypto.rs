//! # Uso
//!
//! ¿Dónde vive todo lo criptográfico de passclock?
//!
//! En este módulo, que guarda solo las herramientas: la llave (`EncryptionKey`), el cifrado y el
//! descifrado con XChaCha20-Poly1305, el bloque cifrado que resulta (`EncryptedData`), la
//! derivación de una llave a partir de la contraseña maestra con Argon2id y la que hace el chip del
//! aparato (`DeviceChip`). Qué se cifra con ellas lo deciden la bóveda y sus candados.
//!
//! Es privado del núcleo, porque la llave de la bóveda nunca sale hacia las apps. Lo único que
//! cruza son los 32 bytes que van al chip y los 32 que vuelven.
mod decrypt;
mod derive;
mod device_chip;
mod encrypt;
mod encrypted_data;
mod encryption_key;
mod error;

pub(crate) use derive::{Argon2idSettings, derive_argon_key};
pub(crate) use device_chip::derive_chip_key;
pub(crate) use encrypted_data::EncryptedData;
pub(crate) use encryption_key::EncryptionKey;

pub use device_chip::{DeviceChip, DeviceChipKey};
pub use error::CryptoError;
