//! Una cuenta guardada en la bóveda: los datos para iniciar sesión en un sitio o una app.
mod dto;

use super::Site;
use crate::secret::Password;
use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;

pub use dto::{CreateAccountDto, UpdateAccountDto};

/// Estructura de una cuenta.
///
/// - site: el sitio o app al que pertenece la cuenta. ver [`Site`](super::Site).
/// - username: el nombre de usuario o correo con el que iniciar sesión en el
///   sitio o app. se usa [`Zeroizing`] para que se borre de la memoria al soltarse.
/// - password: la contraseña de la cuenta. ver [`Password`].
#[derive(Debug, Serialize, Deserialize)]
pub struct Account {
    site: Site,
    username: Zeroizing<String>,
    password: Password,
}

impl Account {
    /// Crea una cuenta con los datos recibidos.
    pub(super) fn new(input: CreateAccountDto) -> Self {
        Self {
            site: input.site,
            username: input.username,
            password: input.password,
        }
    }

    /// Cambia los datos de la cuenta que llegan en `input`; los que llegan en `None` se quedan
    /// como están. Los valores viejos se borran de la memoria al soltarse.
    pub(super) fn update(&mut self, input: UpdateAccountDto) {
        if let Some(site) = input.site {
            self.site = site;
        }
        if let Some(username) = input.username {
            self.username = username;
        }
        if let Some(password) = input.password {
            self.password = password;
        }
    }

    /// Devuelve el sitio o app al que pertenece la cuenta.
    pub fn site(&self) -> &Site {
        &self.site
    }

    /// Devuelve el nombre de usuario o correo con el que iniciar sesión en el sitio o app.
    pub fn username(&self) -> &str {
        &self.username
    }

    /// Devuelve la contraseña de la cuenta.
    pub fn password(&self) -> &Password {
        &self.password
    }
}
