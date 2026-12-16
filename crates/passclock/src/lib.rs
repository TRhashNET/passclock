//! Núcleo de passclock, el gestor de contraseñas local.
//!
//! Lo usarán las apps de Android e iOS.
mod crypto;
mod random;

pub mod generator;
pub mod secret;
pub mod vault;
