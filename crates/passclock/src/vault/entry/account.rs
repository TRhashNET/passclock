//! # Uso
//!
//! ¿Qué es una cuenta?
//!
//! Es un tipo de entrada de la bóveda: los datos para iniciar sesión en un servicio, como una web
//! o una app. Aquí viven la cuenta y sus DTO.

mod dto;
mod service;

use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

use crate::secret::Password;
pub use service::{Platform, Service, ServiceError};

pub use dto::{CreateAccountDto, UpdateAccountDto};

/// # Uso
///
/// ¿Qué tiene una cuenta?
///
/// El servicio donde se usa y sus credenciales: el usuario con el que la persona entra y la
/// contraseña.
#[derive(Debug, Serialize, Deserialize)]
pub struct Account {
    /// El servicio donde se usa la cuenta: una web, una dirección IP o una app.
    service: Service,

    /// El usuario o el correo con el que la persona inicia sesión. Es una credencial, pero no es
    /// secreta: se muestra.
    username: Zeroizing<String>,

    /// La contraseña de la cuenta. Es una credencial secreta: se tapa.
    password: Password,
}

impl Account {
    /// # Uso
    ///
    /// ¿Cómo se crea una cuenta?
    ///
    /// Con los datos de su DTO, sin comprobar nada más: el servicio y la contraseña llegan ya
    /// comprobados, porque solo se pueden crear cumpliendo sus reglas.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos de la cuenta nueva, ver [`CreateAccountDto`].
    ///
    /// # Return
    ///
    /// La cuenta nueva.
    pub(super) fn new(input: CreateAccountDto) -> Self {
        Self {
            service: input.service,
            username: input.username,
            password: input.password,
        }
    }

    /// # Uso
    ///
    /// ¿Cómo se cambian los datos de una cuenta?
    ///
    /// Se cambian solo los que llegan; los que llegan en `None` se quedan como están. Se hace de
    /// acuerdo con los siguientes pasos:
    ///
    /// 1. Se cambia el servicio, si llegó uno nuevo.
    /// 2. Se cambia el usuario, si llegó uno nuevo.
    /// 3. Se cambia la contraseña, si llegó una nueva.
    ///
    /// Los valores viejos se borran de la memoria al soltarse.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos nuevos, ver [`UpdateAccountDto`].
    pub(super) fn update(&mut self, input: UpdateAccountDto) {
        // 1. Cambiar el servicio, si llegó uno nuevo.
        if let Some(service) = input.service {
            self.service = service;
        }

        // 2. Cambiar el usuario, si llegó uno nuevo.
        if let Some(username) = input.username {
            self.username = username;
        }

        // 3. Cambiar la contraseña, si llegó una nueva.
        if let Some(password) = input.password {
            self.password = password;
        }
    }

    // |------------------------------|
    // |           GETTERS            |
    // |------------------------------|

    /// # Uso
    ///
    /// ¿Dónde se usa la cuenta?
    ///
    /// # Return
    ///
    /// El servicio de la cuenta.
    pub fn service(&self) -> &Service {
        &self.service
    }

    /// # Uso
    ///
    /// ¿Con qué usuario inicia sesión la persona?
    ///
    /// # Return
    ///
    /// El usuario o el correo de la cuenta.
    pub fn username(&self) -> &str {
        &self.username
    }

    /// # Uso
    ///
    /// ¿Cuál es la contraseña de la cuenta?
    ///
    /// # Return
    ///
    /// La contraseña, ver [`Password`].
    pub fn password(&self) -> &Password {
        &self.password
    }
}
