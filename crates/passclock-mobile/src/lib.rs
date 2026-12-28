//! Frontera entre el núcleo de passclock y las apps de Android e iOS.
//!
//! Ofrece a Kotlin y Swift, con UniFFI, las funciones del núcleo que necesitan las apps. Este
//! archivo solo es el índice: cada módulo del núcleo tiene su puente en un archivo propio.

mod error;
mod generator_bridge;
mod master_password_bridge;
mod recovery_code_bridge;
mod vault_bridge;

pub use error::MobileError;

uniffi::setup_scaffolding!();
