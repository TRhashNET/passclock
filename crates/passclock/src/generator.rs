//! # Uso
//!
//! ¿Dónde se generan los secretos de passclock?
//!
//! En este módulo, con un archivo para cada tipo de secreto. Todos eligen sus caracteres con la
//! misma función, `random_text`. De dónde sale el azar está en
//! `docs/decisiones/0001-fuente-de-aleatoriedad.md`.

mod error;
mod password;
mod random_text;
mod recovery_code;

pub use error::GeneratorError;
pub use password::{
    DEFAULT_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH, generate_password,
};
pub use recovery_code::generate_recovery_code;
