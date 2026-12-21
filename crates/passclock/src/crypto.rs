//! # Uso
//!
//! ¿Dónde vive todo lo criptográfico de passclock?
//!
//! En este módulo, que guarda solo las herramientas: la llave (`EncryptionKey`), el cifrado y el
//! descifrado con XChaCha20-Poly1305, el bloque cifrado que resulta (`EncryptedData`) y la
//! derivación de una llave a partir de la contraseña maestra con Argon2id. Qué se cifra con ellas
//! lo deciden la bóveda y sus candados. Es privado del núcleo, porque las llaves nunca salen hacia
//! las apps.
mod decrypt;
mod derive;
mod encrypt;
mod encrypted_data;
mod encryption_key;
mod error;

pub(crate) use derive::{Argon2idSettings, derive_key};
pub(crate) use encrypted_data::EncryptedData;
pub(crate) use encryption_key::EncryptionKey;

pub use error::CryptoError;
